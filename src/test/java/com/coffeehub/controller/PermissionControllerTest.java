package com.coffeehub.controller;

import static org.assertj.core.api.Assertions.assertThat;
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
import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.dto.PermissionItemsResponse;
import com.coffeehub.dto.PermissionResponse;
import com.coffeehub.service.PermissionItemService;
import com.coffeehub.service.PermissionService;
import com.coffeehub.specification.filter.PermissionRequestFilter;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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

    @MockitoBean
    private PermissionItemService itemService;

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static PermissionResponse response(boolean active) {
        Instant now = Instant.parse("2026-12-24T03:10:00Z");
        return new PermissionResponse("employee.view", "employee", "View employees", active, now, null, now, null);
    }

    @Test
    void list_passesTheFilterAndReturnsTheContractFields() throws Exception {
        ArgumentCaptor<PermissionRequestFilter> filter = ArgumentCaptor.forClass(PermissionRequestFilter.class);
        when(service.findAll(filter.capture())).thenReturn(List.of(response(true)));

        mockMvc.perform(get(URL).param("q", "view").param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("employee.view"))
                .andExpect(jsonPath("$.data[0].parentCode").value("employee"))
                .andExpect(jsonPath("$.data[0].description").value("View employees"))
                .andExpect(jsonPath("$.data[0].active").value(true))
                .andExpect(jsonPath("$.data[0].createdAt").value("2026-12-24T03:10:00Z"));
        assertThat(filter.getValue().getQ()).isEqualTo("view");
        assertThat(filter.getValue().getActive()).isTrue();
    }

    @Test
    void getOne_acceptsACodeWithADotInTheUrl() throws Exception {
        when(service.findByCode("employee.view")).thenReturn(response(true));

        mockMvc.perform(get(URL + "/employee.view"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("employee.view"));
    }

    @Test
    void create_returns201() throws Exception {
        when(service.create(any())).thenReturn(response(true));

        send(post(URL), "{\"code\":\"employee.view\",\"parentCode\":\"employee\",\"description\":\"View employees\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("employee.view"));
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
        when(service.update(eq("employee.view"), any())).thenReturn(response(true));

        send(put(URL + "/employee.view"), "{\"description\":\"View employees\"}")
                .andExpect(status().isOk());
    }

    @Test
    void create_dotOnlyBetweenWords() throws Exception {
        when(service.create(any())).thenReturn(response(true));

        for (String code : List.of("employee.view", "hr.employee.create", "hr_employee")) {
            send(post(URL), "{\"code\":\"" + code + "\",\"description\":\"About it\"}")
                    .andExpect(status().isCreated());
        }
        for (String code : List.of("..", ".view", "employee.", "employee..view", "a", "a".repeat(51))) {
            send(post(URL), "{\"code\":\"" + code + "\",\"description\":\"About it\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].message").value(PermissionConstant.CODE_INVALID));
        }
    }

    @Test
    void changeStatus_returns200() throws Exception {
        when(service.changeStatus(eq("employee.view"), any())).thenReturn(response(false));

        send(patch(URL + "/employee.view/status"), "{\"active\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));
    }

    @Test
    void items_getAndPutReturnTheContractFields() throws Exception {
        PermissionItemsResponse items = new PermissionItemsResponse("hr.employee", List.of("hr.employee.create"));
        when(itemService.findByPermissionCode("hr.employee")).thenReturn(items);
        when(itemService.replace(eq("hr.employee"), any())).thenReturn(items);

        mockMvc.perform(get(URL + "/hr.employee/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissionCode").value("hr.employee"))
                .andExpect(jsonPath("$.data.itemCodes[0]").value("hr.employee.create"));
        send(put(URL + "/hr.employee/items"), "{\"itemCodes\":[\"hr.employee.create\"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.itemCodes[0]").value("hr.employee.create"));
    }

    @Test
    void items_missingListOrNullCode_returns400() throws Exception {
        for (String body : List.of("{}", "{\"itemCodes\":[null]}")) {
            send(put(URL + "/hr.employee/items"), body).andExpect(status().isBadRequest());
        }
        verify(itemService, never()).replace(any(), any());
    }

    @Test
    void list_withoutActive_asksForActiveOnly() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isOk());

        ArgumentCaptor<PermissionRequestFilter> filter = ArgumentCaptor.forClass(PermissionRequestFilter.class);
        verify(service).findAll(filter.capture());
        assertThat(filter.getValue().getActive()).isTrue();
    }

    @Test
    void list_emptyActive_asksForActiveOnly() throws Exception {
        mockMvc.perform(get(URL).param("active", "")).andExpect(status().isOk());

        ArgumentCaptor<PermissionRequestFilter> filter = ArgumentCaptor.forClass(PermissionRequestFilter.class);
        verify(service).findAll(filter.capture());
        assertThat(filter.getValue().getActive()).isTrue();
    }

    @Test
    void list_activeFalse_asksForInactiveOnly() throws Exception {
        mockMvc.perform(get(URL).param("active", "false")).andExpect(status().isOk());

        ArgumentCaptor<PermissionRequestFilter> filter = ArgumentCaptor.forClass(PermissionRequestFilter.class);
        verify(service).findAll(filter.capture());
        assertThat(filter.getValue().getActive()).isFalse();
    }
}
