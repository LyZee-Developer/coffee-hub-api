package com.coffeehub.util;

import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.security.AuthenticatedUser;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Small security helpers for code that has no {@code @AuthenticationPrincipal} parameter (filters, token
 * resolvers). In controllers keep using {@code @AuthenticationPrincipal AuthenticatedUser user}.
 *
 * <p>Never log the values these methods return: they are session and CSRF tokens.
 *
 * <pre>{@code
 * Optional<String> token = SecurityUtils.findCookieValue(request, AuthConstant.SESSION_COOKIE);
 * boolean mustChange = SecurityUtils.currentUser()
 *         .map(AuthenticatedUser::passwordChangeRequired)
 *         .orElse(false);
 * long businessId = SecurityUtils.requireCurrentUser().businessId();
 * log.info("Password reset for {}", SecurityUtils.maskEmail(email));   // "d***@example.com"
 * }</pre>
 */
public final class SecurityUtils {

    private static final String EMAIL_MASK = "***";
    private static final int PHONE_VISIBLE_DIGITS = 3;
    private static final String SHA_256 = "SHA-256";

    /** One shared generator: it is thread-safe and slow to create. */
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private SecurityUtils() {
    }

    /**
     * Finds the first cookie called {@code name} that has a non-blank value. A blank cookie with that name is
     * skipped, not returned.
     *
     * @return the cookie value, or empty when the request has no such cookie
     */
    public static Optional<String> findCookieValue(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        return Arrays.stream(cookies)
                .filter(cookie -> name.equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(value -> value != null && !value.isBlank())
                .findFirst();
    }

    /**
     * The signed-in user of the current request.
     *
     * @return the user, or empty when nobody is signed in (no authentication, or an anonymous one)
     */
    public static Optional<AuthenticatedUser> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    /**
     * The signed-in user of the current request, for code that cannot work without one.
     *
     * @throws AuthenticationCredentialsNotFoundException when nobody is signed in; the API answers 401
     */
    public static AuthenticatedUser requireCurrentUser() {
        return currentUser().orElseThrow(() -> new AuthenticationCredentialsNotFoundException("No signed-in user."));
    }

    /** {@code true} when someone is signed in and has exactly this role. */
    public static boolean hasRole(EmployeeRole role) {
        return currentUser()
                .map(user -> user.role() == role)
                .orElse(false);
    }

    /**
     * Compares two secrets (tokens, codes) in constant time. Why not {@code equals}: it stops at the first
     * different character, and the time it takes can leak how much of a guess was right.
     *
     * @return {@code true} when both are non-null and equal
     */
    public static boolean constantTimeEquals(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Hides most of an email so it can appear in a log: "dara@example.com" becomes "d***@example.com". Text
     * without "@" is fully hidden.
     */
    public static String maskEmail(String email) {
        if (email == null) {
            return null;
        }
        int atIndex = email.indexOf('@');
        if (atIndex <= 0) {
            return EMAIL_MASK;
        }
        return email.charAt(0) + EMAIL_MASK + email.substring(atIndex);
    }

    /** {@code true} when someone is signed in. */
    public static boolean isAuthenticated() {
        return currentUser().isPresent();
    }

    /** The signed-in employee's id. */
    public static Optional<Long> currentEmployeeId() {
        return currentUser().map(AuthenticatedUser::employeeId);
    }

    /** The signed-in user's business id. Always filter tenant data by this, never by an id from the client. */
    public static Optional<Long> currentBusinessId() {
        return currentUser().map(AuthenticatedUser::businessId);
    }

    /** The branch chosen in the session, or empty when none is chosen or nobody is signed in. */
    public static Optional<Long> currentBranchId() {
        return currentUser().map(AuthenticatedUser::branchId);
    }

    /** {@code true} when the signed-in user is an owner. */
    public static boolean isOwner() {
        return hasRole(EmployeeRole.OWNER);
    }

    /** {@code true} when the signed-in user has one of these roles. */
    public static boolean hasAnyRole(EmployeeRole... roles) {
        for (EmployeeRole role : roles) {
            if (hasRole(role)) {
                return true;
            }
        }
        return false;
    }

    /** Hides all but the last 3 digits so a phone can appear in a log: "012345678" becomes "******678". */
    public static String maskPhone(String phone) {
        return StringUtils.mask(phone, PHONE_VISIBLE_DIGITS);
    }

    /**
     * A random, URL-safe token (for example a reset link), made from {@code byteCount} secure random bytes. Use
     * at least 32 bytes. Store only its {@link #sha256Hex hash}, never the token itself.
     */
    public static String randomToken(int byteCount) {
        byte[] bytes = new byte[byteCount];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * SHA-256 of the text as lowercase hex, for storing a random token safely. <b>Never use it for passwords</b>:
     * passwords always go through the {@code PasswordEncoder} (BCrypt).
     */
    public static String sha256Hex(String text) {
        try {
            byte[] hash = MessageDigest.getInstance(SHA_256).digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            // every Java runtime must support SHA-256, so this means a broken runtime
            throw new IllegalStateException("SHA-256 is not available.", ex);
        }
    }
}
