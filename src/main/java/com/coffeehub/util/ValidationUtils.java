package com.coffeehub.util;

import com.coffeehub.dto.ApiResponse;
import com.coffeehub.exception.ValidationFailedException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class ValidationUtils {

    public static final int BCRYPT_MAX_BYTES = 72;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9 ()\\-]{6,32}$");

    private static final Pattern ALPHANUMERIC_PATTERN = Pattern.compile("^[A-Za-z0-9]+$");
    private static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private ValidationUtils() {
    }

    public static void require(boolean condition, String field, String message) {
        if (!condition) {
            throw new ValidationFailedException(field, message);
        }
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.strip()).matches();
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone.strip()).matches();
    }

    public static boolean isLengthBetween(String value, int min, int max) {
        return value != null && value.length() >= min && value.length() <= max;
    }

    public static int utf8Length(String value) {
        return value == null ? 0 : value.getBytes(StandardCharsets.UTF_8).length;
    }

    public static boolean fitsInUtf8Bytes(String value, int maxBytes) {
        return utf8Length(value) <= maxBytes;
    }

    public static boolean fitsBcrypt(String password) {
        return fitsInUtf8Bytes(password, BCRYPT_MAX_BYTES);
    }

    public static void requireNotNull(Object value, String field, String message) {
        require(value != null, field, message);
    }

    public static void requireNotBlank(String value, String field, String message) {
        require(StringUtils.hasText(value), field, message);
    }

    public static void requirePositive(Long value, String field, String message) {
        require(NumberUtils.isPositive(value), field, message);
    }

    public static boolean isValidUrl(String url) {
        if (StringUtils.isBlank(url)) {
            return false;
        }
        try {
            URI uri = new URI(url.strip());
            String scheme = uri.getScheme();
            boolean isWebScheme = "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
            return isWebScheme && uri.getHost() != null;
        } catch (URISyntaxException ex) {
            // "not a URL" is the expected answer of this method, so it becomes false instead of an error
            return false;
        }
    }

    public static boolean isAlphanumeric(String value) {
        return value != null && ALPHANUMERIC_PATTERN.matcher(value).matches();
    }

    public static boolean isValidUuid(String value) {
        return value != null && UUID_PATTERN.matcher(value).matches();
    }

    public static boolean isValidDateRange(LocalDate from, LocalDate to) {
        return from != null && to != null && !to.isBefore(from);
    }

    public static boolean isNotInFuture(LocalDate date, LocalDate today) {
        return date != null && !date.isAfter(today);
    }

    public static final class FieldErrors {

        private final List<ApiResponse.FieldErrorItem> issues = new ArrayList<>();

        public FieldErrors add(String field, String message) {
            issues.add(new ApiResponse.FieldErrorItem(field, message));
            return this;
        }

        public FieldErrors addIf(boolean hasProblem, String field, String message) {
            if (hasProblem) {
                add(field, message);
            }
            return this;
        }

        public boolean hasErrors() {
            return !issues.isEmpty();
        }

        public void throwIfAny() {
            if (hasErrors()) {
                throw new ValidationFailedException(issues);
            }
        }
    }
}
