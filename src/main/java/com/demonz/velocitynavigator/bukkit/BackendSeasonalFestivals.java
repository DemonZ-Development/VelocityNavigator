/*
 * Copyright 2026 DemonZ Development
 * Licensed under the Apache License, Version 2.0.
 */
package com.demonz.velocitynavigator.bukkit;

import com.demonz.velocitynavigator.common.FestivalCalendar;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Objects;

public final class BackendSeasonalFestivals {

    public static final String ADMIN_PERMISSION = "velocitynavigator.admin";

    private final Plugin plugin;
    private final FestivalCalendar calendar;
    private volatile Object session;
    private Object task;

    public BackendSeasonalFestivals(Plugin plugin) {
        this(plugin, new FestivalCalendar());
    }

    public BackendSeasonalFestivals(Plugin plugin, FestivalCalendar calendar) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.calendar = Objects.requireNonNull(calendar, "calendar");
    }

    public synchronized void start() {
        stop();
        if (!plugin.isEnabled()) return;
        Object currentSession = new Object();
        session = currentSession;
        long intervalTicks = FestivalCalendar.CHECK_INTERVAL.toSeconds() * 20L;
        task = FoliaSchedulerCompat.runGlobalTaskTimer(plugin, () -> announce(currentSession), intervalTicks, intervalTicks);
        announceStartup(currentSession);
    }

    private void announceStartup(Object currentSession) {
        if (!isActive(currentSession)) return;
        boolean ansi = supportsAnsi(serverName());
        calendar.startupBannerLines(ansi).forEach(line -> plugin.getLogger().info(line));
        calendar.currentNotice().filter(FestivalCalendar.Notice::festivalDay).ifPresent(notice -> {
            if (isActive(currentSession) && calendar.isCurrent(notice)) {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    notifyOperator(player, notice, currentSession);
                }
            }
        });
    }

    private void announce(Object currentSession) {
        if (!isActive(currentSession)) return;
        boolean ansi = supportsAnsi(serverName());
        calendar.currentNotice().ifPresent(notice -> {
            if (!isActive(currentSession) || !calendar.isCurrent(notice)) return;
            plugin.getLogger().info(notice.consoleLine(ansi));
            if (notice.festivalDay()) {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    notifyOperator(player, notice, currentSession);
                }
            }
        });
    }

    private String serverName() {
        return plugin.getServer() == null ? null : plugin.getServer().getName();
    }

    static boolean supportsAnsi(String serverName) {
        if (serverName == null) {
            return false;
        }
        return switch (serverName.toLowerCase(java.util.Locale.ROOT)) {
            case "paper", "purpur", "folia", "pufferfish", "leaves", "gale" -> true;
            default -> false;
        };
    }

    public void onPlayerJoin(Player player) {
        Object currentSession = session;
        if (!isActive(currentSession)) return;
        calendar.currentNotice().filter(FestivalCalendar.Notice::festivalDay)
                .ifPresent(notice -> notifyOperator(player, notice, currentSession));
    }

    private void notifyOperator(Player player, FestivalCalendar.Notice notice, Object currentSession) {
        if (!isActive(currentSession) || player == null || !player.isOnline() || !isRecipient(player)) return;
        FoliaSchedulerCompat.runTask(plugin, player, () -> {
            if (isActive(currentSession) && player.isOnline() && isRecipient(player) && calendar.isCurrent(notice)) {
                player.sendMessage("§b[VelocityNavigator]§r " + legacyColourFor(notice.festival())
                        + notice.festival().emoji() + " " + notice.message());
            }
        });
    }

    private static boolean isRecipient(Player player) {
        return player.isOp() || player.hasPermission(ADMIN_PERMISSION);
    }

    private static String legacyColourFor(FestivalCalendar.Festival festival) {
        return switch (festival) {
            case NEW_YEAR -> "§e";
            case VALENTINES -> "§c";
            case EASTER -> "§d";
            case HALLOWEEN -> "§6";
            case CHRISTMAS -> "§a";
        };
    }

    private boolean isActive(Object currentSession) {
        return currentSession != null && session == currentSession && plugin.isEnabled();
    }

    public synchronized void stop() {
        session = null;
        FoliaSchedulerCompat.cancelTask(plugin, task);
        task = null;
    }
}
