package com.coffeehub.util;

import static org.assertj.core.api.Assertions.assertThat;

import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.EmployeeSummary;
import com.coffeehub.dto.RoleSummary;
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

    private static AuthenticatedUser userWithRole(String roleCode) {
        EmployeeSummary employee = new EmployeeSummary(10L, "EMP010", "សុខា", null, "sokha",
                new RoleSummary(2L, roleCode, "តួនាទី", null));
        return new AuthenticatedUser(1L, employee, null, Instant.parse("2026-12-13T10:00:00Z"));
    }

    @Test
    void currentUser_returnsTheSignedInUser() {
        AuthenticatedUser user = userWithRole(RoleConstant.CASHIER);
        SecurityContextHolder.getContext().setAuthentication(new SessionAuthentication(user));

        assertThat(SecurityUtils.currentUser()).contains(user);
        assertThat(SecurityUtils.currentEmployeeId()).contains(10L);
        assertThat(SecurityUtils.currentUsername()).contains("sokha"); // what the audit columns store
    }

    @Test
    void currentEmployeeId_isEmptyWhenNobodyIsSignedIn() {
        assertThat(SecurityUtils.currentEmployeeId()).isEmpty();
        assertThat(SecurityUtils.currentUsername()).isEmpty(); // so the audit columns stay null (dev seed)
    }

    @Test
    void sessionAuthentication_hasTheRolePrefixPlusTheRoleCodeAsAuthority() {
        SessionAuthentication authentication = new SessionAuthentication(userWithRole(RoleConstant.OWNER));

        assertThat(authentication.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_OWNER");
    }

    @Test
    void isOwner_comparesTheRoleCodeIgnoringCase() {
        SecurityContextHolder.getContext().setAuthentication(new SessionAuthentication(userWithRole("owner")));

        assertThat(SecurityUtils.isOwner()).isTrue();
        assertThat(SecurityUtils.hasRole(RoleConstant.MANAGER)).isFalse();
        assertThat(SecurityUtils.hasAnyRole(RoleConstant.MANAGER, RoleConstant.OWNER)).isTrue();
    }
}
