/*
 * Copyright 2026 DemonZ Development
 * Licensed under the Apache License, Version 2.0.
 */
package com.demonz.velocitynavigator.common;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

public final class HalloweenEasterEgg {

    public static final Duration CHECK_INTERVAL = FestivalCalendar.CHECK_INTERVAL;
    public static final String GREETING = FestivalCalendar.Festival.HALLOWEEN.greeting();

    public record Notice(LocalDate date, String message, boolean halloween) {}

    private final FestivalCalendar calendar;

    public HalloweenEasterEgg() {
        this(Clock.systemDefaultZone());
    }

    public HalloweenEasterEgg(Clock clock) {
        this.calendar = new FestivalCalendar(Objects.requireNonNull(clock, "clock"));
    }

    public Optional<Notice> currentNotice() {
        return calendar.currentNoticeFor(FestivalCalendar.Festival.HALLOWEEN)
                .map(notice -> new Notice(notice.date(), notice.message(), notice.festivalDay()));
    }

    public boolean isCurrent(Notice notice) {
        return notice != null && currentNotice().filter(notice::equals).isPresent();
    }
}
