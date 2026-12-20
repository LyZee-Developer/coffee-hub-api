package com.coffeehub.security;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.service.SessionUserService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

/**
 * Turns a verified JWT into an authentication by reloading the account and employee: a disabled account, an
 * inactive employee or a token older than the last password change is rejected (401) on every request.
 */
@RequiredArgsConstructor
public class SessionAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final SessionUserService sessionUserService;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Long accountId = parseId(jwt.getSubject());
        Long employeeId = parseId(jwt.getClaim(AuthConstant.CLAIM_EMPLOYEE));
        Object branch = jwt.getClaim(AuthConstant.CLAIM_BRANCH);
        Long branchId = branch == null ? null : parseId(branch);
        Instant issuedAt = jwt.getIssuedAt();
        Instant expiresAt = jwt.getExpiresAt();
        if (accountId == null || employeeId == null || issuedAt == null || expiresAt == null
                || (branch != null && branchId == null)) {
            throw new InvalidBearerTokenException("Invalid session.");
        }
        try {
            return sessionUserService.loadActiveUser(accountId, employeeId, branchId, issuedAt, expiresAt)
                    .map(SessionAuthentication::new)
                    .orElseThrow(() -> new InvalidBearerTokenException("Invalid session."));
        } catch (DataAccessException ex) {
            throw new AuthenticationServiceException("Could not load the session.", ex);
        }
    }

    private static Long parseId(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }
}
