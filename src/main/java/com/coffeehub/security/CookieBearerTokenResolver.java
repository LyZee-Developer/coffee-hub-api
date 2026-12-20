package com.coffeehub.security;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.util.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Reads the session token only from the {@code CH_SESSION} cookie: never from the Authorization header, a query
 * parameter or a body. Public endpoints ignore the cookie, so a stale or expired one cannot break sign-in or
 * sign-out.
 */
@RequiredArgsConstructor
public class CookieBearerTokenResolver implements BearerTokenResolver {

    private final RequestMatcher ignoreCookie;

    @Override
    public String resolve(HttpServletRequest request) {
        if (ignoreCookie.matches(request)) {
            return null;
        }
        // BearerTokenResolver's contract: null means "no token"
        return SecurityUtils.findCookieValue(request, AuthConstant.SESSION_COOKIE).orElse(null);
    }
}
