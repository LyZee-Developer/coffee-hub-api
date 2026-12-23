package com.coffeehub.util;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class SecurityUtilsTest {

    private static final String COOKIE = "NAME";

    @Test
    void findCookieValue_returnsTheValueOfTheNamedCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("other", "x"), new Cookie(COOKIE, "value-1"));

        assertThat(SecurityUtils.findCookieValue(request, COOKIE)).contains("value-1");
    }

    @Test
    void findCookieValue_skipsABlankCookieAndKeepsLooking() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(COOKIE, " "), new Cookie(COOKIE, "value-2"));

        assertThat(SecurityUtils.findCookieValue(request, COOKIE)).contains("value-2");
    }

    @Test
    void findCookieValue_isEmptyWithoutCookies() {
        assertThat(SecurityUtils.findCookieValue(new MockHttpServletRequest(), COOKIE)).isEmpty();
    }
}
