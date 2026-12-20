package com.coffeehub.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.assertj.core.api.Assertions.assertThat;

import com.coffeehub.config.SecurityConfig;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.BusinessSettingsResponse;
import com.coffeehub.dto.EmployeeSummary;
import com.coffeehub.dto.RoleSummary;
import com.coffeehub.enumeration.TaxMode;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.security.SessionTokenService;
import com.coffeehub.service.BusinessSettingsService;
import com.coffeehub.service.SessionUserService;
import com.coffeehub.vo.businesssettings.BusinessSettingsRequest;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(controllers = BusinessSettingsController.class)
@Import(SecurityConfig.class)
class BusinessSettingsControllerTest {

    private static final String URL = "/api/v1/business-settings";
    private static final String CSRF = "csrf-token-value";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private SessionTokenService tokens;

    @MockitoBean
    private BusinessSettingsService service;
    @MockitoBean
    private SessionUserService sessionUserService;

    private Instant now;
    private Instant exp;

    @BeforeEach
    void setUp() {
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        exp = now.plus(12, ChronoUnit.HOURS);
    }

    // --- helpers --------------------------------------------------------------------------------

    private Cookie session(String roleCode) {
        EmployeeSummary employee = new EmployeeSummary(12L, "EMP012", "សុខា", "Sokha", "sokha",
                new RoleSummary(2L, roleCode, "role", null));
        when(sessionUserService.loadActiveUser(eq(1L), eq(12L), any(), any(), any()))
                .thenReturn(Optional.of(new AuthenticatedUser(1L, employee, null, exp)));
        return new Cookie("CH_SESSION", tokens.issue(1L, 12L, roleCode, null, now, exp));
    }

    private static BusinessSettingsResponse response() {
        return new BusinessSettingsResponse("ហាងកាហ្វេ", "Coffee Hub", null, null, null, null, null, "USD",
                TaxMode.EXCLUSIVE, new BigDecimal("10.00"), 100, "km", null, null,
                Instant.parse("2026-12-20T10:20:24Z"), "sokha", null, null);
    }

    /** A valid body with one field replaced: {@code field} is the JSON name, {@code rawJsonValue} is JSON text. */
    private static String bodyWith(String field, String rawJsonValue) {
        String json = """
                {"name":"ហាងកាហ្វេ","nameEn":"Coffee Hub","legalName":null,"taxNumber":null,"phone":"012 345 678",
                 "address":null,"logoUrl":"https://example.com/logo.png","baseCurrency":"USD","taxMode":"EXCLUSIVE",
                 "defaultTaxRate":10.00,"khrRounding":100,"defaultLanguage":"km","receiptHeader":null,
                 "receiptFooter":null}""";
        if (field == null) {
            return json;
        }
        return json.replaceAll("\"" + field + "\":(\"[^\"]*\"|[^,}]*)", "\"" + field + "\":" + rawJsonValue);
    }

