package com.coffeehub.security;

import com.coffeehub.config.AuthProperties;
import com.coffeehub.constant.AuthConstant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;

/** Writes and clears the session cookie and the CSRF cookie with the attributes of contract section 1. */
@RequiredArgsConstructor
public class AuthCookieService {

    private final AuthProperties properties;
    private final CsrfTokenRepository csrfTokenRepository;
    private final Clock clock;

    /** A new session (login): Max-Age is exactly the configured session duration (contract section 1). */
    public void writeNewSession(HttpServletResponse response, String token) {
        add(response, sessionCookie(token, properties.sessionDuration()));
    }

    /** Max-Age is the time left until {@code expiresAt}, so a re-issued cookie ends with the original session. */
    public void writeSession(HttpServletResponse response, String token, Instant expiresAt) {
        Duration remaining = Duration.between(Instant.now(clock), expiresAt);
        if (remaining.isNegative()) {
            remaining = Duration.ZERO;
        }
        add(response, sessionCookie(token, remaining));
    }

    public void clearSession(HttpServletResponse response) {
        add(response, sessionCookie("", Duration.ZERO));
    }

    /** New XSRF-TOKEN value (login). */
    public void rotateCsrfToken(HttpServletRequest request, HttpServletResponse response) {
        CsrfToken token = csrfTokenRepository.generateToken(request);
        csrfTokenRepository.saveToken(token, request, response);
    }

    /** Expires XSRF-TOKEN (logout). */
    public void clearCsrfToken(HttpServletRequest request, HttpServletResponse response) {
        csrfTokenRepository.saveToken(null, request, response);
    }

    private ResponseCookie sessionCookie(String value, Duration maxAge) {
        return ResponseCookie.from(AuthConstant.SESSION_COOKIE, value)
                .httpOnly(true)
                .secure(properties.secureCookie())
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
    }

    private static void add(HttpServletResponse response, ResponseCookie cookie) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
