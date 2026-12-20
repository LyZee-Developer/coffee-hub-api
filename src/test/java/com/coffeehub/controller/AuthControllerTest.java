package com.coffeehub.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coffeehub.config.JwtConfig;
import com.coffeehub.config.SecurityConfig;
import com.coffeehub.dto.BusinessSummary;
import com.coffeehub.dto.EmployeeSummary;
import com.coffeehub.dto.SessionResponse;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.RoleSummary;
import com.coffeehub.exception.AccountDisabledException;
import com.coffeehub.exception.AccountLockedException;
import com.coffeehub.exception.InvalidCredentialsException;
import com.coffeehub.exception.BranchNotAllowedException;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.security.SessionTokenService;
import com.coffeehub.service.AuthService;
import com.coffeehub.service.AuthService.IssuedSession;
import com.coffeehub.service.SessionUserService;
import com.coffeehub.vo.auth.LoginRequest;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = {AuthController.class, AuthControllerTest.ProbeController.class})
@Import({SecurityConfig.class, AuthControllerTest.ProbeController.class})
class AuthControllerTest {

    /** Test-only endpoints: a role-protected one and one that blows up. */
    @RestController
    @RequestMapping("/api/v1/probe")
    static class ProbeController {

        @GetMapping("/owner")
        @PreAuthorize("hasRole('OWNER')")
        String owner() {
            return "ok";
        }

        @GetMapping("/boom")
        String boom() {
            throw new IllegalStateException("secret internal detail");
        }
    }

    private static final String LOGIN = "/api/v1/auth/login";
    private static final String ME = "/api/v1/auth/me";
    private static final String CURRENT_BRANCH = "/api/v1/auth/current-branch";
    private static final String LOGOUT = "/api/v1/auth/logout";
    private static final String CSRF = "csrf-token-value";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private SessionTokenService tokens;

    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private SessionUserService sessionUserService;

    private Instant now;
    private Instant exp;

    @BeforeEach
    void setUp() {
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        exp = now.plus(12, ChronoUnit.HOURS);
    }

    private static final BranchSummary RIVERSIDE = new BranchSummary(7L, "RS-01", "មាត់ទន្លេ", "Riverside");
    private static final BranchSummary TOUL_KORK = new BranchSummary(8L, "TK-01", "ទួលគោក", null);

    private static EmployeeSummary employee(String roleCode) {
        return new EmployeeSummary(12L, "EMP012", "សុខា", "Sokha", "sokha",
                new RoleSummary(2L, roleCode, "អ្នកគ្រប់គ្រង", null));
    }

    private SessionResponse sessionResponse(BranchSummary current) {
        return new SessionResponse(employee(RoleConstant.MANAGER), new BusinessSummary("ហាងកាហ្វេ", "Coffee Hub"),
                List.of(RIVERSIDE, TOUL_KORK), current);
    }

    private AuthenticatedUser user(String roleCode) {
        return new AuthenticatedUser(1L, employee(roleCode), null, exp);
    }

    private Cookie session(String roleCode) {
        when(sessionUserService.loadActiveUser(eq(1L), eq(12L), any(), any(), any()))
                .thenReturn(Optional.of(user(roleCode)));
        return new Cookie("CH_SESSION", tokens.issue(1L, 12L, roleCode, null, now, exp));
    }

    private static String json(String body) {
        return body;
    }

    private static List<String> setCookies(MvcResult result) {
        return result.getResponse().getHeaders("Set-Cookie");
    }

    private static String cookieHeader(MvcResult result, String name) {
        return setCookies(result).stream().filter(c -> c.startsWith(name + "=")).findFirst().orElse(null);
    }

    // --- login ----------------------------------------------------------------------------------