    private ResultActions putAsOwner(String body) throws Exception {
        return mockMvc.perform(put(URL).cookie(session(RoleConstant.OWNER), new Cookie("XSRF-TOKEN", CSRF))
                .header("X-XSRF-TOKEN", CSRF).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    // --- GET ------------------------------------------------------------------------------------

    @Test
    void get_signedInCashier_returns200WithTheContractFields() throws Exception {
        when(service.get()).thenReturn(response());

        mockMvc.perform(get(URL).cookie(session(RoleConstant.CASHIER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("ហាងកាហ្វេ"))
                .andExpect(jsonPath("$.data.nameEn").value("Coffee Hub"))
                .andExpect(jsonPath("$.data.legalName").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.baseCurrency").value("USD"))
                .andExpect(jsonPath("$.data.taxMode").value("EXCLUSIVE"))
                .andExpect(jsonPath("$.data.defaultTaxRate").value(10.00))
                .andExpect(jsonPath("$.data.khrRounding").value(100))
                .andExpect(jsonPath("$.data.defaultLanguage").value("km"))
                .andExpect(jsonPath("$.data.createdAt").value("2026-12-20T10:20:24Z"))
                .andExpect(jsonPath("$.data.createdBy").value("sokha"))
                .andExpect(jsonPath("$.data.updatedAt").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.updatedBy").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void get_notSavedYet_returns404NotFound() throws Exception {
        when(service.get()).thenThrow(new ResourceNotFoundException());

        mockMvc.perform(get(URL).cookie(session(RoleConstant.OWNER)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void get_withoutSession_returns401() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    // --- PUT: status codes and security ---------------------------------------------------------

    @Test
    void put_firstSave_returns201() throws Exception {
        when(service.exists()).thenReturn(false);
        when(service.save(any())).thenReturn(response());

        putAsOwner(bodyWith(null, null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("ហាងកាហ្វេ"));
    }

    @Test
    void put_laterSave_returns200() throws Exception {
        when(service.exists()).thenReturn(true);
        when(service.save(any())).thenReturn(response());

        putAsOwner(bodyWith(null, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.baseCurrency").value("USD"));
    }

    @Test
    @Disabled("Role checks (@PreAuthorize) are paused by the owner 2026-12-20; enable again when they are added.")
    void put_nonOwner_returns403AccessDenied() throws Exception {
        mockMvc.perform(put(URL).cookie(session(RoleConstant.MANAGER), new Cookie("XSRF-TOKEN", CSRF))
                        .header("X-XSRF-TOKEN", CSRF).contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(null, null)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        verify(service, never()).save(any());
    }

    @Test
    void put_withoutCsrfHeader_returns403CsrfInvalid() throws Exception {
        mockMvc.perform(put(URL).cookie(session(RoleConstant.OWNER)).contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(null, null)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));

        verify(service, never()).save(any());
    }

    @Test
    void put_withoutSession_returns401() throws Exception {
        mockMvc.perform(put(URL).cookie(new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", CSRF)
                        .contentType(MediaType.APPLICATION_JSON).content(bodyWith(null, null)))
                .andExpect(status().isUnauthorized());
    }

    // --- PUT: validation ------------------------------------------------------------------------

    private static Stream<Arguments> invalidFields() {
        String tooLong150 = "\"" + "x".repeat(151) + "\"";
        return Stream.of(
                Arguments.of("name", "\"   \""),
                Arguments.of("name", "null"),
                Arguments.of("name", tooLong150),
                Arguments.of("baseCurrency", "\"EUR\""),
                Arguments.of("baseCurrency", "null"),
                Arguments.of("taxMode", "null"),
                Arguments.of("defaultTaxRate", "100.001"),
                Arguments.of("defaultTaxRate", "-1"),
                Arguments.of("defaultTaxRate", "10.123"),
                Arguments.of("defaultTaxRate", "null"),
                Arguments.of("khrRounding", "50"),
                Arguments.of("khrRounding", "null"),
                Arguments.of("defaultLanguage", "\"fr\""),
                Arguments.of("defaultLanguage", "null"),
                Arguments.of("phone", "\"012-abc\""),
                Arguments.of("phone", "\"" + "1".repeat(33) + "\""),
                Arguments.of("logoUrl", "\"ftp://example.com/logo.png\""),
                Arguments.of("logoUrl", "\"example.com/logo.png\""),
                Arguments.of("logoUrl", "\"https://exa mple.com\""),
                Arguments.of("nameEn", tooLong150),
                Arguments.of("receiptFooter", "\"" + "x".repeat(256) + "\""));
    }

    @ParameterizedTest(name = "{0} = {1} is rejected")
    @MethodSource("invalidFields")
    void put_invalidField_returns400WithThatFieldInErrors(String field, String rawJsonValue) throws Exception {
        putAsOwner(bodyWith(field, rawJsonValue))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[?(@.field=='" + field + "')]").isNotEmpty());

        verify(service, never()).save(any());
    }

    @ParameterizedTest(name = "defaultTaxRate {0} is accepted")
    @CsvSource({"0", "0.00", "7.5", "100", "100.00", "99.99"})
    void put_taxRateOnTheEdgesOfTheRange_isAccepted(String rate) throws Exception {
        when(service.exists()).thenReturn(true);
        when(service.save(any())).thenReturn(response());

        putAsOwner(bodyWith("defaultTaxRate", rate)).andExpect(status().isOk());
    }

    @ParameterizedTest(name = "khrRounding {0} is accepted")
    @CsvSource({"1", "100", "500", "1000"})
    void put_allowedKhrRounding_isAccepted(String rounding) throws Exception {
        when(service.exists()).thenReturn(true);
        when(service.save(any())).thenReturn(response());

        putAsOwner(bodyWith("khrRounding", rounding)).andExpect(status().isOk());
    }

    @Test
    void put_unknownTaxMode_returns400MalformedRequest() throws Exception {
        // An enum value Jackson cannot read is rejected before Bean Validation runs, so it is not a field error.
        putAsOwner(bodyWith("taxMode", "\"BOTH\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void put_emptyBody_returns400ListingEveryRequiredField() throws Exception {
        putAsOwner("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[?(@.field=='name')]").isNotEmpty())
                .andExpect(jsonPath("$.errors[?(@.field=='baseCurrency')]").isNotEmpty())
                .andExpect(jsonPath("$.errors[?(@.field=='taxMode')]").isNotEmpty())
                .andExpect(jsonPath("$.errors[?(@.field=='defaultTaxRate')]").isNotEmpty())
                .andExpect(jsonPath("$.errors[?(@.field=='khrRounding')]").isNotEmpty())
                .andExpect(jsonPath("$.errors[?(@.field=='defaultLanguage')]").isNotEmpty());
    }

    @Test
    void put_textIsTrimmedAndEmptyOptionalTextBecomesNull() throws Exception {
        when(service.exists()).thenReturn(false);
        when(service.save(any())).thenReturn(response());
        String body = bodyWith("name", "\"  ហាងកាហ្វេ  \"")
                .replaceAll("\"nameEn\":\"[^\"]*\"", "\"nameEn\":\"   \"")
                .replaceAll("\"address\":null", "\"address\":\"\"")
                .replaceAll("\"logoUrl\":\"[^\"]*\"", "\"logoUrl\":\"  https://example.com/a.png \"");

        putAsOwner(body).andExpect(status().isCreated());

        ArgumentCaptor<BusinessSettingsRequest> captor = ArgumentCaptor.forClass(BusinessSettingsRequest.class);
        verify(service).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("ហាងកាហ្វេ");
        assertThat(captor.getValue().getNameEn()).isNull();
        assertThat(captor.getValue().getAddress()).isNull();
        assertThat(captor.getValue().getLogoUrl()).isEqualTo("https://example.com/a.png");
    }
}
