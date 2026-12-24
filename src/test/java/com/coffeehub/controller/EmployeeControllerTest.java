package com.coffeehub.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coffeehub.config.SecurityConfig;
import com.coffeehub.constant.EmployeeConstant;
import com.coffeehub.constant.ErrorCode;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.dto.EmployeeResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.dto.RoleSummary;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.service.EmployeeService;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.vo.employee.EmployeeRequest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** No cookie or CSRF header: sign-in security is paused (2026-12-20). */
@WebMvcTest(controllers = EmployeeController.class)
@Import(SecurityConfig.class)
class EmployeeControllerTest {

    private static final String URL = "/api/v1/employees";
    private static final String VALID_BODY = """
            {"fullName":"ស្រីនាង","fullNameEn":"Sreyneang","gender":"FEMALE","dateOfBirth":"2000-03-15",
             "cardIdentityNo":"010203040","phone1":"012 111 222","phone2":null,"address":null,"jobTitle":"Cashier",
             "hireDate":"2026-01-05","endDate":null,"roleId":3,"branchIds":[2]}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeService service;

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static EmployeeResponse response(boolean active) {
        return new EmployeeResponse(1091L, "EMP1091", "ស្រីនាង", "Sreyneang", Gender.FEMALE,
                LocalDate.of(2000, 3, 15), "010203040", "012 111 222", null, null, "Cashier",
                LocalDate.of(2026, 1, 5), null,
                new RoleSummary(3L, "CASHIER", "អ្នកគិតលុយ", "Cashier"),
                List.of(new BranchSummary(2L, "RS-01", "មាត់ទន្លេ", "Riverside")),
                true, "sreyneang", active, Instant.parse("2026-12-23T03:10:00Z"), null, null, null);
    }

    // --- GET list -------------------------------------------------------------------------------

    @Test
    void list_returnsTheContractFieldsAndPassesTheFilter() throws Exception {
        ArgumentCaptor<EmployeeRequestFilter> filter = ArgumentCaptor.forClass(EmployeeRequestFilter.class);
        when(service.findAll(filter.capture(), any()))
                .thenReturn(new PageResponse<>(List.of(response(true)), 0, 20, 1, 1));

        mockMvc.perform(get(URL).param("q", "sreyneang").param("roleId", "3").param("branchId", "2")
                        .param("active", "true").param("hasLogin", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(1091))
                .andExpect(jsonPath("$.data.content[0].employeeCode").value("EMP1091"))
                .andExpect(jsonPath("$.data.content[0].gender").value("FEMALE"))
                .andExpect(jsonPath("$.data.content[0].dateOfBirth").value("2000-03-15"))
                .andExpect(jsonPath("$.data.content[0].hireDate").value("2026-01-05"))
                .andExpect(jsonPath("$.data.content[0].endDate").value(nullValue()))
                .andExpect(jsonPath("$.data.content[0].role.code").value("CASHIER"))
                .andExpect(jsonPath("$.data.content[0].branches[0].code").value("RS-01"))
                .andExpect(jsonPath("$.data.content[0].hasLogin").value(true))
                .andExpect(jsonPath("$.data.content[0].username").value("sreyneang"))
                .andExpect(jsonPath("$.data.content[0].active").value(true))
                .andExpect(jsonPath("$.data.content[0].createdAt").value("2026-12-23T03:10:00Z"))
                .andExpect(jsonPath("$.data.content[0].createdBy").value(nullValue()))
                .andExpect(jsonPath("$.data.totalElements").value(1));
        assertThat(filter.getValue().getQ()).isEqualTo("sreyneang");
        assertThat(filter.getValue().getRoleId()).isEqualTo(3L);
        assertThat(filter.getValue().getBranchId()).isEqualTo(2L);
        assertThat(filter.getValue().getActive()).isTrue();
        assertThat(filter.getValue().getHasLogin()).isTrue();
    }

    @Test
    void list_withoutPagingParameters_usesPage0Size20SortedByEmployeeCode() throws Exception {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        when(service.findAll(any(), pageable.capture())).thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get(URL)).andExpect(status().isOk());

        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
        assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by(EmployeeConstant.DEFAULT_SORT));
    }

    // --- GET one --------------------------------------------------------------------------------

    @Test
    void getOne_unknownId_returns404() throws Exception {
        when(service.findById(9L)).thenThrow(new ResourceNotFoundException());

        mockMvc.perform(get(URL + "/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.NOT_FOUND));
    }

    // --- POST -----------------------------------------------------------------------------------

    @Test
    void create_returns201AndHandsOverTheBody() throws Exception {
        when(service.create(any())).thenReturn(response(true));

        send(post(URL), VALID_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.employeeCode").value("EMP1091"));

        ArgumentCaptor<EmployeeRequest> request = ArgumentCaptor.forClass(EmployeeRequest.class);
        verify(service).create(request.capture());
        assertThat(request.getValue().getFullName()).isEqualTo("ស្រីនាង");
        assertThat(request.getValue().getBranchIds()).containsExactly(2L);
    }

    @Test
    void create_missingRequiredFields_returns400ForEachOne() throws Exception {
        send(post(URL), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED))
                .andExpect(jsonPath("$.errors[?(@.field=='fullName')].message").value(EmployeeConstant.FULL_NAME_REQUIRED))
                .andExpect(jsonPath("$.errors[?(@.field=='gender')].message").value(EmployeeConstant.GENDER_REQUIRED))
                .andExpect(jsonPath("$.errors[?(@.field=='roleId')].message").value(EmployeeConstant.ROLE_REQUIRED));
        verify(service, never()).create(any());
    }

    @Test
    void create_unknownGender_returns400MalformedRequest() throws Exception {
        send(post(URL), VALID_BODY.replace("\"FEMALE\"", "\"CAT\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.MALFORMED_REQUEST));
        verify(service, never()).create(any());
    }

    @Test
    void create_dateOfBirthInTheFuture_returns400() throws Exception {
        String future = LocalDate.now().plusDays(1).toString();

        send(post(URL), VALID_BODY.replace("2000-03-15", future))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("dateOfBirth"));
    }

    @Test
    void create_cardNumberTaken_returns409WithTheField() throws Exception {
        when(service.create(any())).thenThrow(new ConflictException(
                ErrorCode.CARD_IDENTITY_TAKEN, "cardIdentityNo", EmployeeConstant.CARD_IDENTITY_TAKEN));

        send(post(URL), VALID_BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.CARD_IDENTITY_TAKEN))
                .andExpect(jsonPath("$.errors[0].field").value("cardIdentityNo"));
    }

    // --- PUT / PATCH ----------------------------------------------------------------------------

    @Test
    void update_returns200() throws Exception {
        when(service.update(eq(1091L), any())).thenReturn(response(true));

        send(put(URL + "/1091"), VALID_BODY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1091));
    }

    @Test
    void changeStatus_lastActiveOwner_returns409() throws Exception {
        when(service.changeStatus(eq(1090L), any())).thenThrow(new ConflictException(
                ErrorCode.LAST_ACTIVE_OWNER, "active", EmployeeConstant.LAST_ACTIVE_OWNER));

        send(patch(URL + "/1090/status"), "{\"active\":false}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.LAST_ACTIVE_OWNER));
    }

    @Test
    void changeStatus_missingActive_returns400() throws Exception {
        send(patch(URL + "/1091/status"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("active"));
    }

    @Test
    void list_withoutActive_asksForActiveOnly() throws Exception {
        mockMvc.perform(get("/api/v1/employees")).andExpect(status().isOk());

        ArgumentCaptor<EmployeeRequestFilter> filter = ArgumentCaptor.forClass(EmployeeRequestFilter.class);
        verify(service).findAll(filter.capture(), any());
        assertThat(filter.getValue().getActive()).isTrue();
    }
}
