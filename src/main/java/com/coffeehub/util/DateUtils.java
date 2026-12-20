package com.coffeehub.util;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * Date and time helpers ({@code java.time} only).
 *
 * <p>Project rules:
 * <ul>
 *   <li>Date-time fields of entities ({@code TIMESTAMPTZ} columns) are a {@link LocalDateTime} in UTC. Get "now"
 *       with {@link #nowUtc(Clock)}; the JVM and Hibernate are both set to UTC, so the value is always UTC wall
 *       time.</li>
 *   <li>A moment in the API, a JWT or a lock message is an {@link Instant} (ISO-8601 UTC with {@code Z}). Convert at
 *       the boundary with {@link #toUtcInstant(LocalDateTime)} and {@link #toUtcLocalDateTime(Instant)}.</li>
 *   <li>Any other {@link LocalDate} / {@link LocalDateTime} (a branch's local day or time) needs a {@link ZoneId}
 *       to turn into an {@code Instant}.</li>
 *   <li>Never call {@code Instant.now()}, {@code LocalDateTime.now()} or {@code LocalDate.now()} directly: pass the
 *       injected {@link Clock}, so tests can fix the time.</li>
 * </ul>
 *
 * <pre>{@code
 * LocalDateTime createdAt = DateUtils.nowUtc(clock);      // entity field
 * Instant now = DateUtils.now(clock);                     // API / JWT moment
 * LocalDate today = DateUtils.today(clock, branchZone);
 * Instant from = DateUtils.startOfDay(today, branchZone);
 * Instant to = DateUtils.startOfNextDay(today, branchZone);   // query: created_at >= from and created_at < to
 * DateUtils.formatIsoInstant(now);                          // "2026-12-13T08:30:00Z"
 * }</pre>
 */
public final class DateUtils {

    /** UTC, the zone of every time the API sends. */
    public static final ZoneId UTC = ZoneOffset.UTC;

    private DateUtils() {
    }

    /** The current moment from the injected clock. */
    public static Instant now(Clock clock) {
        return Instant.now(clock);
    }

    /** The current UTC wall-clock time from the injected clock, for entity date-time fields. */
    public static LocalDateTime nowUtc(Clock clock) {
        return LocalDateTime.now(clock.withZone(UTC));
    }

    /** An entity's UTC {@code LocalDateTime} as the moment the API and JWT use. */
    public static Instant toUtcInstant(LocalDateTime utcDateTime) {
        return toInstant(utcDateTime, UTC);
    }

    /** A moment as the UTC {@code LocalDateTime} an entity stores. */
    public static LocalDateTime toUtcLocalDateTime(Instant instant) {
        return toLocalDateTime(instant, UTC);
    }

    /** Today's date in the given zone (a branch in Phnom Penh and the UTC server can be on different dates). */
    public static LocalDate today(Clock clock, ZoneId zone) {
        return LocalDate.now(clock.withZone(zone));
    }

    /** The wall-clock time in {@code zone} at that moment. */
    public static LocalDateTime toLocalDateTime(Instant instant, ZoneId zone) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, zone);
    }

    /** The moment of a wall-clock time in {@code zone}. */
    public static Instant toInstant(LocalDateTime dateTime, ZoneId zone) {
        return dateTime == null ? null : dateTime.atZone(zone).toInstant();
    }

    /** The first moment of {@code date} in {@code zone} (midnight). */
    public static Instant startOfDay(LocalDate date, ZoneId zone) {
        return date.atStartOfDay(zone).toInstant();
    }

    /**
     * The first moment of the day after {@code date}. Use it as an <b>exclusive</b> end
     * ({@code >= startOfDay and < startOfNextDay}), so the last second of the day is never missed.
     */
    public static Instant startOfNextDay(LocalDate date, ZoneId zone) {
        return startOfDay(date.plusDays(1), zone);
    }

    /** The first day of the month that {@code date} is in. */
    public static LocalDate firstDayOfMonth(LocalDate date) {
        return date.with(TemporalAdjusters.firstDayOfMonth());
    }

    /** The last day of the month that {@code date} is in. */
    public static LocalDate lastDayOfMonth(LocalDate date) {
        return date.with(TemporalAdjusters.lastDayOfMonth());
    }

    /** Whole days from {@code from} to {@code to}; negative when {@code to} is earlier. */
    public static long daysBetween(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to);
    }

    /** {@code true} when {@code from <= date <= to} (both ends included). */
    public static boolean isBetweenInclusive(LocalDate date, LocalDate from, LocalDate to) {
        return !date.isBefore(from) && !date.isAfter(to);
    }

    /**
     * {@code true} when {@code expiresAt} has been reached. Same rule as the login lock: still valid while
     * {@code now < expiresAt}. A {@code null} expiry means "never expires".
     */
    public static boolean isExpired(Instant expiresAt, Clock clock) {
        return expiresAt != null && !now(clock).isBefore(expiresAt);
    }

    /** ISO date as the API sends it: {@code 2026-12-13}. {@code null} stays {@code null}. */
    public static String formatIsoDate(LocalDate date) {
        return date == null ? null : DateTimeFormatter.ISO_LOCAL_DATE.format(date);
    }

    /** ISO-8601 UTC as the API sends it: {@code 2026-12-13T08:30:00Z}. {@code null} stays {@code null}. */
    public static String formatIsoInstant(Instant instant) {
        return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
    }

    /**
     * Formats a date with a pattern, for example {@code "dd/MM/yyyy"} in a report file. API responses use ISO
     * instead; the screen formats dates itself.
     */
    public static String format(LocalDate date, String pattern) {
        return date == null ? null : DateTimeFormatter.ofPattern(pattern).format(date);
    }

    /**
     * Reads {@code yyyy-MM-dd}.
     *
     * @return the date, or {@code null} when the text is blank or not a valid date
     */
    public static LocalDate parseIsoDateOrNull(String text) {
        String stripped = StringUtils.stripToNull(text);
        if (stripped == null) {
            return null;
        }
        try {
            return LocalDate.parse(stripped, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException ex) {
            // "not a date" is an expected answer of this method, so it becomes null instead of an error
            return null;
        }
    }

    /** The calendar date in {@code zone} at that moment. */
    public static LocalDate toLocalDate(Instant instant, ZoneId zone) {
        return instant == null ? null : LocalDate.ofInstant(instant, zone);
    }

    /** {@code true} when {@code date} is today in {@code zone}. */
    public static boolean isToday(LocalDate date, Clock clock, ZoneId zone) {
        return date != null && date.equals(today(clock, zone));
    }

    /** {@code true} when the moment is before now. */
    public static boolean isPast(Instant instant, Clock clock) {
        return instant != null && instant.isBefore(now(clock));
    }

    /** {@code true} when the moment is after now. */
    public static boolean isFuture(Instant instant, Clock clock) {
        return instant != null && instant.isAfter(now(clock));
    }

    /** {@code true} when both moments fall on the same calendar day in {@code zone}. */
    public static boolean isSameDay(Instant first, Instant second, ZoneId zone) {
        if (first == null || second == null) {
            return false;
        }
        return toLocalDate(first, zone).equals(toLocalDate(second, zone));
    }

    /** {@code true} on Saturday and Sunday. */
    public static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    /** The Monday of the week that {@code date} is in. */
    public static LocalDate startOfWeek(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /** The Sunday of the week that {@code date} is in. */
    public static LocalDate endOfWeek(LocalDate date) {
        return date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
    }

    /** 1 January of the year that {@code date} is in. */
    public static LocalDate firstDayOfYear(LocalDate date) {
        return date.with(TemporalAdjusters.firstDayOfYear());
    }

    /** 31 December of the year that {@code date} is in. */
    public static LocalDate lastDayOfYear(LocalDate date) {
        return date.with(TemporalAdjusters.lastDayOfYear());
    }

    /** Every date from {@code from} to {@code to}, both included (empty when {@code to} is earlier). */
    public static List<LocalDate> datesBetween(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            return List.of();
        }
        return from.datesUntil(to.plusDays(1)).toList();
    }

    /** Whole hours between two moments; negative when {@code to} is earlier. */
    public static long hoursBetween(Instant from, Instant to) {
        return ChronoUnit.HOURS.between(from, to);
    }

    /** Whole minutes between two moments; negative when {@code to} is earlier. */
    public static long minutesBetween(Instant from, Instant to) {
        return ChronoUnit.MINUTES.between(from, to);
    }

    /** Full years from {@code birthDate} to {@code today}, e.g. an employee's age. */
    public static int ageInYears(LocalDate birthDate, LocalDate today) {
        return Period.between(birthDate, today).getYears();
    }

    /** The later moment; a {@code null} is ignored. */
    public static Instant max(Instant first, Instant second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return first.isAfter(second) ? first : second;
    }

    /** The earlier moment; a {@code null} is ignored. */
    public static Instant min(Instant first, Instant second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return first.isBefore(second) ? first : second;
    }

    /**
     * Formats a moment as wall-clock time in {@code zone}, e.g. {@code "dd/MM/yyyy HH:mm"} on a printed receipt.
     * {@code null} stays {@code null}.
     */
    public static String formatDateTime(Instant instant, ZoneId zone, String pattern) {
        if (instant == null) {
            return null;
        }
        return DateTimeFormatter.ofPattern(pattern).format(toLocalDateTime(instant, zone));
    }

    /**
     * Reads ISO-8601 UTC, e.g. {@code 2026-12-13T08:30:00Z}.
     *
     * @return the moment, or {@code null} when the text is blank or not valid
     */
    public static Instant parseIsoInstantOrNull(String text) {
        String stripped = StringUtils.stripToNull(text);
        if (stripped == null) {
            return null;
        }
        try {
            return Instant.parse(stripped);
        } catch (DateTimeParseException ex) {
            // "not a moment" is an expected answer of this method, so it becomes null instead of an error
            return null;
        }
    }
}
