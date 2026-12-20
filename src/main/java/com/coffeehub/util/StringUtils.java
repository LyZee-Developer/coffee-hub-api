package com.coffeehub.util;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Null-safe text helpers used by request records, queries and services.
 *
 * <p>Careful when importing: Spring has its own {@code org.springframework.util.StringUtils} (for example
 * {@code hasText}). This class is {@code com.coffeehub.util.StringUtils}.
 *
 * <pre>{@code
 * StringUtils.strip("  dara@example.com ");    // "dara@example.com"
 * StringUtils.stripToNull("   ");               // null  (blank optional field)
 * StringUtils.normalizeEmail(" Dara@Ex.com ");  // "dara@ex.com"
 * StringUtils.truncate("Cappuccino", 6);        // "Cap..."
 * StringUtils.mask("012345678", 3);             // "******678"
 * StringUtils.escapeLike("50%_off", '!');       // "50!%!_off"
 * }</pre>
 */
public final class StringUtils {

    private static final String ELLIPSIS = "...";
    private static final char MASK_CHARACTER = '*';
    private static final int MAX_INITIALS = 2;
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern DIGITS = Pattern.compile("\\d+");
    private static final Pattern ACCENT_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NOT_SLUG_CHARACTERS = Pattern.compile("[^a-z0-9]+");
    private static final Pattern EDGE_DASHES = Pattern.compile("^-+|-+$");

    private StringUtils() {
    }

    /**
     * Removes leading and trailing whitespace (Unicode aware, like {@link String#strip()}).
     *
     * @return the stripped text, or {@code null} when {@code value} is {@code null}
     */
    public static String strip(String value) {
        return value == null ? null : value.strip();
    }

    /**
     * Like {@link #strip(String)}, but blank text becomes {@code null}. Use it for optional fields where
     * "nothing typed" and "only spaces typed" mean the same thing.
     */
    public static String stripToNull(String value) {
        String stripped = strip(value);
        return stripped == null || stripped.isEmpty() ? null : stripped;
    }

    /** {@code true} when the text is {@code null}, empty or only whitespace. */
    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** {@code true} when the text has at least one character that is not whitespace. */
    public static boolean hasText(String value) {
        return !isBlank(value);
    }

    /** Returns {@code value}, or {@code defaultValue} when {@code value} is blank. */
    public static String defaultIfBlank(String value, String defaultValue) {
        return isBlank(value) ? defaultValue : value;
    }

    /**
     * Lower-cases with {@link Locale#ROOT}. Why not plain {@code toLowerCase()}: on a server with a Turkish locale
     * "EMAIL" would become "emaıl" (dotless i) and lookups would fail.
     *
     * @return the lower-case text, or {@code null} when {@code value} is {@code null}
     */
    public static String toLowerCase(String value) {
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    /**
     * Strips and lower-cases an email, so " Dara@Example.com" and "dara@example.com" are the same account. Matches
     * the {@code lower(email)} unique index in the database.
     */
    public static String normalizeEmail(String email) {
        return toLowerCase(strip(email));
    }

    /** Upper-cases the first letter only: "dara" becomes "Dara". Blank text is returned as it is. */
    public static String capitalize(String value) {
        if (isBlank(value)) {
            return value;
        }
        return value.substring(0, 1).toUpperCase(Locale.ROOT) + value.substring(1);
    }

    /**
     * Shortens text to at most {@code maxLength} characters, ending with "..." when it was cut. Lengths are counted
     * like {@link String#length()}.
     */
    public static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        if (maxLength <= ELLIPSIS.length()) {
            return value.substring(0, maxLength);
        }
        return value.substring(0, maxLength - ELLIPSIS.length()) + ELLIPSIS;
    }

    /**
     * Hides all but the last {@code visibleCount} characters, for showing a phone or code safely:
     * {@code mask("012345678", 3)} is "******678".
     */
    public static String mask(String value, int visibleCount) {
        if (value == null) {
            return null;
        }
        int maskedCount = Math.max(0, value.length() - visibleCount);
        return String.valueOf(MASK_CHARACTER).repeat(maskedCount) + value.substring(maskedCount);
    }

    /**
     * Escapes the LIKE wildcards {@code %} and {@code _} (and the escape character itself), so the user's text is
     * matched literally. The query must declare the same character, e.g. {@code like :pattern escape '!'}.
     *
     * @param text   the user's search text, not {@code null}
     * @param escape the escape character declared in the query
     */
    public static String escapeLike(String text, char escape) {
        StringBuilder escaped = new StringBuilder(text.length() + 4);
        for (char c : text.toCharArray()) {
            if (c == escape || c == '%' || c == '_') {
                escaped.append(escape);
            }
            escaped.append(c);
        }
        return escaped.toString();
    }

