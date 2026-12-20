package com.coffeehub.security;

import com.coffeehub.constant.RoleConstant;
import java.util.List;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** Authenticated session; the principal is the {@link AuthenticatedUser}. */
public class SessionAuthentication extends AbstractAuthenticationToken {

    private final AuthenticatedUser user;

    public SessionAuthentication(AuthenticatedUser user) {
        super(List.of(new SimpleGrantedAuthority(RoleConstant.AUTHORITY_PREFIX + user.roleCode())));
        this.user = user;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return null;
    }

    @Override
    public Object getPrincipal() {
        return user;
    }

    @Override
    public String getName() {
        return String.valueOf(user.accountId());
    }
}
