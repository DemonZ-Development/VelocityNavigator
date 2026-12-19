/*
 * Copyright 2026 DemonZ Development
 * Licensed under the Apache License, Version 2.0.
 */
package com.demonz.velocitynavigator.common;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

public final class FestivalCalendar {

    public static final Duration CHECK_INTERVAL = Duration.ofHours(6);
    public static final int COUNTDOWN_WINDOW_DAYS = 30;
    public static final String DISCORD_INVITE_URL = "https://discord.com/invite/GYsTt96ypf";
    public static final String DISCORD_MESSAGE =
            "Join our Discord for support, updates and feedback: " + DISCORD_INVITE_URL;

    private static final String ANSI_RESET = "\u001B[0m";
    private static final String ANSI_BRIGHT_CYAN = "\u001B[1;96m";

    public enum Festival {
        NEW_YEAR("New Year", MonthDay.of(1, 1), "\u001B[1;93m", "🎆",
                "Happy New Year from DemonZDevelopment! Thank you for using our services.",
                "A fresh year, fresh adventures — thank you for being here!"),
        VALENTINES("Valentine's Day", MonthDay.of(2, 14), "\u001B[1;91m", "💘",
                "Happy Valentine's Day from DemonZDevelopment! Thank you for using our services.",
                "Love is in the air on the network!"),
        EASTER("Easter", null, "\u001B[1;95m", "🐣",
                "Happy Easter from DemonZDevelopment! Thank you for using our services.",
                "Spring has sprung — happy hunting!"),
        HALLOWEEN("Halloween", MonthDay.of(10, 31), "\u001B[1;38;5;208m", "🎃",
                "Happy Halloween from DemonZDevelopment! Thank you for using our services.",
                "Spooky vibes are creeping around the lobby..."),
        CHRISTMAS("Christmas", MonthDay.of(12, 25), "\u001B[1;92m", "🎄",
                "Merry Christmas from DemonZDevelopment! Thank you for using our services.",
                "Warm wishes, cozy lobbies and happy players!");

        private final String displayName;
        private final MonthDay monthDay;
        private final String ansiColour;
        private final String emoji;
        private final String greeting;
        private final String vibe;

        Festival(String displayName, MonthDay monthDay, String ansiColour, String emoji, String greeting, String vibe) {
            this.displayName = displayName;
            this.monthDay = monthDay;
            this.ansiColour = ansiColour;
            this.emoji = emoji;
            this.greeting = greeting;
            this.vibe = vibe;
        }

        public String displayName() {
            return displayName;
        }

        public String emoji() {
            return emoji;
        }

        public String greeting() {
            return greeting;
        }

        public String vibe() {
            return vibe;
        }

        public String colourise(String plain) {
            return ansiColour + plain + ANSI_RESET;
        }

        LocalDate dateInYear(int year) {
            return this == EASTER ? easterSunday(year) : monthDay.atYear(year);
        }
    }

    public record Notice(LocalDate date, String message, boolean festivalDay, Festival festival) {
        public String consoleLine() {
            return consoleLine(true);
        }

        public String consoleLine(boolean ansi) {
            String plain = "[" + festival.displayName() + "] " + festival.emoji() + " " + message;
            return ansi ? festival.colourise(plain) : plain;
        }
    }

    private final Clock clock;

    public FestivalCalendar() {
        this(Clock.systemDefaultZone());
    }

    public FestivalCalendar(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Optional<Notice> currentNotice() {
        LocalDate today = LocalDate.now(clock);
        return upcoming(today).filter(notice -> daysUntil(notice) <= COUNTDOWN_WINDOW_DAYS);
    }

    public Optional<Notice> currentNoticeFor(Festival festival) {
        LocalDate today = LocalDate.now(clock);
        LocalDate date = nextDate(festival, today);
        long days = ChronoUnit.DAYS.between(today, date);
        return days <= COUNTDOWN_WINDOW_DAYS ? Optional.of(notice(festival, date, days)) : Optional.empty();
    }

    public boolean isCurrent(Notice notice) {
        return notice != null && currentNotice().filter(notice::equals).isPresent();
    }

    public static String colouredDiscordLine() {
        return ANSI_BRIGHT_CYAN + "[VelocityNavigator] " + DISCORD_MESSAGE + ANSI_RESET;
    }

    public java.util.List<String> startupBannerLines() {
        return startupBannerLines(true);
    }

    public java.util.List<String> startupBannerLines(boolean ansi) {
        String edge = "═".repeat(52);
        String top = "╔" + edge + "╗";
        String bottom = "╚" + edge + "╝";
        String discord = "║ 💬 Join our Discord: " + DISCORD_INVITE_URL;
        java.util.List<String> lines = new java.util.ArrayList<>();
        Optional<Notice> notice = currentNotice();
        if (notice.isPresent()) {
            Festival festival = notice.get().festival();
            String title = "║ " + festival.emoji() + " VelocityNavigator · " + festival.displayName() + " Season";
            String status = "║ " + (notice.get().festivalDay() ? "★" : "⏳") + " " + notice.get().message();
            String vibe = "║ " + festival.vibe();
            lines.add(ansi ? festival.colourise(top) : top);
            lines.add(ansi ? festival.colourise(title) : title);
            lines.add(ansi ? festival.colourise(status) : status);
            lines.add(ansi ? festival.colourise(vibe) : vibe);
        } else {
            String title = "║ ✨ VelocityNavigator";
            String welcome = "║ Thanks for using VelocityNavigator — have a great session!";
            lines.add(ansi ? ANSI_BRIGHT_CYAN + top + ANSI_RESET : top);
            lines.add(ansi ? ANSI_BRIGHT_CYAN + title + ANSI_RESET : title);
            lines.add(ansi ? ANSI_BRIGHT_CYAN + welcome + ANSI_RESET : welcome);
        }
        lines.add(ansi ? ANSI_BRIGHT_CYAN + discord + ANSI_RESET : discord);
        lines.add(ansi ? ANSI_BRIGHT_CYAN + bottom + ANSI_RESET : bottom);
        return java.util.List.copyOf(lines);
    }

    private Optional<Notice> upcoming(LocalDate today) {
        return java.util.Arrays.stream(Festival.values())
                .map(festival -> {
                    LocalDate date = nextDate(festival, today);
                    return notice(festival, date, ChronoUnit.DAYS.between(today, date));
                })
                .min(Comparator.comparing(Notice::date));
    }

    private static Notice notice(Festival festival, LocalDate date, long days) {
        String message = days == 0
                ? festival.greeting()
                : days + (days == 1 ? " day" : " days") + " until " + festival.displayName() + "!";
        return new Notice(date, message, days == 0, festival);
    }

    private static LocalDate nextDate(Festival festival, LocalDate today) {
        LocalDate candidate = festival.dateInYear(today.getYear());
        return candidate.isBefore(today) ? festival.dateInYear(today.getYear() + 1) : candidate;
    }

    static LocalDate easterSunday(int year) {
        int a = year % 19;
        int b = year / 100;
        int c = year % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int month = (h + l - 7 * m + 114) / 31;
        int day = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(year, month, day);
    }

    private long daysUntil(Notice notice) {
        return ChronoUnit.DAYS.between(LocalDate.now(clock), notice.date());
    }
}
