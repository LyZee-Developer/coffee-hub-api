package com.coffeehub.util;

import static org.assertj.core.api.Assertions.assertThat;

import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.security.SessionAuthentication;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

class SecurityUtilsTest {

    private static final String COOKIE = "CH_SESSION";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void findCookieValue_returnsTheValueOfTheNamedCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("other", "x"), new Cookie(COOKIE, "token-1"));

        assertThat(SecurityUtils.findCookieValue(request, COOKIE)).contains("token-1");
    }

    @Test
    void findCookieValue_skipsABlankCookieAndKeepsLooking() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(COOKIE, " "), new Cookie(COOKIE, "token-2"));

        assertThat(SecurityUtils.findCookieValue(request, COOKIE)).contains("token-2");
    }

    @Test
    void findCookieValue_isEmptyWithoutCookies() {
        assertThat(SecurityUtils.findCookieValue(new MockHttpServletRequest(), COOKIE)).isEmpty();
    }

    @Test
    void currentUser_isEmptyWhenNobodyIsSignedIn() {
        assertThat(SecurityUtils.currentUser()).isEmpty();
    }

    @Test
    void currentUser_isEmptyForAnAnonymousRequest() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        assertThat(SecurityUtils.currentUser()).isEmpty();
    }

    @Test
    void currentUser_returnsTheSignedInUser() {
        AuthenticatedUser user = new AuthenticatedUser(1L, 10L, 3L, "Demo Coffee Co.", "Test Person",
                "test@example.test", null, EmployeeRole.CASHIER, null, Instant.parse("2026-12-13T10:00:00Z"), true);
        SecurityContextHolder.getContext().setAuthentication(new SessionAuthentication(user));

        assertThat(SecurityUtils.currentUser()).contains(user);
    }
}
