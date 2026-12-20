package com.coffeehub.security;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.util.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.DefaultCsrfToken;

/**
 * Keeps the CSRF token in the readable {@code XSRF-TOKEN} cookie ({@code SameSite=Lax; Path=/}, not HttpOnly) and
 * expects it back in the {@code X-XSRF-TOKEN} header. Written by hand because Spring's cookie repository does not
 * emit the SameSite attribute the contract requires.
 */
@RequiredArgsConstructor
public class SpaCsrfTokenRepository implements CsrfTokenRepository {

    private static final String PARAMETER_NAME = "_csrf";

    private final boolean secure;

    @Override
    public CsrfToken generateToken(HttpServletRequest request) {
        return new DefaultCsrfToken(AuthConstant.CSRF_HEADER, PARAMETER_NAME, UUID.randomUUID().toString());
    }

    /** A null token clears the cookie. */
    @Override
    public void saveToken(CsrfToken token, HttpServletRequest request, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(AuthConstant.CSRF_COOKIE, token == null ? "" : token.getToken())
                .httpOnly(false)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(token == null ? 0 : -1)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @Override
    public CsrfToken loadToken(HttpServletRequest request) {
        // CsrfTokenRepository's contract: null means "no token yet"
        return SecurityUtils.findCookieValue(request, AuthConstant.CSRF_COOKIE)
                .map(value -> new DefaultCsrfToken(AuthConstant.CSRF_HEADER, PARAMETER_NAME, value))
                .orElse(null);
    }
}
