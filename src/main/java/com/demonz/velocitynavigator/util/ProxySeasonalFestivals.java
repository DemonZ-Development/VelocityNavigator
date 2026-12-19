/*
 * Copyright 2026 DemonZ Development
 * Licensed under the Apache License, Version 2.0.
 */
package com.demonz.velocitynavigator.util;

import com.demonz.velocitynavigator.common.FestivalCalendar;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.slf4j.Logger;

import java.util.Objects;

public final class ProxySeasonalFestivals {

    public static final String ADMIN_PERMISSION = "velocitynavigator.admin";

    private final Object plugin;
    private final ProxyServer server;
    private final Logger logger;
    private final FestivalCalendar calendar;
    private volatile Object session;
    private ScheduledTask task;

    public ProxySeasonalFestivals(Object plugin, ProxyServer server, Logger logger) {
        this(plugin, server, logger, new FestivalCalendar());
    }

    public ProxySeasonalFestivals(Object plugin, ProxyServer server, Logger logger, FestivalCalendar calendar) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.server = Objects.requireNonNull(server, "server");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.calendar = Objects.requireNonNull(calendar, "calendar");
    }

    public synchronized void start() {
        stop();
        Object currentSession = new Object();
        session = currentSession;
        task = server.getScheduler().buildTask(plugin, () -> announce(currentSession))
                .delay(FestivalCalendar.CHECK_INTERVAL)
                .repeat(FestivalCalendar.CHECK_INTERVAL)
                .schedule();
        announceStartup(currentSession);
    }

    public void onPlayerJoin(Player player) {
        Object currentSession = session;
        if (currentSession == null || player == null || !player.isActive()
                || !player.hasPermission(ADMIN_PERMISSION)) {
            return;
        }
        calendar.currentNotice().filter(FestivalCalendar.Notice::festivalDay)
                .ifPresent(notice -> {
                    if (session == currentSession && player.isActive() && calendar.isCurrent(notice)) {
                        player.sendMessage(Component.text("[VelocityNavigator] ", NamedTextColor.AQUA)
                                .append(Component.text(notice.festival().emoji() + " " + notice.message(),
                                        colourFor(notice.festival()))));
                    }
                });
    }

    private void announceStartup(Object currentSession) {
        if (session != currentSession) return;
        calendar.startupBannerLines().forEach(logger::info);
    }

    private static NamedTextColor colourFor(FestivalCalendar.Festival festival) {
        return switch (festival) {
            case NEW_YEAR -> NamedTextColor.YELLOW;
            case VALENTINES -> NamedTextColor.RED;
            case EASTER -> NamedTextColor.LIGHT_PURPLE;
            case HALLOWEEN -> NamedTextColor.GOLD;
            case CHRISTMAS -> NamedTextColor.GREEN;
        };
    }

    private void announce(Object currentSession) {
        if (session != currentSession) return;
        calendar.currentNotice().ifPresent(notice -> {
            if (session == currentSession && calendar.isCurrent(notice)) {
                logger.info(notice.consoleLine());
            }
        });
    }

    public synchronized void stop() {
        session = null;
        if (task != null) {
            task.cancel();
            task = null;
        }
    }
}
