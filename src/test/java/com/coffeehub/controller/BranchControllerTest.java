package com.coffeehub.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import com.coffeehub.dto.BranchResponse;
import com.coffeehub.dto.EmployeeRef;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.enumeration.BranchCurrency;
import com.coffeehub.enumeration.BranchStatus;
import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.exception.BranchCodeTakenException;
import com.coffeehub.exception.BranchNameTakenException;
import com.coffeehub.exception.LastActiveBranchException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.security.SessionTokenService;
import com.coffeehub.service.BranchService;
import com.coffeehub.service.SessionUserService;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.vo.branch.BranchRequest;
import com.coffeehub.vo.branch.BranchStatusRequest;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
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

@WebMvcTest(controllers = BranchController.class)
@Import(SecurityConfig.class)
class BranchControllerTest {

    private static final String BASE = "/api/v1/branches";
    private static final String CSRF = "csrf-token-value";
    private static final Instant CREATED = Instant.parse("2026-12-14T03:15:00Z");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private SessionTokenService tokens;

    @MockitoBean
    private BranchService branchService;
    @MockitoBean
    private SessionUserService sessionUserService;

    private Instant now;
    private Instant exp;

    @BeforeEach
    void setUp() {
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        exp = now.plus(12, ChronoUnit.HOURS);
    }

    private Cookie session(EmployeeRole role) {
        when(sessionUserService.loadActiveUser(eq(1L), eq(10L), any(), any(), any()))
                .thenReturn(Optional.of(new AuthenticatedUser(1L, 10L, 3L, "Demo Coffee Co.", "Owner Person",
                        "owner@example.test", null, role, null, exp, false)));
        return new Cookie("CH_SESSION", tokens.issue(1L, 10L, null, now, exp));
    }

    private Cookie owner() {
        return session(EmployeeRole.OWNER);
    }