    @Test
    void loginReturnsTheSessionAndSetsBothCookiesWithoutNeedingACsrfHeader() throws Exception {
        when(authService.login(any())).thenReturn(new IssuedSession(sessionResponse(null), "signed.jwt.value", exp));

        MvcResult result = mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"username\":\"sokha\",\"password\":\"pw\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employee.id").value(12))
                .andExpect(jsonPath("$.employee.employeeCode").value("EMP012"))
                .andExpect(jsonPath("$.employee.fullName").value("សុខា"))
                .andExpect(jsonPath("$.employee.fullNameEn").value("Sokha"))
                .andExpect(jsonPath("$.employee.username").value("sokha"))
                .andExpect(jsonPath("$.employee.email").doesNotExist())
                .andExpect(jsonPath("$.employee.phone").doesNotExist())
                .andExpect(jsonPath("$.employee.role.id").value(2))
                .andExpect(jsonPath("$.employee.role.code").value("MANAGER"))
                .andExpect(jsonPath("$.employee.role.nameEn").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.business.id").doesNotExist())
                .andExpect(jsonPath("$.business.name").value("ហាងកាហ្វេ"))
                .andExpect(jsonPath("$.business.nameEn").value("Coffee Hub"))
                .andExpect(jsonPath("$.branches", hasSize(2)))
                .andExpect(jsonPath("$.currentBranch").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.passwordChangeRequired").doesNotExist())
                .andExpect(jsonPath("$.branches[0].nameEn").value("Riverside"))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(content().string(not(containsString("signed.jwt.value"))))
                .andReturn();

        String sessionCookie = cookieHeader(result, "CH_SESSION");
        assertThat(sessionCookie).startsWith("CH_SESSION=signed.jwt.value")
                .contains("HttpOnly", "Secure", "SameSite=Lax", "Path=/");
        assertThat(sessionCookie).contains("Max-Age=43200"); // exactly the configured session duration (BUG-1)

        assertThat(setCookies(result).stream().filter(c -> c.startsWith("XSRF-TOKEN=")).count()).isEqualTo(1);
        String xsrf = cookieHeader(result, "XSRF-TOKEN");
        assertThat(xsrf).contains("SameSite=Lax", "Path=/").doesNotContain("HttpOnly");
        assertThat(xsrf.substring("XSRF-TOKEN=".length(), xsrf.indexOf(';'))).isNotBlank();
    }

    @Test
    void loginIgnoresAStaleOrGarbageSessionCookie() throws Exception {
        when(authService.login(any())).thenReturn(new IssuedSession(sessionResponse(null), "tok", exp));

        mockMvc.perform(post(LOGIN).cookie(new Cookie("CH_SESSION", "garbage"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"sokha\",\"password\":\"pw\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void loginTrimsTheUsernameBeforeValidationAndHandsItOverTrimmed() throws Exception {
        when(authService.login(any())).thenReturn(new IssuedSession(sessionResponse(null), "tok", exp));

        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"  Sokha.Chan \",\"password\":\" pw \"}"))
                .andExpect(status().isOk());

        ArgumentCaptor<LoginRequest> captor = ArgumentCaptor.forClass(LoginRequest.class);
        verify(authService).login(captor.capture());
        assertThat(captor.getValue().username()).isEqualTo("Sokha.Chan");
        assertThat(captor.getValue().password()).isEqualTo(" pw "); // passwords are never trimmed
    }

    @Test
    void invalidLoginBodyGives400WithFieldErrors() throws Exception {
        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"a b\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Some fields are invalid."))
                .andExpect(jsonPath("$.instance").value(LOGIN))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[?(@.field=='username')].message").value("Username is 3–50 letters, digits, dot, dash or underscore."))
                .andExpect(jsonPath("$.errors[?(@.field=='password')].message").value("Enter your password."));

        verify(authService, never()).login(any());
    }

    @Test
    void missingFieldsGive400() throws Exception {
        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors", hasSize(2)));
    }

    @Test
    void malformedJsonGives400MalformedRequest() throws Exception {
        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void invalidCredentialsGive401() throws Exception {
        when(authService.login(any())).thenThrow(new InvalidCredentialsException());

        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"sokha\",\"password\":\"x\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.lockedUntil").doesNotExist());
    }

    @Test
    void lockedAccountGives401WithLockedUntil() throws Exception {
        when(authService.login(any()))
                .thenThrow(new AccountLockedException(Instant.parse("2026-12-13T09:15:00Z")));

        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"sokha\",\"password\":\"x\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"))
                .andExpect(jsonPath("$.lockedUntil").value("2026-12-13T09:15:00Z"));
    }

    @Test
    void disabledAccountGives401AccountDisabled() throws Exception {
        when(authService.login(any())).thenThrow(new AccountDisabledException());

        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"sokha\",\"password\":\"x\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    }

    @Test
    void failedLoginsDoNotSetACookie() throws Exception {
        when(authService.login(any())).thenThrow(new InvalidCredentialsException());

        MvcResult result = mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"sokha\",\"password\":\"x\"}")).andReturn();

        assertThat(cookieHeader(result, "CH_SESSION")).isNull();
    }

    // --- /me and the session cookie -------------------------------------------------------------

    @Test
    void meWithoutACookieIs401AndHandsOutAFirstCsrfToken() throws Exception {
        MvcResult result = mockMvc.perform(get(ME))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.instance").value(ME))
                .andReturn();

        assertThat(cookieHeader(result, "XSRF-TOKEN")).isNotNull().doesNotContain("HttpOnly");
    }

    @Test
    void meWithAValidSessionReturnsTheSessionAndSetsACsrfCookieWhenMissing() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);
        when(authService.currentSession(any())).thenReturn(sessionResponse(RIVERSIDE));

        MvcResult result = mockMvc.perform(get(ME).cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBranch.id").value(7))
                .andExpect(jsonPath("$.employee.username").value("sokha"))
                .andReturn();

        assertThat(cookieHeader(result, "XSRF-TOKEN")).isNotNull();
        assertThat(cookieHeader(result, "CH_SESSION")).isNull(); // /me never rewrites the session cookie
    }

    @Test
    void meDoesNotReissueTheCsrfCookieWhenTheRequestAlreadyHasOne() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);
        when(authService.currentSession(any())).thenReturn(sessionResponse(null));

        MvcResult result = mockMvc.perform(get(ME).cookie(cookie, new Cookie("XSRF-TOKEN", CSRF)))
                .andExpect(status().isOk()).andReturn();

        assertThat(cookieHeader(result, "XSRF-TOKEN")).isNull();
    }

    @Test
    void aTamperedTokenIs401() throws Exception {
        Cookie valid = session(RoleConstant.MANAGER);
        String token = valid.getValue();
        int at = token.length() - 10;
        char replacement = token.charAt(at) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, at) + replacement + token.substring(at + 1);

        mockMvc.perform(get(ME).cookie(new Cookie("CH_SESSION", tampered)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void aTokenSignedWithAnotherKeyIs401() throws Exception {
        session(RoleConstant.MANAGER);
        String otherSecret = Base64.getEncoder().encodeToString(
                "another-secret-another-secret-another-secret".getBytes());
        SessionTokenService other = new SessionTokenService(
                new NimbusJwtEncoder(new ImmutableSecret<>(JwtConfig.parseSecret(otherSecret))));

        mockMvc.perform(get(ME).cookie(new Cookie("CH_SESSION", other.issue(1L, 12L, "MANAGER", null, now, exp))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void anExpiredTokenIs401() throws Exception {
        session(RoleConstant.MANAGER);
        String expired = tokens.issue(1L, 12L, "MANAGER", null, now.minusSeconds(7200), now.minusSeconds(1));

        mockMvc.perform(get(ME).cookie(new Cookie("CH_SESSION", expired)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void aTokenIsNotAcceptedFromTheAuthorizationHeaderOrAQueryParameter() throws Exception {
        String token = session(RoleConstant.MANAGER).getValue();

        mockMvc.perform(get(ME).header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(ME).param("token", token).param("access_token", token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aValidTokenForADisabledOrChangedAccountIs401() throws Exception {
        when(sessionUserService.loadActiveUser(anyLong(), anyLong(), any(), any(), any()))
                .thenReturn(Optional.empty());
        String token = tokens.issue(1L, 12L, "MANAGER", null, now, exp);

        mockMvc.perform(get(ME).cookie(new Cookie("CH_SESSION", token)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void aTokenWithoutRequiredClaimsIs401() throws Exception {
        // sub is not a number
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(JwtConfig.parseSecret(
                "dW5pdC10ZXN0LW9ubHktc2VjcmV0LW5vdC1mb3ItcmVhbC11c2UtMDEyMzQ1Njc4OQ==")));
        String token = encoder.encode(org.springframework.security.oauth2.jwt.JwtEncoderParameters.from(
                org.springframework.security.oauth2.jwt.JwsHeader.with(
                        org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build(),
                org.springframework.security.oauth2.jwt.JwtClaimsSet.builder()
                        .subject("abc").issuedAt(now).expiresAt(exp).build())).getTokenValue();

        mockMvc.perform(get(ME).cookie(new Cookie("CH_SESSION", token)))
                .andExpect(status().isUnauthorized());
        verify(sessionUserService, never()).loadActiveUser(anyLong(), anyLong(), any(), any(), any());
    }

    // --- PUT /auth/current-branch -----------------------------------------------------------------

    @Test
    void switchingBranchWithoutACsrfHeaderIs403CsrfInvalid() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);

        mockMvc.perform(put(CURRENT_BRANCH).cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"branchId\":8}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        verify(authService, never()).switchBranch(any(), any());
    }

    @Test
    void switchingBranchWithAWrongCsrfHeaderIs403CsrfInvalid() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);

        mockMvc.perform(put(CURRENT_BRANCH).cookie(cookie, new Cookie("XSRF-TOKEN", CSRF))
                        .header("X-XSRF-TOKEN", "something-else")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"branchId\":8}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    @Test
    void switchingBranchWithAMatchingCsrfHeaderReissuesTheSessionCookie() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);
        when(authService.switchBranch(any(), eq(8L)))
                .thenReturn(new IssuedSession(sessionResponse(TOUL_KORK), "new.jwt", exp));

        MvcResult result = mockMvc.perform(put(CURRENT_BRANCH).cookie(cookie, new Cookie("XSRF-TOKEN", CSRF))
                        .header("X-XSRF-TOKEN", CSRF)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"branchId\":8}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBranch.id").value(8))
                .andReturn();

        String sessionCookie = cookieHeader(result, "CH_SESSION");
        assertThat(sessionCookie).startsWith("CH_SESSION=new.jwt")
                .contains("HttpOnly", "Secure", "SameSite=Lax", "Path=/");
        assertThat(sessionCookie).containsPattern("Max-Age=4(3199|3200)");
    }

    @Test
    void switchingBranchRequiresASession() throws Exception {
        mockMvc.perform(put(CURRENT_BRANCH).cookie(new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", CSRF)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"branchId\":8}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void switchingToAForbiddenBranchIs403BranchNotAllowed() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);
        when(authService.switchBranch(any(), eq(99L))).thenThrow(new BranchNotAllowedException());

        mockMvc.perform(put(CURRENT_BRANCH).cookie(cookie, new Cookie("XSRF-TOKEN", CSRF))
                        .header("X-XSRF-TOKEN", CSRF)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"branchId\":99}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("BRANCH_NOT_ALLOWED"));
    }

    @Test
    void switchingBranchValidatesTheBody() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);

        for (String body : new String[] {"{}", "{\"branchId\":0}", "{\"branchId\":-3}"}) {
            mockMvc.perform(put(CURRENT_BRANCH).cookie(cookie, new Cookie("XSRF-TOKEN", CSRF))
                            .header("X-XSRF-TOKEN", CSRF)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[0].field").value("branchId"));
        }
        verify(authService, never()).switchBranch(any(), any());
    }

    // --- logout ---------------------------------------------------------------------------------

    @Test
    void logoutWithoutACsrfHeaderIs403() throws Exception {
        mockMvc.perform(post(LOGOUT))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    @Test
    void logoutClearsBothCookiesAndIs204() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);

        MvcResult result = mockMvc.perform(post(LOGOUT).cookie(cookie, new Cookie("XSRF-TOKEN", CSRF))
                        .header("X-XSRF-TOKEN", CSRF))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""))
                .andReturn();

        assertThat(cookieHeader(result, "CH_SESSION")).contains("Max-Age=0", "HttpOnly", "Path=/");
        assertThat(cookieHeader(result, "XSRF-TOKEN")).contains("Max-Age=0");
    }

    @Test
    void logoutWorksWithAnExpiredOrMissingSession() throws Exception {
        String expired = tokens.issue(1L, 12L, "MANAGER", null, now.minusSeconds(7200), now.minusSeconds(1));

        for (Cookie stale : new Cookie[] {new Cookie("CH_SESSION", expired), new Cookie("CH_SESSION", "garbage")}) {
            MvcResult result = mockMvc.perform(post(LOGOUT).cookie(stale, new Cookie("XSRF-TOKEN", CSRF))
                            .header("X-XSRF-TOKEN", CSRF))
                    .andExpect(status().isNoContent())
                    .andReturn();
            assertThat(cookieHeader(result, "CH_SESSION")).contains("Max-Age=0");
        }
        mockMvc.perform(post(LOGOUT).cookie(new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", CSRF))
                .andExpect(status().isNoContent());
    }

    // --- cross-cutting error format and roles ---------------------------------------------------

    @Test
    void unknownPathsAre404ForSignedInUsersAnd401ForAnonymous() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);

        mockMvc.perform(get("/api/v1/does-not-exist").cookie(cookie))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value("/api/v1/does-not-exist"));
        mockMvc.perform(get("/api/v1/does-not-exist")).andExpect(status().isUnauthorized());
    }

    @Test
    void aWrongRoleIs403AccessDeniedAndTheRightRoleIs200() throws Exception {
        mockMvc.perform(get("/api/v1/probe/owner").cookie(session(RoleConstant.CASHIER)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mockMvc.perform(get("/api/v1/probe/owner").cookie(session(RoleConstant.OWNER)))
                .andExpect(status().isOk());
    }

    @Test
    void unexpectedErrorsAre500WithAGenericBodyAndNoStackTrace() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);

        mockMvc.perform(get("/api/v1/probe/boom").cookie(cookie))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(not(containsString("secret internal detail"))))
                .andExpect(content().string(not(containsString("IllegalStateException"))))
                .andExpect(content().string(not(containsString("at com.coffeehub"))));
    }

    @Test
    void methodNotAllowedKeepsItsStatusAndGetsACode() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);

        mockMvc.perform(delete(ME).cookie(cookie, new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", CSRF))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void securityHeadersPreventCachingOfSessionResponses() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);
        when(authService.currentSession(any())).thenReturn(sessionResponse(null));

        mockMvc.perform(get(ME).cookie(cookie))
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    // --- BUG-2: no scalar coercion for numeric ids --------------------------------------------------

    @Test
    void aStringOrDecimalBranchIdIsRejectedInsteadOfBeingCoerced() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);

        for (String body : new String[] {"{\"branchId\":\"12\"}", "{\"branchId\":12.9}", "{\"branchId\":12.0}",
                "{\"branchId\":true}", "{\"branchId\":[12]}"}) {
            mockMvc.perform(put(CURRENT_BRANCH).cookie(cookie, new Cookie("XSRF-TOKEN", CSRF))
                            .header("X-XSRF-TOKEN", CSRF)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
        }
        verify(authService, never()).switchBranch(any(), any());
    }

    @Test
    void aWholeNumberBranchIdIsStillAccepted() throws Exception {
        Cookie cookie = session(RoleConstant.MANAGER);
        when(authService.switchBranch(any(), eq(8L)))
                .thenReturn(new IssuedSession(sessionResponse(TOUL_KORK), "new.jwt", exp));

        mockMvc.perform(put(CURRENT_BRANCH).cookie(cookie, new Cookie("XSRF-TOKEN", CSRF))
                        .header("X-XSRF-TOKEN", CSRF)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"branchId\":8}"))
                .andExpect(status().isOk());
    }
}
