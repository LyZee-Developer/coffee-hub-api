package com.coffeehub.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Spring loads the CSRF token lazily, so without this the XSRF-TOKEN cookie would only appear when something reads
 * the token. Touching it here sets the cookie on every response that does not have one yet (the repository does
 * nothing when the request already carries it).
 */
@RequiredArgsConstructor
public class CsrfCookieFilter extends OncePerRequestFilter {

    /** Requests that issue their own fresh token (login), to avoid two Set-Cookie headers. */
    private final RequestMatcher skip;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!skip.matches(request)) {
            Object token = request.getAttribute(CsrfToken.class.getName());
            if (token instanceof CsrfToken csrfToken) {
                csrfToken.getToken();
            }
        }
        chain.doFilter(request, response);
    }
}
