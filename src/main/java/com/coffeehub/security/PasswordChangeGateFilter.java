package com.coffeehub.security;

import com.coffeehub.exception.PasswordChangeRequiredException;
import com.coffeehub.util.SecurityUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * The password-change gate (Feature 2 contract 1.2): while the signed-in account still has a temporary password,
 * every authenticated call except the {@code allowed} ones is answered with 403 {@code PASSWORD_CHANGE_REQUIRED}.
 * Placed right after the session is authenticated, so the order of checks is CSRF, 401, this gate, then roles
 * (contract 3.10.1). Anonymous requests pass through untouched: the authorization step answers them with 401.
 */
@RequiredArgsConstructor
public class PasswordChangeGateFilter extends OncePerRequestFilter {

    private final HandlerExceptionResolver resolver;
    private final RequestMatcher allowed;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean passwordChangeRequired = SecurityUtils.currentUser()
                .map(AuthenticatedUser::passwordChangeRequired)
                .orElse(false);
        if (passwordChangeRequired && !allowed.matches(request)) {
            resolver.resolveException(request, response, null, new PasswordChangeRequiredException());
            return;
        }
        chain.doFilter(request, response);
    }
}