    private static MockHttpServletRequestBuilder csrf(MockHttpServletRequestBuilder request, Cookie session) {
        return request.cookie(session, new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", CSRF);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static BranchResponse branch(long id) {
        EmployeeRef owner = new EmployeeRef(10L, "Owner Person");
        return new BranchResponse(id, "TK-01", "Toul Kork", "+855 12 345 678", "St. 289", "Phnom Penh",
                "Asia/Phnom_Penh", BranchCurrency.USD, new BigDecimal("10.00"), new BigDecimal("11.581234"),
                new BigDecimal("104.892345"), "Thank you!", true, CREATED, CREATED, owner, owner);
    }

    private static final String VALID_BODY = """
            {"code":"TK-01","name":"Toul Kork","phone":"+855 12 345 678","address":"St. 289","city":"Phnom Penh",
             "timezone":"Asia/Phnom_Penh","currency":"USD","taxRate":10,"latitude":11.581234,
             "longitude":104.892345,"receiptFooter":"Thank you!"}""";

    private static List<MockHttpServletRequestBuilder> allEndpoints() {
        return List.of(get(BASE), get(BASE + "/5"), post(BASE), put(BASE + "/5"), patch(BASE + "/5/status"));
    }

    /** Posts one field with a bad value and expects 400 VALIDATION_FAILED naming that field. */
    private void assertInvalid(String field, String badJsonValue) throws Exception {
        String body = "{\"code\":\"TK-01\",\"name\":\"Toul Kork\",\"" + field + "\":" + badJsonValue + "}";
        mockMvc.perform(json(csrf(post(BASE), owner()), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(hasItem(field)));
        verifyNoInteractions(branchService);
    }

    // --- access ---------------------------------------------------------------------------------

    @Test
    void anonymousCallsAre401OnEveryEndpoint() throws Exception {
        for (MockHttpServletRequestBuilder request : allEndpoints()) {
            mockMvc.perform(json(request.cookie(new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", CSRF), "{}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        }
        verifyNoInteractions(branchService);
    }

    @Test
    void managersAndCashiersAreRefusedWith403AccessDeniedOnEveryEndpoint() throws Exception {
        for (EmployeeRole role : new EmployeeRole[] {EmployeeRole.MANAGER, EmployeeRole.CASHIER}) {
            Cookie cookie = session(role);
            for (MockHttpServletRequestBuilder request : allEndpoints()) {
                // an invalid body must not turn the 403 into a 400: the role check comes first
                mockMvc.perform(json(csrf(request, cookie), "{}"))
                        .andExpect(status().isForbidden())
                        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
            }
        }
        verifyNoInteractions(branchService);
    }

    @Test
    void aWriteWithoutTheCsrfHeaderIs403CsrfInvalid() throws Exception {
        mockMvc.perform(json(post(BASE).cookie(owner()), VALID_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        verifyNoInteractions(branchService);
    }

    // --- list -----------------------------------------------------------------------------------

    @Test
    void list_returnsAPageResponseAndAppliesTheDefaults() throws Exception {
        when(branchService.findAll(any(), any())).thenReturn(new PageResponse<>(List.of(branch(7L)), 0, 20, 1, 1));

        mockMvc.perform(get(BASE).cookie(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].code").value("TK-01"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        ArgumentCaptor<BranchRequestFilter> filter = ArgumentCaptor.forClass(BranchRequestFilter.class);
        ArgumentCaptor<AuthenticatedUser> actor = ArgumentCaptor.forClass(AuthenticatedUser.class);
        verify(branchService).findAll(actor.capture(), filter.capture());
        assertThat(actor.getValue().businessId()).isEqualTo(3L); // the business comes from the session
        assertThat(filter.getValue().page()).isZero();
        assertThat(filter.getValue().size()).isEqualTo(20);
        assertThat(filter.getValue().sort()).isEqualTo("name,asc");
        assertThat(filter.getValue().search()).isNull();
        assertThat(filter.getValue().status()).isNull();
    }

    @Test
    void list_bindsSearchStatusPagingAndSort() throws Exception {
        when(branchService.findAll(any(), any())).thenReturn(new PageResponse<>(List.of(), 2, 50, 0, 0));

        mockMvc.perform(get(BASE).cookie(owner()).param("search", "  toul  ").param("status", "INACTIVE")
                        .param("page", "2").param("size", "50").param("sort", "createdAt,desc"))
                .andExpect(status().isOk());

        ArgumentCaptor<BranchRequestFilter> filter = ArgumentCaptor.forClass(BranchRequestFilter.class);
        verify(branchService).findAll(any(), filter.capture());
        assertThat(filter.getValue().search()).isEqualTo("toul");
        assertThat(filter.getValue().status()).isEqualTo(BranchStatus.INACTIVE);
        assertThat(filter.getValue().page()).isEqualTo(2);
        assertThat(filter.getValue().size()).isEqualTo(50);
        assertThat(filter.getValue().sortField().key()).isEqualTo("createdAt");
        assertThat(filter.getValue().descending()).isTrue();
    }

    @Test
    void list_badParametersAre400ValidationFailed() throws Exception {
        String[][] bad = {{"page", "-1"}, {"size", "0"}, {"size", "101"}, {"sort", "phone,asc"},
                {"sort", "name,up"}, {"status", "DELETED"}, {"search", "x".repeat(101)}};
        for (String[] parameter : bad) {
            mockMvc.perform(get(BASE).cookie(owner()).param(parameter[0], parameter[1]))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[*].field").value(hasItem(parameter[0])));
        }
        verifyNoInteractions(branchService);
    }

    // --- get one --------------------------------------------------------------------------------

    @Test
    void getOne_returnsTheContractFieldsAndNeverTheBusinessId() throws Exception {
        when(branchService.findById(any(), eq(7L))).thenReturn(branch(7L));

        mockMvc.perform(get(BASE + "/7").cookie(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.code").value("TK-01"))
                .andExpect(jsonPath("$.name").value("Toul Kork"))
                .andExpect(jsonPath("$.phone").value("+855 12 345 678"))
                .andExpect(jsonPath("$.address").value("St. 289"))
                .andExpect(jsonPath("$.city").value("Phnom Penh"))
                .andExpect(jsonPath("$.timezone").value("Asia/Phnom_Penh"))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.taxRate").value(10.0))
                .andExpect(jsonPath("$.latitude").value(11.581234))
                .andExpect(jsonPath("$.longitude").value(104.892345))
                .andExpect(jsonPath("$.receiptFooter").value("Thank you!"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.createdAt").value("2026-12-14T03:15:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-12-14T03:15:00Z"))
                .andExpect(jsonPath("$.createdBy.id").value(10))
                .andExpect(jsonPath("$.createdBy.fullName").value("Owner Person"))
                .andExpect(jsonPath("$.updatedBy.id").value(10))
                .andExpect(jsonPath("$.businessId").doesNotExist())
                .andExpect(jsonPath("$.business").doesNotExist());
    }

    @Test
    void getOne_nullableFieldsAreSentAsNull() throws Exception {
        BranchResponse bare = new BranchResponse(8L, "BR001", "Old", null, null, null, "Asia/Phnom_Penh",
                BranchCurrency.USD, new BigDecimal("0.00"), null, null, null, true, CREATED, CREATED, null, null);
        when(branchService.findById(any(), eq(8L))).thenReturn(bare);

        mockMvc.perform(get(BASE + "/8").cookie(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(nullValue()))
                .andExpect(jsonPath("$.latitude").value(nullValue()))
                .andExpect(jsonPath("$.createdBy").value(nullValue()))
                .andExpect(jsonPath("$.updatedBy").value(nullValue()));
    }

    @Test
    void getOne_branchOfAnotherBusinessOrMissing_is404NotFound() throws Exception {
        when(branchService.findById(any(), eq(99L))).thenThrow(new ResourceNotFoundException());

        mockMvc.perform(get(BASE + "/99").cookie(owner()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    // --- create ---------------------------------------------------------------------------------

    @Test
    void create_validBody_is201WithLocationAndBody() throws Exception {
        when(branchService.create(any(), any())).thenReturn(branch(7L));

        mockMvc.perform(json(csrf(post(BASE), owner()), VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/branches/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.active").value(true));

        ArgumentCaptor<BranchRequest> request = ArgumentCaptor.forClass(BranchRequest.class);
        verify(branchService).create(any(), request.capture());
        assertThat(request.getValue().taxRate()).isEqualByComparingTo("10");
        assertThat(request.getValue().latitude()).isEqualByComparingTo("11.581234");
    }

    @Test
    void create_onlyCodeAndName_isEnough() throws Exception {
        when(branchService.create(any(), any())).thenReturn(branch(7L));

        mockMvc.perform(json(csrf(post(BASE), owner()), "{\"code\":\"TK-01\",\"name\":\"Toul Kork\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void create_trimsTextAndTurnsBlankOptionalsIntoNull() throws Exception {
        when(branchService.create(any(), any())).thenReturn(branch(7L));
        String body = "{\"code\":\"  TK-01 \",\"name\":\"  Toul Kork  \",\"phone\":\"   \",\"address\":\" St. 1 \","
                + "\"city\":\"\",\"timezone\":\"  \",\"receiptFooter\":\"  \"}";

        mockMvc.perform(json(csrf(post(BASE), owner()), body)).andExpect(status().isCreated());

        ArgumentCaptor<BranchRequest> request = ArgumentCaptor.forClass(BranchRequest.class);
        verify(branchService).create(any(), request.capture());
        assertThat(request.getValue().code()).isEqualTo("TK-01");
        assertThat(request.getValue().name()).isEqualTo("Toul Kork");
        assertThat(request.getValue().phone()).isNull();
        assertThat(request.getValue().address()).isEqualTo("St. 1");
        assertThat(request.getValue().city()).isNull();
        assertThat(request.getValue().timezone()).isNull();
        assertThat(request.getValue().receiptFooter()).isNull();
    }

    @Test
    void create_ignoresFieldsTheClientMustNotSend() throws Exception {
        when(branchService.create(any(), any())).thenReturn(branch(7L));
        String body = "{\"code\":\"TK-01\",\"name\":\"Toul Kork\",\"id\":99,\"active\":false,\"businessId\":42,"
                + "\"createdBy\":{\"id\":1},\"updatedBy\":{\"id\":1},\"createdAt\":\"2020-01-01T00:00:00Z\"}";

        mockMvc.perform(json(csrf(post(BASE), owner()), body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.businessId").doesNotExist());
    }

    @Test
    void create_missingCodeOrName_is400() throws Exception {
        mockMvc.perform(json(csrf(post(BASE), owner()), "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(hasItem("code")))
                .andExpect(jsonPath("$.errors[*].field").value(hasItem("name")));
        verifyNoInteractions(branchService);
    }

    @Test
    void create_blankCodeOrName_is400() throws Exception {
        mockMvc.perform(json(csrf(post(BASE), owner()), "{\"code\":\"   \",\"name\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(hasItem("code")))
                .andExpect(jsonPath("$.errors[*].field").value(hasItem("name")));
    }

    @Test
    void create_codeWithForbiddenCharacters_is400() throws Exception {
        for (String code : new String[] {"AB CD", "TK_01", "TK.01", "ទី១", "TK/01"}) {
            assertInvalid("code", "\"" + code + "\"");
        }
    }

    @Test
    void create_codeOf20Characters_isAccepted() throws Exception {
        when(branchService.create(any(), any())).thenReturn(branch(7L));

        mockMvc.perform(json(csrf(post(BASE), owner()), "{\"code\":\"" + "A".repeat(20) + "\",\"name\":\"N\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void create_codeOf21Characters_is400() throws Exception {
        assertInvalid("code", "\"" + "A".repeat(21) + "\"");
    }

    @Test
    void create_textFieldsOverTheirLimit_are400() throws Exception {
        assertInvalid("name", "\"" + "n".repeat(151) + "\"");
        assertInvalid("phone", "\"" + "1".repeat(33) + "\"");
        assertInvalid("address", "\"" + "a".repeat(256) + "\"");
        assertInvalid("city", "\"" + "c".repeat(101) + "\"");
        assertInvalid("receiptFooter", "\"" + "r".repeat(256) + "\"");
    }

    @Test
    void create_timezoneThatIsNotIana_is400() throws Exception {
        for (String zone : new String[] {"Mars/Olympus", "+03:00", "phnom penh", "Asia/phnom_penh"}) {
            assertInvalid("timezone", "\"" + zone + "\"");
        }
    }

    @Test
    void create_aRealIanaTimezoneIsAccepted() throws Exception {
        when(branchService.create(any(), any())).thenReturn(branch(7L));
        for (String zone : new String[] {"Asia/Bangkok", "UTC", "America/New_York"}) {
            mockMvc.perform(json(csrf(post(BASE), owner()),
                            "{\"code\":\"A\",\"name\":\"N\",\"timezone\":\"" + zone + "\"}"))
                    .andExpect(status().isCreated());
        }
    }

    @Test
    void create_currencyOtherThanUsdOrKhr_is400() throws Exception {
        for (String currency : new String[] {"EUR", "usd", "US", "KHRR"}) {
            assertInvalid("currency", "\"" + currency + "\"");
        }
    }

    @Test
    void create_khrIsAccepted() throws Exception {
        when(branchService.create(any(), any())).thenReturn(branch(7L));

        mockMvc.perform(json(csrf(post(BASE), owner()), "{\"code\":\"A\",\"name\":\"N\",\"currency\":\"KHR\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void create_taxRateOutOfRangeOrTooManyDecimals_is400() throws Exception {
        assertInvalid("taxRate", "-0.01");
        assertInvalid("taxRate", "100.01");
        assertInvalid("taxRate", "1000");
        assertInvalid("taxRate", "10.123");
    }

    @Test
    void create_taxRateAtTheLimitsIsAccepted() throws Exception {
        when(branchService.create(any(), any())).thenReturn(branch(7L));
        for (String rate : new String[] {"0", "100", "100.00", "10.5", "0.01"}) {
            mockMvc.perform(json(csrf(post(BASE), owner()),
                            "{\"code\":\"A\",\"name\":\"N\",\"taxRate\":" + rate + "}"))
                    .andExpect(status().isCreated());
        }
    }

    @Test
    void create_coordinatesOutOfRangeOrTooPrecise_are400() throws Exception {
        assertInvalid("latitude", "90.000001");
        assertInvalid("latitude", "-91");
        assertInvalid("latitude", "11.1234567");
        assertInvalid("longitude", "180.5");
        assertInvalid("longitude", "-181");
        assertInvalid("longitude", "104.1234567");
    }

    @Test
    void create_coordinatesAtTheLimitsAreAccepted() throws Exception {
        when(branchService.create(any(), any())).thenReturn(branch(7L));

        mockMvc.perform(json(csrf(post(BASE), owner()),
                        "{\"code\":\"A\",\"name\":\"N\",\"latitude\":-90,\"longitude\":180}"))
                .andExpect(status().isCreated());
    }

    @Test
    void create_latitudeWithoutLongitude_is400OnTheMissingField() throws Exception {
        when(branchService.create(any(), any()))
                .thenThrow(new ValidationFailedException("longitude", "Enter the longitude too."));

        mockMvc.perform(json(csrf(post(BASE), owner()), "{\"code\":\"A\",\"name\":\"N\",\"latitude\":11.5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("longitude"));
    }

    @Test
    void create_codeTaken_is409BranchCodeTaken() throws Exception {
        when(branchService.create(any(), any())).thenThrow(new BranchCodeTakenException());

        mockMvc.perform(json(csrf(post(BASE), owner()), VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("BRANCH_CODE_TAKEN"))
                .andExpect(jsonPath("$.errors[0].field").value("code"));
    }

    @Test
    void create_nameTaken_is409BranchNameTaken() throws Exception {
        when(branchService.create(any(), any())).thenThrow(new BranchNameTakenException());

        mockMvc.perform(json(csrf(post(BASE), owner()), VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BRANCH_NAME_TAKEN"))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void create_notJson_is400MalformedRequest() throws Exception {
        mockMvc.perform(json(csrf(post(BASE), owner()), "not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    // --- update ---------------------------------------------------------------------------------

    @Test
    void update_validBody_is200() throws Exception {
        when(branchService.update(any(), eq(7L), any())).thenReturn(branch(7L));

        mockMvc.perform(json(csrf(put(BASE + "/7"), owner()), VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void update_invalidBody_is400() throws Exception {
        mockMvc.perform(json(csrf(put(BASE + "/7"), owner()), "{\"name\":\"N\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(hasItem("code")));
        verifyNoInteractions(branchService);
    }

    @Test
    void update_branchOfAnotherBusiness_is404() throws Exception {
        when(branchService.update(any(), eq(99L), any())).thenThrow(new ResourceNotFoundException());

        mockMvc.perform(json(csrf(put(BASE + "/99"), owner()), VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void update_duplicates_are409() throws Exception {
        when(branchService.update(any(), eq(7L), any())).thenThrow(new BranchCodeTakenException());
        mockMvc.perform(json(csrf(put(BASE + "/7"), owner()), VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BRANCH_CODE_TAKEN"));

        when(branchService.update(any(), eq(8L), any())).thenThrow(new BranchNameTakenException());
        mockMvc.perform(json(csrf(put(BASE + "/8"), owner()), VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BRANCH_NAME_TAKEN"));
    }

    // --- status ---------------------------------------------------------------------------------

    @Test
    void changeStatus_is200WithTheBranch() throws Exception {
        when(branchService.changeStatus(any(), eq(7L), any())).thenReturn(branch(7L));

        mockMvc.perform(json(csrf(patch(BASE + "/7/status"), owner()), "{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));

        ArgumentCaptor<BranchStatusRequest> request = ArgumentCaptor.forClass(BranchStatusRequest.class);
        verify(branchService).changeStatus(any(), eq(7L), request.capture());
        assertThat(request.getValue().active()).isFalse();
    }

    @Test
    void changeStatus_missingOrNullActive_is400() throws Exception {
        for (String body : new String[] {"{}", "{\"active\":null}"}) {
            mockMvc.perform(json(csrf(patch(BASE + "/7/status"), owner()), body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[0].field").value("active"));
        }
        verifyNoInteractions(branchService);
    }

    @Test
    void changeStatus_lastActiveBranch_is409() throws Exception {
        when(branchService.changeStatus(any(), eq(7L), any())).thenThrow(new LastActiveBranchException());

        mockMvc.perform(json(csrf(patch(BASE + "/7/status"), owner()), "{\"active\":false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LAST_ACTIVE_BRANCH"));
    }

    @Test
    void changeStatus_branchOfAnotherBusiness_is404() throws Exception {
        when(branchService.changeStatus(any(), eq(99L), any())).thenThrow(new ResourceNotFoundException());

        mockMvc.perform(json(csrf(patch(BASE + "/99/status"), owner()), "{\"active\":true}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void thereIsNoDeleteEndpoint() throws Exception {
        mockMvc.perform(csrf(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(BASE + "/7"),
                        owner()))
                .andExpect(status().isMethodNotAllowed());
    }
}
