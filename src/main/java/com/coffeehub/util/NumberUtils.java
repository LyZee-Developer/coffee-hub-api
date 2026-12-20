package com.coffeehub.util;

import java.util.Locale;
import java.util.Objects;

/**
 * Null-safe helpers for whole numbers ({@code int}, {@code long}). For money use {@link BigDecimalUtils}, never
 * {@code double}.
 *
 * <pre>{@code
 * NumberUtils.parseLongOrNull(" 42 ");          // 42L
 * NumberUtils.parseLongOrNull("abc");           // null
 * NumberUtils.parseIntOrDefault(null, 20);      // 20
 * NumberUtils.valueOrZero((Integer) null);      // 0
 * NumberUtils.isBetween(5, 1, 10);              // true
 * }</pre>
 */
public final class NumberUtils {

    private NumberUtils() {
    }

    /**
     * Reads a whole number from text.
     *
     * @return the number, or {@code null} when the text is null, blank or not a whole number
     */
    public static Long parseLongOrNull(String value) {
        String stripped = StringUtils.stripToNull(value);
        if (stripped == null) {
            return null;
        }
        try {
            return Long.valueOf(stripped);
        } catch (NumberFormatException ex) {
            // "not a number" is an expected answer of this method, so it becomes null instead of an error
            return null;
        }
    }

    /**
     * Reads an {@code int} from text.
     *
     * @return the number, or {@code defaultValue} when the text is null, blank, not a whole number or too big
     */
    public static int parseIntOrDefault(String value, int defaultValue) {
        Long parsed = parseLongOrNull(value);
        if (parsed == null || parsed < Integer.MIN_VALUE || parsed > Integer.MAX_VALUE) {
            return defaultValue;
        }
        return parsed.intValue();
    }

    /** Treats {@code null} as 0. */
    public static int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    /** Treats {@code null} as 0. */
    public static long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }

    /** {@code true} when the value is not null and greater than 0 (for example a valid database id). */
    public static boolean isPositive(Long value) {
        return value != null && value > 0;
    }

    /** {@code true} when the value is not null and greater than 0. */
    public static boolean isPositive(Integer value) {
        return value != null && value > 0;
    }

    /** {@code true} when {@code min <= value <= max} (both ends included). */
    public static boolean isBetween(long value, long min, long max) {
        return value >= min && value <= max;
    }

    /**
     * Reads an {@code int} from text.
     *
     * @return the number, or {@code null} when the text is null, blank, not a whole number or too big for an int
     */
    public static Integer parseIntOrNull(String value) {
        Long parsed = parseLongOrNull(value);
        if (parsed == null || parsed < Integer.MIN_VALUE || parsed > Integer.MAX_VALUE) {
            return null;
        }
        return parsed.intValue();
    }

    /** Returns {@code value}, or {@code defaultValue} when it is {@code null}. */
    public static long defaultIfNull(Long value, long defaultValue) {
        return value == null ? defaultValue : value;
    }

    /** {@code true} when the value is {@code null} or 0. */
    public static boolean isNullOrZero(Long value) {
        return value == null || value == 0;
    }

    /** {@code true} when the value is not {@code null} and less than 0. */
    public static boolean isNegative(Long value) {
        return value != null && value < 0;
    }

    /**
     * Null-safe equality for {@code Long} ids. Why not {@code ==}: on {@code Long} objects it compares the objects,
     * so {@code 1000L == 1000L} can be {@code false} (it only "works" for -128 to 127).
     */
    public static boolean isEqual(Long first, Long second) {
        return Objects.equals(first, second);
    }

    /** {@code first + second}, but throws {@link ArithmeticException} on overflow instead of turning negative. */
    public static long safeAdd(long first, long second) {
        return Math.addExact(first, second);
    }

    /** {@code first * second}, but throws {@link ArithmeticException} on overflow instead of turning negative. */
    public static long safeMultiply(long first, long second) {
        return Math.multiplyExact(first, second);
    }

    /** {@code long} to {@code int}; throws {@link ArithmeticException} when it does not fit. */
    public static int toIntExact(long value) {
        return Math.toIntExact(value);
    }

    /** Division rounded up: {@code ceilDiv(41, 20)} is 3 (for example pages needed for 41 rows). */
    public static long ceilDiv(long dividend, long divisor) {
        return Math.ceilDiv(dividend, divisor);
    }

    /** {@code value} limited to {@code min..max}: {@code clamp(150, 1, 100)} is 100. */
    public static int clamp(int value, int min, int max) {
        return Math.clamp(value, min, max);
    }

    /** With thousands separators: 1234567 gives "1,234,567". */
    public static String formatWithGrouping(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }
}
