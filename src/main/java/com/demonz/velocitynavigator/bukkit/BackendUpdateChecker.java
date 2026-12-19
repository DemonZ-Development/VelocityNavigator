/*
 * Copyright 2026 DemonZ Development
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.demonz.velocitynavigator.bukkit;

import com.demonz.velocitynavigator.common.DemonzClient;
import com.demonz.velocitynavigator.common.ModrinthClient;
import com.demonz.velocitynavigator.common.SemanticVersion;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

public class BackendUpdateChecker {

    private static final int MAX_REDIRECTS = 5;

    private final Logger logger;
    private final String currentVersion;
    private final String platform;
    private final String channel;
    private final String modrinthUserAgent;
    private final String demonzUserAgent;

    private volatile boolean updateAvailable = false;
    private volatile String latestVersion = null;
    private final AtomicInteger demonzBackoffMinutes = new AtomicInteger(0);
    private final AtomicInteger modrinthBackoffMinutes = new AtomicInteger(0);
    private final AtomicLong nextDemonzAllowedAtMillis = new AtomicLong(0L);
    private final AtomicLong nextModrinthAllowedAtMillis = new AtomicLong(0L);

    private ScheduledExecutorService executorService;

    public BackendUpdateChecker(Logger logger, String currentVersion) {
        this(logger, currentVersion, "paper", "release");
    }

    public BackendUpdateChecker(Logger logger, String currentVersion, String platform, String channel) {
        this.logger = logger;
        this.currentVersion = currentVersion;
        this.platform = platform == null || platform.isBlank() ? "paper" : platform.toLowerCase(java.util.Locale.ROOT);
        this.channel = channel == null || channel.isBlank() ? "release" : channel.toLowerCase(java.util.Locale.ROOT);
        this.modrinthUserAgent = ModrinthClient.userAgent(currentVersion, true);
        this.demonzUserAgent = DemonzClient.userAgent(currentVersion, true);
    }

    static String platformFor(String serverName, boolean folia) {
        if (folia) {
            return "folia";
        }
        String normalized = serverName == null ? "" : serverName.toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "folia", "paper", "purpur", "spigot", "bukkit" -> normalized;
            default -> "paper";
        };
    }

    static boolean channelAllows(String channel, int typeOrdinal) {
        if (typeOrdinal < 0) {
            return false;
        }
        return switch (channel == null ? "release" : channel.toLowerCase(java.util.Locale.ROOT)) {
            case "alpha" -> true;
            case "beta" -> typeOrdinal <= 1;
            default -> typeOrdinal == 0;
        };
    }

    static boolean isHttpsUrl(URL url) {
        return url != null && "https".equalsIgnoreCase(url.getProtocol());
    }

    public void checkAsync() {
        ScheduledExecutorService executor = executorService;
        if (executor != null && !executor.isShutdown()) {
            executor.execute(this::runCheck);
            return;
        }
        Thread thread = new Thread(this::runCheck, "VelocityNavigator-UpdateCheck");
        thread.setDaemon(true);
        thread.start();
    }

    private void runCheck() {
        try {
            long now = System.currentTimeMillis();
            boolean checkDemonz = now >= nextDemonzAllowedAtMillis.get();
            boolean checkModrinth = now >= nextModrinthAllowedAtMillis.get();
            if (!checkDemonz && !checkModrinth) {
                return;
            }

            String demonzVersion = checkDemonz ? fetchDemonzVersion() : null;
            String modrinthVersion = checkModrinth ? fetchModrinthVersion() : null;

            String bestVersion = null;
            if (demonzVersion != null && modrinthVersion != null) {
                SemanticVersion v1 = SemanticVersion.parse(demonzVersion);
                SemanticVersion v2 = SemanticVersion.parse(modrinthVersion);
                bestVersion = v1.compareTo(v2) >= 0 ? demonzVersion : modrinthVersion;
            } else if (demonzVersion != null) {
                bestVersion = demonzVersion;
            } else if (modrinthVersion != null) {
                bestVersion = modrinthVersion;
            }

            if (bestVersion == null) {
                boolean backingOff = demonzBackoffMinutes.get() > 0 || modrinthBackoffMinutes.get() > 0;
                if (!backingOff) {
                    logger.warning("Backend update check failed: could not fetch release from DemonZ or Modrinth.");
                }
                return;
            }

            SemanticVersion current = SemanticVersion.parse(currentVersion);
            SemanticVersion latest = SemanticVersion.parse(bestVersion);
            if (current.compareTo(latest) < 0) {
                this.updateAvailable = true;
                this.latestVersion = bestVersion;
                logger.info("Update available: " + currentVersion + " \u2192 " + latestVersion);
                logger.info("Website: " + DemonzClient.PROJECT_URL);
                logger.info("Modrinth: " + ModrinthClient.DOWNLOAD_URL);
            } else {
                logger.info("Backend plugin is up to date (" + currentVersion + ").");
            }
        } catch (Exception e) {
            logger.warning("Backend update check failed: " + e.getMessage());
        }
    }

    private String fetchDemonzVersion() {
        HttpURLConnection connection = null;
        try {
            connection = openWithRedirects(DemonzClient.updatesUrl(currentVersion, platform, channel), demonzUserAgent);
            int responseCode = connection.getResponseCode();
            if (responseCode == 429) {
                rateLimitHit("DemonZ", demonzBackoffMinutes, nextDemonzAllowedAtMillis);
                return null;
            }
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return null;
            }
            demonzBackoffMinutes.set(0);
            nextDemonzAllowedAtMillis.set(0L);
            try (InputStreamReader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                return DemonzClient.bestVersionIn(root, r -> channelAllows(channel, r.type().ordinal())).orElse(null);
            }
        } catch (Exception ignored) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String fetchModrinthVersion() {
        HttpURLConnection connection = null;
        try {
            connection = openWithRedirects(ModrinthClient.versionUrl(platform), modrinthUserAgent);
            int responseCode = connection.getResponseCode();
            if (responseCode == 429) {
                rateLimitHit("Modrinth", modrinthBackoffMinutes, nextModrinthAllowedAtMillis);
                return null;
            }
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return null;
            }
            modrinthBackoffMinutes.set(0);
            nextModrinthAllowedAtMillis.set(0L);
            try (InputStreamReader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                JsonArray versions = JsonParser.parseReader(reader).getAsJsonArray();
                return ModrinthClient.bestVersionIn(versions, r -> channelAllows(channel, r.type().ordinal())).orElse(null);
            }
        } catch (Exception ignored) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private HttpURLConnection openWithRedirects(String initialUrl, String userAgent) throws IOException {
        URL currentUrl = new URL(initialUrl);
        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            if (!isHttpsUrl(currentUrl)) {
                throw new IOException("Refused non-HTTPS update URL: " + currentUrl);
            }
            HttpURLConnection conn = (HttpURLConnection) currentUrl.openConnection();
            conn.setRequestMethod("GET");
            conn.setInstanceFollowRedirects(false);
            conn.setRequestProperty("User-Agent", userAgent);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            int code = conn.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null || location.isBlank() || i == MAX_REDIRECTS) {
                    throw new IOException("Invalid or excessive redirects for " + initialUrl);
                }
                currentUrl = new URL(currentUrl, location);
                continue;
            }
            return conn;
        }
        throw new IOException("Excessive redirects for " + initialUrl);
    }

    private void rateLimitHit(String service, AtomicInteger backoffState, AtomicLong nextAllowedAtMillis) {
        int backoff = backoffState.updateAndGet(v -> v == 0 ? 5 : Math.min(1440, v * 2));
        nextAllowedAtMillis.set(System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(backoff));
        logger.warning(service + " rate limit hit. Backing off for " + backoff + " minutes.");
    }

    public void schedulePeriodicCheck(int intervalMinutes) {
        schedulePeriodicCheck(null, intervalMinutes);
    }

    public synchronized void schedulePeriodicCheck(Plugin plugin, int intervalMinutes) {
        if (executorService == null || executorService.isShutdown()) {
            executorService = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "VelocityNavigator-UpdateChecker");
                t.setDaemon(true);
                return t;
            });
        }

        executorService.scheduleAtFixedRate(this::runCheck, 0, Math.max(1, intervalMinutes), TimeUnit.MINUTES);
    }

    public synchronized void shutdown() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdownNow();
        }
    }

    public boolean isUpdateAvailable() {
        return updateAvailable;
    }

    public String getLatestVersion() {
        return latestVersion;
    }

    public String getCurrentVersion() {
        return currentVersion;
    }
}
