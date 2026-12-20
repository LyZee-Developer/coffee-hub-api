package com.coffeehub.util;

import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Null handling helpers.
 *
 * <p>Look in {@link java.util.Objects} first ({@code requireNonNull}, {@code requireNonNullElse}, {@code equals});
 * this class only adds what {@code Objects} does not have. Careful when importing: Spring has its own
 * {@code org.springframework.util.ObjectUtils}.
 *
 * <pre>{@code
 * Long branchId = ObjectUtils.mapIfNotNull(employee.getBranch(), Branch::getId);   // null when there is no branch
 * String name = ObjectUtils.firstNonNull(nickname, fullName, "Guest");
 * ObjectUtils.isNullOrEmpty(List.of());                                      // true
 * }</pre>
 */
public final class ObjectUtils {

    private ObjectUtils() {
    }

    /**
     * Returns {@code value}, or {@code defaultValue} when it is {@code null}. Unlike
     * {@code Objects.requireNonNullElse}, the default may itself be {@code null}.
     */
    public static <T> T defaultIfNull(T value, T defaultValue) {
        return value == null ? defaultValue : value;
    }

    /** The first value that is not {@code null}, or {@code null} when all are. */
    @SafeVarargs
    public static <T> T firstNonNull(T... values) {
        for (T value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    /** Applies {@code mapper} when {@code value} is not {@code null}; otherwise returns {@code null}. */
    public static <T, R> R mapIfNotNull(T value, Function<T, R> mapper) {
        return value == null ? null : mapper.apply(value);
    }

    /** {@code true} when at least one value is {@code null}. */
    public static boolean anyNull(Object... values) {
        for (Object value : values) {
            if (value == null) {
                return true;
            }
        }
        return false;
    }

    /** {@code true} when every value is {@code null}. */
    public static boolean allNull(Object... values) {
        for (Object value : values) {
            if (value != null) {
                return false;
            }
        }
        return true;
    }

    /** {@code true} for {@code null} and for an empty text, collection, map, Optional or array. */
    public static boolean isNullOrEmpty(Object value) {
        if (value == null) {
            return true;
        }
        if (value instanceof CharSequence text) {
            return text.isEmpty();
        }
        if (value instanceof Collection<?> collection) {
            return collection.isEmpty();
        }
        if (value instanceof Map<?, ?> map) {
            return map.isEmpty();
        }
        if (value instanceof Optional<?> optional) {
            return optional.isEmpty();
        }
        if (value.getClass().isArray()) {
            return Array.getLength(value) == 0;
        }
        return false;
    }

    /** {@code true} when no value is {@code null}. */
    public static boolean allNotNull(Object... values) {
        return !anyNull(values);
    }

    /** The opposite of {@link #isNullOrEmpty}. */
    public static boolean isNotEmpty(Object value) {
        return !isNullOrEmpty(value);
    }

    /** {@code true} when {@code value} equals one of the candidates: {@code equalsAny(role, OWNER, MANAGER)}. */
    @SafeVarargs
    public static <T> boolean equalsAny(T value, T... candidates) {
        for (T candidate : candidates) {
            if (Objects.equals(value, candidate)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Fails fast with a clear message when a value that must be there is {@code null}: "branchId must not be null."
     * Use it for programming mistakes; for user input use Bean Validation or {@code ValidationUtils}.
     */
    public static <T> T requireNonNull(T value, String name) {
        return Objects.requireNonNull(value, name + " must not be null.");
    }

    /** {@code value.toString()}, or {@code null} when the value is {@code null}. */
    public static String toStringOrNull(Object value) {
        return value == null ? null : value.toString();
    }

    /** The value as {@code type}, or {@code null} when it is not that type (instead of a ClassCastException). */
    public static <T> T castOrNull(Object value, Class<T> type) {
        return type.isInstance(value) ? type.cast(value) : null;
    }

    /** Compares two values, with {@code null} counted as the biggest (it sorts last). */
    public static <T extends Comparable<? super T>> int compareNullsLast(T first, T second) {
        return Comparator.<T>nullsLast(Comparator.naturalOrder()).compare(first, second);
    }
}
