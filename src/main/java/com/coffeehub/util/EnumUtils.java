package com.coffeehub.util;

import com.coffeehub.exception.ValidationFailedException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Looks up enum values from text (query parameters, stored strings). Matching ignores case and surrounding spaces.
 *
 * <p>For request bodies Spring already turns {@code "MANAGER"} into {@code EmployeeRole.MANAGER}; use this class
 * when the text arrives some other way.
 *
 * <pre>{@code
 * Optional<EmployeeRole> role = EnumUtils.findByName(EmployeeRole.class, "manager");   // MANAGER
 * EnumUtils.isValidName(EmployeeRole.class, "BARISTA");                              // false
 * EnumUtils.names(EmployeeRole.class);                                               // [OWNER, MANAGER, CASHIER]
 * }</pre>
 */
public final class EnumUtils {

    private EnumUtils() {
    }

    /** The constant whose name matches the text, or empty when none does (or the text is blank). */
    public static <E extends Enum<E>> Optional<E> findByName(Class<E> enumType, String name) {
        String stripped = StringUtils.stripToNull(name);
        if (stripped == null) {
            return Optional.empty();
        }
        for (E constant : enumType.getEnumConstants()) {
            if (constant.name().equalsIgnoreCase(stripped)) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }

    /** Like {@link #findByName}, but returns {@code null} when nothing matches. */
    public static <E extends Enum<E>> E findByNameOrNull(Class<E> enumType, String name) {
        return findByName(enumType, name).orElse(null);
    }

    /** {@code true} when the text matches one of the constants. */
    public static <E extends Enum<E>> boolean isValidName(Class<E> enumType, String name) {
        return findByName(enumType, name).isPresent();
    }

    /** All constant names in declaration order, e.g. for an error message listing the allowed values. */
    public static <E extends Enum<E>> List<String> names(Class<E> enumType) {
        List<String> names = new ArrayList<>();
        for (E constant : enumType.getEnumConstants()) {
            names.add(constant.name());
        }
        return names;
    }

    /** Like {@link #findByName}, but returns {@code defaultValue} when nothing matches. */
    public static <E extends Enum<E>> E findByNameOrDefault(Class<E> enumType, String name, E defaultValue) {
        return findByName(enumType, name).orElse(defaultValue);
    }

    /**
     * Like {@link #findByName}, but an unknown value stops the request with a field error that lists the allowed
     * values: "Use one of: OWNER, MANAGER, CASHIER."
     *
     * @throws ValidationFailedException when nothing matches
     */
    public static <E extends Enum<E>> E findByNameOrThrow(Class<E> enumType, String name, String field) {
        return findByName(enumType, name)
                .orElseThrow(() -> new ValidationFailedException(field, "Use one of: " + namesAsText(enumType) + "."));
    }

    /**
     * Finds a constant by its own key instead of its name, e.g. {@code findBy(EmployeeSortField.class,
     * EmployeeSortField::getKey, "fullName")}. Matching ignores case.
     */
    public static <E extends Enum<E>> Optional<E> findBy(Class<E> enumType, Function<E, String> keyOf, String key) {
        String stripped = StringUtils.stripToNull(key);
        if (stripped == null) {
            return Optional.empty();
        }
        for (E constant : enumType.getEnumConstants()) {
            if (stripped.equalsIgnoreCase(keyOf.apply(constant))) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }

    /** Reads several names into a set, skipping unknown ones: {@code ["owner", "x"]} gives {@code {OWNER}}. */
    public static <E extends Enum<E>> Set<E> findAllByName(Class<E> enumType, Collection<String> names) {
        Set<E> result = EnumSet.noneOf(enumType);
        if (names == null) {
            return result;
        }
        for (String name : names) {
            findByName(enumType, name).ifPresent(result::add);
        }
        return result;
    }

    /** All names joined for a message: "OWNER, MANAGER, CASHIER". */
    public static <E extends Enum<E>> String namesAsText(Class<E> enumType) {
        return String.join(", ", names(enumType));
    }

    /** {@code true} when {@code value} is one of the options: {@code isAnyOf(role, OWNER, MANAGER)}. */
    @SafeVarargs
    public static <E extends Enum<E>> boolean isAnyOf(E value, E... options) {
        for (E option : options) {
            if (value == option) {
                return true;
            }
        }
        return false;
    }
}
