package com.coffeehub.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coffeehub.config.SecurityConfig;
import com.coffeehub.dto.EmployeeLoginResponse;
import com.coffeehub.dto.EmployeeResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.enumeration.EmployeeStatus;
import com.coffeehub.exception.EmailTakenException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.SelfChangeNotAllowedException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.security.SessionTokenService;
import com.coffeehub.service.EmployeeService;
import com.coffeehub.service.SessionUserService;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.vo.employee.EmployeeRequest;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(controllers = EmployeeController.class)
@Import(SecurityConfig.class)
class EmployeeControllerTest {

    private static final String BASE = "/api/v1/employees";
    private static final String CSRF = "csrf-token-value";
    private static final Instant CREATED = Instant.parse("2026-12-13T08:30:00Z");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private SessionTokenService tokens;

    @MockitoBean
    private EmployeeService employeeService;
    @MockitoBean
    private SessionUserService sessionUserService;

    private Instant now;
    private Instant exp;

    @BeforeEach
    void setUp() {
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        exp = now.plus(12, ChronoUnit.HOURS);
    }

    private Cookie session(EmployeeRole role, boolean pendingPasswordChange) {
        when(sessionUserService.loadActiveUser(eq(1L), eq(10L), any(), any(), any()))
                .thenReturn(Optional.of(new AuthenticatedUser(1L, 10L, 3L, "Demo Coffee Co.", "Owner Person",
                        "owner@example.test", null, role, null, exp, pendingPasswordChange)));
        return new Cookie("CH_SESSION", tokens.issue(1L, 10L, null, now, exp));
    }

    private Cookie owner() {
        return session(EmployeeRole.OWNER, false);
    }