    /** {@code true} when the text is {@code null} or has no characters (spaces count as characters). */
    public static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }

    /** Same as {@link #hasText}: at least one character that is not whitespace. */
    public static boolean isNotBlank(String value) {
        return !isBlank(value);
    }

    /** Turns {@code null} into "", so the result can be joined or compared safely. */
    public static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /** Like {@link #strip(String)}, but {@code null} becomes "". */
    public static String stripToEmpty(String value) {
        return nullToEmpty(strip(value));
    }

    /** Upper-cases with {@link Locale#ROOT} (see {@link #toLowerCase} for why). {@code null} stays {@code null}. */
    public static String toUpperCase(String value) {
        return value == null ? null : value.toUpperCase(Locale.ROOT);
    }

    /** Compares ignoring case; two {@code null}s are equal. */
    public static boolean equalsIgnoreCase(String first, String second) {
        if (first == null) {
            return second == null;
        }
        return first.equalsIgnoreCase(second);
    }

    /** {@code true} when {@code text} contains {@code search}, ignoring case. {@code null} gives {@code false}. */
    public static boolean containsIgnoreCase(String text, String search) {
        if (text == null || search == null) {
            return false;
        }
        return text.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    /** {@code true} when {@code text} starts with {@code prefix}, ignoring case. */
    public static boolean startsWithIgnoreCase(String text, String prefix) {
        if (text == null || prefix == null) {
            return false;
        }
        return text.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    /** Strips the ends and turns every run of spaces into one: "  Iced   latte " becomes "Iced latte". */
    public static String normalizeSpaces(String value) {
        if (value == null) {
            return null;
        }
        return WHITESPACE.matcher(value.strip()).replaceAll(" ");
    }

    /** Removes every whitespace character: "012 345 678" becomes "012345678". */
    public static String removeWhitespace(String value) {
        if (value == null) {
            return null;
        }
        return WHITESPACE.matcher(value).replaceAll("");
    }

    /** The first {@code length} characters (or the whole text when it is shorter). */
    public static String left(String value, int length) {
        if (value == null || value.length() <= length) {
            return value;
        }
        return value.substring(0, Math.max(0, length));
    }

    /** The last {@code length} characters (or the whole text when it is shorter). */
    public static String right(String value, int length) {
        if (value == null || value.length() <= length) {
            return value;
        }
        return value.substring(value.length() - Math.max(0, length));
    }

    /** Pads on the left up to {@code length}: {@code padLeft("42", 5, '0')} is "00042" (receipt numbers). */
    public static String padLeft(String value, int length, char padding) {
        String text = nullToEmpty(value);
        if (text.length() >= length) {
            return text;
        }
        return String.valueOf(padding).repeat(length - text.length()) + text;
    }

    /** Joins the parts that have text, stripped: {@code ["Dara", " ", "Sok"]} with " " gives "Dara Sok". */
    public static String joinNonBlank(Collection<String> parts, String separator) {
        if (parts == null) {
            return "";
        }
        List<String> partsWithText = new ArrayList<>();
        for (String part : parts) {
            if (hasText(part)) {
                partsWithText.add(part.strip());
            }
        }
        return String.join(separator, partsWithText);
    }

    /**
     * Splits on a separator (plain text, not a regex), strips each part and skips blank ones:
     * {@code splitToList(" a, ,b ", ",")} gives {@code ["a", "b"]}.
     */
    public static List<String> splitToList(String text, String separator) {
        List<String> parts = new ArrayList<>();
        if (isBlank(text)) {
            return parts;
        }
        for (String part : text.split(Pattern.quote(separator))) {
            if (hasText(part)) {
                parts.add(part.strip());
            }
        }
        return parts;
    }

    /** {@code true} when the text is only the digits 0-9, e.g. "0123". Empty or {@code null} is {@code false}. */
    public static boolean isDigits(String value) {
        return value != null && DIGITS.matcher(value).matches();
    }

    /**
     * Text for a URL or file name: "Iced Latté (Large)" becomes "iced-latte-large". Accents are removed; letters
     * outside a-z (for example Khmer) are dropped, so check the result is not empty.
     */
    public static String toSlug(String value) {
        if (isBlank(value)) {
            return "";
        }
        String withoutAccents = ACCENT_MARKS.matcher(Normalizer.normalize(value.strip(), Normalizer.Form.NFD))
                .replaceAll("");
        String dashed = NOT_SLUG_CHARACTERS.matcher(withoutAccents.toLowerCase(Locale.ROOT)).replaceAll("-");
        return EDGE_DASHES.matcher(dashed).replaceAll("");
    }

    /** Up to two first letters, upper case, for an avatar: "dara sok" gives "DS". Blank gives "". */
    public static String initials(String fullName) {
        List<String> words = splitToList(normalizeSpaces(fullName), " ");
        StringBuilder initials = new StringBuilder();
        for (int index = 0; index < words.size() && index < MAX_INITIALS; index++) {
            initials.append(words.get(index).charAt(0));
        }
        return initials.toString().toUpperCase(Locale.ROOT);
    }
}
