package com.coffeehub.util;

import com.coffeehub.exception.ValidationFailedException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Checks for rules that Bean Validation on the request record cannot express (two fields together, the database,
 * byte lengths). Use {@code @NotBlank}, {@code @Size}, {@code @Email} on the record first.
 *
 * <p>{@link #require} throws {@link ValidationFailedException}, which the API answers with 400
 * {@code VALIDATION_FAILED} and a field error, the same body as Bean Validation errors.
 *
 * <pre>{@code
 * ValidationUtils.require(ValidationUtils.fitsBcrypt(request.newPassword()),
 *         "newPassword", "Use at most 72 characters.");
 * ValidationUtils.require(!request.endDate().isBefore(request.startDate()),
 *         "endDate", "End date must be on or after the start date.");
 * }</pre>
 */
public final class ValidationUtils {

    /** BCrypt only uses the first 72 bytes of a password (contract feature 2, section 3.9a). */
    public static final int BCRYPT_MAX_BYTES = 72;

    /** Shape check only (something@domain.tld); the real proof that an email works is sending to it. */
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    /** Shape check only: optional leading +, then digits, spaces, dashes or brackets (6 to 32 characters). */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9 ()\\-]{6,32}$");

    private static final Pattern ALPHANUMERIC_PATTERN = Pattern.compile("^[A-Za-z0-9]+$");
    private static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private ValidationUtils() {
    }

    /**
     * Stops the request with a field error when {@code condition} is false.
     *
     * @param field   the request field name as the client sends it, e.g. {@code "branchIds"}
     * @param message a message the user can read, e.g. "Choose at least one branch."
     * @throws ValidationFailedException when the condition is false
     */
    public static void require(boolean condition, String field, String message) {
        if (!condition) {
            throw new ValidationFailedException(field, message);
        }
    }

    /** {@code true} when the email has the shape name@domain.tld (blank or {@code null} is {@code false}). */
    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.strip()).matches();
    }

    /** {@code true} when the phone looks like a phone number (blank or {@code null} is {@code false}). */
    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone.strip()).matches();
    }

    /** {@code true} when the text is not {@code null} and its length is between {@code min} and {@code max}. */
    public static boolean isLengthBetween(String value, int min, int max) {
        return value != null && value.length() >= min && value.length() <= max;
    }

    /**
     * Length in UTF-8 bytes, not characters: "abc" is 3 bytes, but each Khmer letter is 3 bytes, so a short Khmer
     * text can be long in bytes.
     */
    public static int utf8Length(String value) {
        return value == null ? 0 : value.getBytes(StandardCharsets.UTF_8).length;
    }

    /** {@code true} when the text is at most {@code maxBytes} bytes in UTF-8. */
    public static boolean fitsInUtf8Bytes(String value, int maxBytes) {
        return utf8Length(value) <= maxBytes;
    }

    /** {@code true} when BCrypt can hash the whole password (at most {@link #BCRYPT_MAX_BYTES} bytes). */
    public static boolean fitsBcrypt(String password) {
        return fitsInUtf8Bytes(password, BCRYPT_MAX_BYTES);
    }

    /** Stops the request with a field error when {@code value} is {@code null}. */
    public static void requireNotNull(Object value, String field, String message) {
        require(value != null, field, message);
    }

    /** Stops the request with a field error when {@code value} is blank. */
    public static void requireNotBlank(String value, String field, String message) {
        require(StringUtils.hasText(value), field, message);
    }

    /** Stops the request with a field error when {@code value} is {@code null}, 0 or negative. */
    public static void requirePositive(Long value, String field, String message) {
        require(NumberUtils.isPositive(value), field, message);
    }

    /** {@code true} for an http or https address with a host, e.g. "https://example.com/menu". */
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

    /** {@code true} when the text is only letters A-Z / a-z and digits. */
    public static boolean isAlphanumeric(String value) {
        return value != null && ALPHANUMERIC_PATTERN.matcher(value).matches();
    }

    /** {@code true} for a UUID like "123e4567-e89b-12d3-a456-426614174000". */
    public static boolean isValidUuid(String value) {
        return value != null && UUID_PATTERN.matcher(value).matches();
    }

    /** {@code true} when both dates are set and {@code to} is not before {@code from}. */
    public static boolean isValidDateRange(LocalDate from, LocalDate to) {
        return from != null && to != null && !to.isBefore(from);
    }

    /** {@code true} when {@code date} is today or earlier (e.g. a hire date). {@code null} is {@code false}. */
    public static boolean isNotInFuture(LocalDate date, LocalDate today) {
        return date != null && !date.isAfter(today);
    }

    /**
     * Collects several field errors and throws them together, so the user sees every problem at once.
     *
     * <pre>{@code
     * ValidationUtils.FieldErrors errors = new ValidationUtils.FieldErrors();
     * errors.addIf(StringUtils.isBlank(request.fullName()), "fullName", "Enter a name.");
     * errors.addIf(request.branchIds().isEmpty(), "branchIds", "Choose at least one branch.");
     * errors.throwIfAny();
     * }</pre>
     */
    public static final class FieldErrors {

        private final List<ValidationFailedException.FieldIssue> issues = new ArrayList<>();

        /** Adds a field error. */
        public FieldErrors add(String field, String message) {
            issues.add(new ValidationFailedException.FieldIssue(field, message));
            return this;
        }

        /** Adds a field error only when {@code hasProblem} is {@code true}. */
        public FieldErrors addIf(boolean hasProblem, String field, String message) {
            if (hasProblem) {
                add(field, message);
            }
            return this;
        }

        /** {@code true} when at least one error was added. */
        public boolean hasErrors() {
            return !issues.isEmpty();
        }

        /**
         * Throws all collected errors as one 400 {@code VALIDATION_FAILED}; does nothing when there are none.
         *
         * @throws ValidationFailedException when at least one error was added
         */
        public void throwIfAny() {
            if (hasErrors()) {
                throw new ValidationFailedException(issues);
            }
        }
    }
}
