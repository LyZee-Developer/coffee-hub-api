package com.coffeehub.controller;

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
import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.dto.PermissionResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.service.PermissionService;
import com.coffeehub.specification.filter.PermissionRequestFilter;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(controllers = PermissionController.class)
@Import(SecurityConfig.class)
class PermissionControllerTest {

    private static final String URL = "/api/v1/permissions";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PermissionService service;

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static PermissionResponse response(String parentCode, boolean active) {
        Instant now = Instant.parse("2026-12-24T03:10:00Z");
        return new PermissionResponse("employee_view", parentCode, "View employees", active, now, null, now, null);
    }

    @Test
    void list_passesTheFilterAndReturnsTheContractFields() throws Exception {
        when(service.findAll(new PermissionRequestFilter("view", true))).thenReturn(List.of(response("employee", true)));

        mockMvc.perform(get(URL).param("q", "view").param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("employee_view"))
                .andExpect(jsonPath("$.data[0].parentCode").value("employee"))
                .andExpect(jsonPath("$.data[0].description").value("View employees"))
                .andExpect(jsonPath("$.data[0].active").value(true))
                .andExpect(jsonPath("$.data[0].createdAt").value("2026-12-24T03:10:00Z"));
    }

    @Test
    void getOne_topLevelHasANullParentCode() throws Exception {
        when(service.findByCode("employee_view")).thenReturn(response(null, true));

        mockMvc.perform(get(URL + "/employee_view"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.parentCode").value(nullValue()));
    }

    @Test
    void create_returns201() throws Exception {
        when(service.create(any())).thenReturn(response("employee", true));

        send(post(URL), "{\"code\":\"employee_view\",\"parentCode\":\"employee\",\"description\":\"View employees\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("employee_view"));
    }

    @Test
    void create_badCodeAndMissingDescription_returns400ForEach() throws Exception {
        send(post(URL), "{\"code\":\"employee-view\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field=='code')].message").value(PermissionConstant.CODE_INVALID))
                .andExpect(jsonPath("$.errors[?(@.field=='description')].message")
                        .value(PermissionConstant.DESCRIPTION_REQUIRED));
        verify(service, never()).create(any());
    }

    @Test
    void update_returns200() throws Exception {
        when(service.update(eq("employee_view"), any())).thenReturn(response(null, true));

        send(put(URL + "/employee_view"), "{\"parentCode\":null,\"description\":\"View employees\"}")
                .andExpect(status().isOk());
    }

    @Test
    void changeStatus_withActiveChildren_returns409() throws Exception {
        when(service.changeStatus(eq("employee"), any())).thenThrow(new ConflictException(
                ErrorCode.PERMISSION_HAS_ACTIVE_CHILDREN, "active", PermissionConstant.HAS_ACTIVE_CHILDREN));

        send(patch(URL + "/employee/status"), "{\"active\":false}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.PERMISSION_HAS_ACTIVE_CHILDREN));
    }
}