    private static MockHttpServletRequestBuilder csrf(MockHttpServletRequestBuilder request, Cookie session) {
        return request.cookie(session, new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", CSRF);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static EmployeeResponse employee(long id) {
        return new EmployeeResponse(id, "Dara Kim", "dara@example.com", null, EmployeeRole.CASHIER, true,
                List.of(new BranchSummary(7L, "BR007", "Riverside")),
                new EmployeeLoginResponse(true, false, null, true, null), CREATED, CREATED);
    }

    private static final String CREATE_BODY = """
            {"fullName":"Dara Kim","email":"dara@example.com","phone":"+855 12 345 678","role":"CASHIER",
             "branchIds":[7],"temporaryPassword":"Temp-pass-123"}""";
    private static final String UPDATE_BODY = """
            {"fullName":"Dara Kim","email":"dara@example.com","phone":null,"role":"MANAGER","branchIds":[7,8]}""";

    private static List<MockHttpServletRequestBuilder> allEndpoints() {
        return List.of(get(BASE), get(BASE + "/5"), post(BASE), put(BASE + "/5"), patch(BASE + "/5/status"),
                patch(BASE + "/5/login-status"), post(BASE + "/5/password-reset"), post(BASE + "/5/unlock"));
    }

    // --- access: order of checks (contract 3.10.1) ----------------------------------------------

    @Test
    void anonymousCallsAre401OnEveryEndpoint() throws Exception {
        for (MockHttpServletRequestBuilder request : allEndpoints()) {
            mockMvc.perform(json(request.cookie(new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", CSRF), "{}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        }
        verifyNoInteractions(employeeService);
    }

    @Test
    void managersAndCashiersAreRefusedWith403AccessDeniedOnEveryEndpoint() throws Exception {
        for (EmployeeRole role : new EmployeeRole[] {EmployeeRole.MANAGER, EmployeeRole.CASHIER}) {
            Cookie cookie = session(role, false);
            for (MockHttpServletRequestBuilder request : allEndpoints()) {
                // an invalid body must not turn the 403 into a 400: the role check comes first
                mockMvc.perform(json(csrf(request, cookie), "{}"))
                        .andExpect(status().isForbidden())
                        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
            }
        }
        verifyNoInteractions(employeeService);
    }

    @Test
    void whileAPasswordChangeIsPendingEveryEmployeeEndpointIs403PasswordChangeRequired() throws Exception {
        Cookie cookie = session(EmployeeRole.OWNER, true);

        mockMvc.perform(get(BASE).cookie(cookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        mockMvc.perform(json(csrf(post(BASE), cookie), CREATE_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        verifyNoInteractions(employeeService);
    }

    @Test
    void theGateComesBeforeTheRoleCheck() throws Exception {
        mockMvc.perform(get(BASE).cookie(session(EmployeeRole.CASHIER, true)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
    }

    @Test
    void everyWriteWithoutACsrfHeaderIs403CsrfInvalidBeforeAnythingElse() throws Exception {
        Cookie cookie = owner();
        Cookie cashier = session(EmployeeRole.CASHIER, true);
        for (MockHttpServletRequestBuilder request : List.of(
                post(BASE), put(BASE + "/5"), patch(BASE + "/5/status"), patch(BASE + "/5/login-status"),
                post(BASE + "/5/password-reset"), post(BASE + "/5/unlock"))) {
            mockMvc.perform(json(request.cookie(cookie), "{}"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
            mockMvc.perform(json(request.cookie(cashier), "{}")) // even a pending cashier: CSRF is first
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        }
        verifyNoInteractions(employeeService);
    }

    // --- GET /employees -------------------------------------------------------------------------

    @Test
    void listReturnsThePageShapeAndAppliesTheDefaults() throws Exception {
        when(employeeService.findAll(any(), any())).thenReturn(new PageResponse<>(List.of(employee(21)), 0, 20, 7, 1));

        mockMvc.perform(get(BASE).cookie(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(21))
                .andExpect(jsonPath("$.content[0].fullName").value("Dara Kim"))
                .andExpect(jsonPath("$.content[0].phone").value(nullValue()))
                .andExpect(jsonPath("$.content[0].role").value("CASHIER"))
                .andExpect(jsonPath("$.content[0].active").value(true))
                .andExpect(jsonPath("$.content[0].branches[0].id").value(7))
                .andExpect(jsonPath("$.content[0].branches[0].name").value("Riverside"))
                .andExpect(jsonPath("$.content[0].login.enabled").value(true))
                .andExpect(jsonPath("$.content[0].login.locked").value(false))
                .andExpect(jsonPath("$.content[0].login.lockedUntil").value(nullValue()))
                .andExpect(jsonPath("$.content[0].login.passwordChangeRequired").value(true))
                .andExpect(jsonPath("$.content[0].login.lastLoginAt").value(nullValue()))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-12-13T08:30:00Z"))
                .andExpect(jsonPath("$.content[0].updatedAt").value("2026-12-13T08:30:00Z"))
                .andExpect(content().string(not(containsString("assword\""))))
                .andExpect(content().string(not(containsString("hash"))));

        ArgumentCaptor<EmployeeRequestFilter> captor = ArgumentCaptor.forClass(EmployeeRequestFilter.class);
        verify(employeeService).findAll(any(), captor.capture());
        EmployeeRequestFilter filter = captor.getValue();
        assertThat(filter.page()).isZero();
        assertThat(filter.size()).isEqualTo(20);
        assertThat(filter.sort()).isEqualTo("fullName,asc");
        assertThat(filter.search()).isNull();
        assertThat(filter.role()).isNull();
        assertThat(filter.branchId()).isNull();
        assertThat(filter.status()).isNull();
    }

    @Test
    void listBindsAllParametersAndTrimsTheSearch() throws Exception {
        when(employeeService.findAll(any(), any())).thenReturn(new PageResponse<>(List.of(), 2, 50, 0, 0));

        mockMvc.perform(get(BASE).cookie(owner()).param("page", "2").param("size", "50").param("sort", "role,desc")
                        .param("search", "  ann_ ").param("role", "MANAGER").param("branchId", "7")
                        .param("status", "INACTIVE"))
                .andExpect(status().isOk());

        ArgumentCaptor<EmployeeRequestFilter> captor = ArgumentCaptor.forClass(EmployeeRequestFilter.class);
        verify(employeeService).findAll(any(), captor.capture());
        EmployeeRequestFilter filter = captor.getValue();
        assertThat(filter.page()).isEqualTo(2);
        assertThat(filter.size()).isEqualTo(50);
        assertThat(filter.search()).isEqualTo("ann_");
        assertThat(filter.role()).isEqualTo(EmployeeRole.MANAGER);
        assertThat(filter.branchId()).isEqualTo(7L);
        assertThat(filter.status()).isEqualTo(EmployeeStatus.INACTIVE);
        assertThat(filter.descending()).isTrue();
        assertThat(filter.sortField().key()).isEqualTo("role");
    }

    @Test
    void listAcceptsEverySortFieldAndTheBoundaries() throws Exception {
        when(employeeService.findAll(any(), any())).thenReturn(new PageResponse<>(List.of(), 0, 1, 0, 0));

        for (String sort : new String[] {"fullName,asc", "fullName,desc", "email,asc", "email,desc", "role,asc",
                "role,desc", "createdAt,asc", "createdAt,desc"}) {
            mockMvc.perform(get(BASE).cookie(owner()).param("sort", sort)).andExpect(status().isOk());
        }
        mockMvc.perform(get(BASE).cookie(owner()).param("size", "1").param("page", "0")).andExpect(status().isOk());
        mockMvc.perform(get(BASE).cookie(owner()).param("size", "100")).andExpect(status().isOk());
        mockMvc.perform(get(BASE).cookie(owner()).param("search", "a".repeat(100))).andExpect(status().isOk());
    }

    @Test
    void listRejectsInvalidParametersWith400ValidationFailed() throws Exception {
        String[][] bad = {
                {"page", "-1"}, {"page", "abc"}, {"size", "0"}, {"size", "101"}, {"size", "x"},
                {"sort", "name,asc"}, {"sort", "fullName,up"}, {"sort", "id,asc"}, {"sort", "password,asc"},
                {"search", "a".repeat(101)}, {"role", "ADMIN"}, {"status", "ENABLED"}, {"branchId", "abc"},
                {"branchId", "0"}, {"branchId", "-4"}};
        for (String[] param : bad) {
            mockMvc.perform(get(BASE).cookie(owner()).param(param[0], param[1]))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[0].field").value(param[0]))
                    .andExpect(content().string(not(containsString("Failed to convert"))));
        }
        verifyNoInteractions(employeeService);
    }

    // --- GET /employees/{id} --------------------------------------------------------------------

    @Test
    void getOneReturnsTheEmployee() throws Exception {
        when(employeeService.findById(any(), eq(21L))).thenReturn(employee(21));

        mockMvc.perform(get(BASE + "/21").cookie(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(21))
                .andExpect(jsonPath("$.login.passwordChangeRequired").value(true));
    }

    @Test
    void getOneOfAnotherBusinessOrMissingIs404() throws Exception {
        when(employeeService.findById(any(), eq(99L))).thenThrow(new ResourceNotFoundException());

        mockMvc.perform(get(BASE + "/99").cookie(owner()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.instance").value(BASE + "/99"));
    }

    @Test
    void theServiceReceivesTheBusinessOfTheSessionNotOfTheRequest() throws Exception {
        when(employeeService.findById(any(), eq(21L))).thenReturn(employee(21));

        mockMvc.perform(get(BASE + "/21").cookie(owner()).param("businessId", "999").header("X-Business-Id", "999"))
                .andExpect(status().isOk());

        ArgumentCaptor<AuthenticatedUser> captor = ArgumentCaptor.forClass(AuthenticatedUser.class);
        verify(employeeService).findById(captor.capture(), eq(21L));
        assertThat(captor.getValue().businessId()).isEqualTo(3L);
    }

    // --- POST /employees ------------------------------------------------------------------------

    @Test
    void createReturns201WithLocationAndTheEmployee() throws Exception {
        Cookie cookie = owner();
        when(employeeService.create(any(), any())).thenReturn(employee(21));

        mockMvc.perform(json(csrf(post(BASE), cookie), CREATE_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/employees/21"))
                .andExpect(jsonPath("$.id").value(21))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.login.enabled").value(true))
                .andExpect(jsonPath("$.login.passwordChangeRequired").value(true))
                .andExpect(content().string(not(containsString("Temp-pass-123"))));
    }

    @Test
    void createTrimsTextAndTurnsABlankPhoneIntoNullButNeverTrimsThePassword() throws Exception {
        Cookie cookie = owner();
        when(employeeService.create(any(), any())).thenReturn(employee(21));

        mockMvc.perform(json(csrf(post(BASE), cookie), """
                {"fullName":"  Dara Kim ","email":" dara@example.com  ","phone":"   ","role":"MANAGER",
                 "branchIds":[7,7],"temporaryPassword":" Temp pass 1 "}"""))
                .andExpect(status().isCreated());

        ArgumentCaptor<EmployeeRequest.Create> captor = ArgumentCaptor.forClass(EmployeeRequest.Create.class);
        verify(employeeService).create(any(), captor.capture());
        EmployeeRequest.Create request = captor.getValue();
        assertThat(request.fullName()).isEqualTo("Dara Kim");
        assertThat(request.email()).isEqualTo("dara@example.com");
        assertThat(request.phone()).isNull();
        assertThat(request.temporaryPassword()).isEqualTo(" Temp pass 1 ");
        assertThat(request.toString()).doesNotContain("Temp");
    }

    private static String createBody(String field, String replacement) {
        String base = "{\"fullName\":\"N\",\"email\":\"a@b.co\",\"phone\":null,\"role\":\"CASHIER\","
                + "\"branchIds\":[1],\"temporaryPassword\":\"12345678\"}";
        return base.replaceAll("\"" + field + "\":(\\[[^\\]]*\\]|\"[^\"]*\"|null)", replacement);
    }

    @Test
    void createValidatesEveryField() throws Exception {
        Cookie cookie = owner();
        String[][] bad = {
                {"fullName", createBody("fullName", "\"fullName\":\"  \"")},
                {"fullName", createBody("fullName", "\"fullName\":\"" + "n".repeat(151) + "\"")},
                {"email", createBody("email", "\"email\":\"not-an-email\"")},
                {"email", createBody("email", "\"email\":\"\"")},
                {"phone", createBody("phone", "\"phone\":\"" + "1".repeat(33) + "\"")},
                {"role", createBody("role", "\"role\":null")},
                {"branchIds", createBody("branchIds", "\"branchIds\":[]")},
                {"branchIds", createBody("branchIds", "\"branchIds\":null")},
                {"temporaryPassword", createBody("temporaryPassword", "\"temporaryPassword\":\"1234567\"")},
                {"temporaryPassword", createBody("temporaryPassword", "\"temporaryPassword\":\"        \"")},
                {"temporaryPassword", createBody("temporaryPassword", "\"temporaryPassword\":\"" + "p".repeat(129) + "\"")},
        };
        for (String[] body : bad) {
            mockMvc.perform(json(csrf(post(BASE), cookie), body[1]))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[?(@.field=='" + body[0] + "')]").exists());
        }
        verify(employeeService, never()).create(any(), any());
    }

    @Test
    void createRejectsNonPositiveNullAndNonNumericBranchIds() throws Exception {
        Cookie cookie = owner();
        mockMvc.perform(json(csrf(post(BASE), cookie), createBody("branchIds", "\"branchIds\":[0]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mockMvc.perform(json(csrf(post(BASE), cookie), createBody("branchIds", "\"branchIds\":[-1]")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(json(csrf(post(BASE), cookie), createBody("branchIds", "\"branchIds\":[null]")))
                .andExpect(status().isBadRequest());
        // BUG-2: ids are not coerced from strings or decimals
        mockMvc.perform(json(csrf(post(BASE), cookie), createBody("branchIds", "\"branchIds\":[\"7\"]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
        mockMvc.perform(json(csrf(post(BASE), cookie), createBody("branchIds", "\"branchIds\":[7.5]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
        verify(employeeService, never()).create(any(), any());
    }

    @Test
    void createWithAnUnknownRoleOrBrokenJsonIs400Malformed() throws Exception {
        Cookie cookie = owner();
        mockMvc.perform(json(csrf(post(BASE), cookie), CREATE_BODY.replace("CASHIER", "ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
        mockMvc.perform(json(csrf(post(BASE), cookie), "{nope"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void createWithATakenEmailIs409WithAFieldErrorOnEmail() throws Exception {
        when(employeeService.create(any(), any())).thenThrow(new EmailTakenException());

        mockMvc.perform(json(csrf(post(BASE), owner()), CREATE_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"))
                .andExpect(jsonPath("$.errors[0].field").value("email"))
                .andExpect(jsonPath("$.errors[0].message").exists());
    }

    @Test
    void createWithABranchTheOwnerCannotUseIs400WithAFieldErrorOnBranchIds() throws Exception {
        when(employeeService.create(any(), any()))
                .thenThrow(new ValidationFailedException("branchIds", "Choose only active branches of your business."));

        mockMvc.perform(json(csrf(post(BASE), owner()), CREATE_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("branchIds"));
    }

    // --- PUT /employees/{id} --------------------------------------------------------------------

    @Test
    void updateReturns200() throws Exception {
        when(employeeService.update(any(), eq(21L), any())).thenReturn(employee(21));

        mockMvc.perform(json(csrf(put(BASE + "/21"), owner()), UPDATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(21));

        ArgumentCaptor<EmployeeRequest.Update> captor = ArgumentCaptor.forClass(EmployeeRequest.Update.class);
        verify(employeeService).update(any(), eq(21L), captor.capture());
        assertThat(captor.getValue().branchIds()).containsExactly(7L, 8L);
        assertThat(captor.getValue().phone()).isNull();
    }

    @Test
    void updateAcceptsAnEmptyBranchListSoThatOwnerRecordsCanBeEdited() throws Exception {
        when(employeeService.update(any(), eq(5L), any())).thenReturn(employee(5));

        mockMvc.perform(json(csrf(put(BASE + "/5"), owner()),
                        "{\"fullName\":\"O\",\"email\":\"o@b.co\",\"role\":\"OWNER\",\"branchIds\":[]}"))
                .andExpect(status().isOk());
    }

    @Test
    void updateValidatesTheBody() throws Exception {
        Cookie cookie = owner();
        mockMvc.perform(json(csrf(put(BASE + "/21"), cookie), "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[?(@.field=='fullName')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field=='email')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field=='role')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field=='branchIds')]").exists());
        mockMvc.perform(json(csrf(put(BASE + "/21"), cookie),
                        "{\"fullName\":\"N\",\"email\":\"bad\",\"role\":\"CASHIER\",\"branchIds\":[1]}"))
                .andExpect(status().isBadRequest());
        verify(employeeService, never()).update(any(), any(), any());
    }

    @Test
    void updateMapsTheBusinessRuleErrors() throws Exception {
        Cookie cookie = owner();
        when(employeeService.update(any(), eq(1L), any())).thenThrow(new EmailTakenException());
        when(employeeService.update(any(), eq(2L), any())).thenThrow(new SelfChangeNotAllowedException());
        when(employeeService.update(any(), eq(3L), any())).thenThrow(new ResourceNotFoundException());

        mockMvc.perform(json(csrf(put(BASE + "/1"), cookie), UPDATE_BODY))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
        mockMvc.perform(json(csrf(put(BASE + "/2"), cookie), UPDATE_BODY))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SELF_CHANGE_NOT_ALLOWED"));
        mockMvc.perform(json(csrf(put(BASE + "/3"), cookie), UPDATE_BODY))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    // --- PATCH status / login-status ------------------------------------------------------------

    @Test
    void statusAndLoginStatusReturn200() throws Exception {
        Cookie cookie = owner();
        when(employeeService.changeStatus(any(), eq(21L), any())).thenReturn(employee(21));
        when(employeeService.changeLoginStatus(any(), eq(21L), any())).thenReturn(employee(21));

        mockMvc.perform(json(csrf(patch(BASE + "/21/status"), cookie), "{\"active\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(21));
        mockMvc.perform(json(csrf(patch(BASE + "/21/login-status"), cookie), "{\"enabled\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(21));

        ArgumentCaptor<EmployeeRequest.ChangeStatus> status =
                ArgumentCaptor.forClass(EmployeeRequest.ChangeStatus.class);
        verify(employeeService).changeStatus(any(), eq(21L), status.capture());
        assertThat(status.getValue().active()).isFalse();
    }

    @Test
    void statusAndLoginStatusNeedTheirBooleanAndRejectLookalikes() throws Exception {
        Cookie cookie = owner();
        for (String[] bad : new String[][] {
                {"/status", "{}"}, {"/status", "{\"active\":null}"}, {"/status", "{\"active\":\"false\"}"},
                {"/status", "{\"active\":0}"}, {"/login-status", "{}"}, {"/login-status", "{\"enabled\":null}"},
                {"/login-status", "{\"enabled\":\"false\"}"}, {"/login-status", "{\"enabled\":0}"}}) {
            mockMvc.perform(json(csrf(patch(BASE + "/21" + bad[0]), cookie), bad[1]))
                    .andExpect(status().isBadRequest());
        }
        verify(employeeService, never()).changeStatus(any(), any(), any());
        verify(employeeService, never()).changeLoginStatus(any(), any(), any());
    }

    @Test
    void ownerAndSelfRecordsAreRefusedWith409() throws Exception {
        Cookie cookie = owner();
        when(employeeService.changeStatus(any(), eq(10L), any())).thenThrow(new SelfChangeNotAllowedException());
        when(employeeService.changeLoginStatus(any(), eq(10L), any())).thenThrow(new SelfChangeNotAllowedException());
        when(employeeService.resetPassword(any(), eq(10L), any())).thenThrow(new SelfChangeNotAllowedException());

        mockMvc.perform(json(csrf(patch(BASE + "/10/status"), cookie), "{\"active\":false}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SELF_CHANGE_NOT_ALLOWED"));
        mockMvc.perform(json(csrf(patch(BASE + "/10/login-status"), cookie), "{\"enabled\":false}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SELF_CHANGE_NOT_ALLOWED"));
        mockMvc.perform(json(csrf(post(BASE + "/10/password-reset"), cookie),
                        "{\"temporaryPassword\":\"New-temp-456\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SELF_CHANGE_NOT_ALLOWED"));
    }

    // --- password reset and unlock --------------------------------------------------------------

    @Test
    void passwordResetReturns200AndNeverEchoesThePassword() throws Exception {
        when(employeeService.resetPassword(any(), eq(21L), any())).thenReturn(employee(21));

        mockMvc.perform(json(csrf(post(BASE + "/21/password-reset"), owner()),
                        "{\"temporaryPassword\":\"New-temp-456\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("New-temp-456"))));

        ArgumentCaptor<EmployeeRequest.PasswordReset> captor =
                ArgumentCaptor.forClass(EmployeeRequest.PasswordReset.class);
        verify(employeeService).resetPassword(any(), eq(21L), captor.capture());
        assertThat(captor.getValue().temporaryPassword()).isEqualTo("New-temp-456");
    }

    @Test
    void passwordResetValidatesTheTemporaryPassword() throws Exception {
        Cookie cookie = owner();
        for (String body : new String[] {"{}", "{\"temporaryPassword\":\"short\"}",
                "{\"temporaryPassword\":\"          \"}", "{\"temporaryPassword\":\"" + "x".repeat(129) + "\"}"}) {
            mockMvc.perform(json(csrf(post(BASE + "/21/password-reset"), cookie), body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("temporaryPassword"));
        }
        verify(employeeService, never()).resetPassword(any(), any(), any());
    }

    @Test
    void unlockNeedsNoBodyAndReturns200() throws Exception {
        when(employeeService.unlock(any(), eq(21L))).thenReturn(employee(21));

        mockMvc.perform(csrf(post(BASE + "/21/unlock"), owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login.locked").value(false));
    }

    @Test
    void unlockOfAnotherBusinessIs404() throws Exception {
        when(employeeService.unlock(any(), eq(99L))).thenThrow(new ResourceNotFoundException());

        mockMvc.perform(csrf(post(BASE + "/99/unlock"), owner()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void aNonNumericIdIs400AndUnknownSubpathsAre404() throws Exception {
        Cookie cookie = owner();
        mockMvc.perform(get(BASE + "/abc").cookie(cookie)).andExpect(status().isBadRequest());
        mockMvc.perform(get(BASE + "/21/nothing").cookie(cookie)).andExpect(status().isNotFound());
    }

    // --- set passwords: at most 72 bytes in UTF-8 (contract 3.9a) -------------------------------------

    @Test
    void aTemporaryPasswordOf72BytesIsAcceptedAnd73IsAFieldError() throws Exception {
        Cookie cookie = owner();
        when(employeeService.create(any(), any())).thenReturn(employee(21));
        when(employeeService.resetPassword(any(), eq(21L), any())).thenReturn(employee(21));
        String ok = "p".repeat(72);
        String tooLong = "p".repeat(73);

        mockMvc.perform(json(csrf(post(BASE), cookie), createBody("temporaryPassword", "\"temporaryPassword\":\"" + ok + "\"")))
                .andExpect(status().isCreated());
        mockMvc.perform(json(csrf(post(BASE), cookie), createBody("temporaryPassword", "\"temporaryPassword\":\"" + tooLong + "\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("temporaryPassword"))
                .andExpect(jsonPath("$.errors[0].message").value("Use at most 72 characters."));
        mockMvc.perform(json(csrf(post(BASE + "/21/password-reset"), cookie), "{\"temporaryPassword\":\"" + ok + "\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(json(csrf(post(BASE + "/21/password-reset"), cookie), "{\"temporaryPassword\":\"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("Use at most 72 characters."));
    }

    @Test
    void khmerLettersCountAsThreeBytesEach() throws Exception {
        Cookie cookie = owner();
        when(employeeService.resetPassword(any(), eq(21L), any())).thenReturn(employee(21));
        String ok = "\u1780".repeat(24);       // 72 bytes
        String tooLong = "\u1780".repeat(25);  // 75 bytes, only 25 characters

        mockMvc.perform(json(csrf(post(BASE + "/21/password-reset"), cookie), "{\"temporaryPassword\":\"" + ok + "\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(json(csrf(post(BASE + "/21/password-reset"), cookie), "{\"temporaryPassword\":\"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("temporaryPassword"))
                .andExpect(jsonPath("$.errors[0].message").value("Use at most 72 characters."));
    }
}
