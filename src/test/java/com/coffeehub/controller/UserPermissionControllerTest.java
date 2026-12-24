package com.coffeehub.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coffeehub.config.SecurityConfig;
import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.dto.UserPermissionsResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.service.UserPermissionService;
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

/** No cookie or CSRF header: sign-in security is paused (2026-12-20). The people here are made up. */
@WebMvcTest(controllers = UserPermissionController.class)
@Import(SecurityConfig.class)
class UserPermissionControllerTest {

    private static final String URL = "/api/v1/user-permissions";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserPermissionService service;

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static UserPermissionsResponse response() {
        return new UserPermissionsResponse(7L, 1092L, "dara2026", "ដារ៉ា", "Dara", "CASHIER", false,
                List.of("order.refund"), List.of("order.create"), List.of("order.create", "order.refund"));
    }

    @Test
    void create_returns201AndTheContractFields() throws Exception {
        when(service.create(any())).thenReturn(response());

        send(post(URL), "{\"userAccountId\":7,\"permissionCodes\":[\"order.refund\"]}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.userAccountId").value(7))
                .andExpect(jsonPath("$.data.employeeId").value(1092))
                .andExpect(jsonPath("$.data.username").value("dara2026"))
                .andExpect(jsonPath("$.data.fullName").value("ដារ៉ា"))
                .andExpect(jsonPath("$.data.fullNameEn").value("Dara"))
                .andExpect(jsonPath("$.data.roleCode").value("CASHIER"))
                .andExpect(jsonPath("$.data.allPermissions").value(false))
                .andExpect(jsonPath("$.data.permissionCodes[0]").value("order.refund"))
                .andExpect(jsonPath("$.data.roleAllowedCodes[0]").value("order.create"))
                .andExpect(jsonPath("$.data.allowedCodes[1]").value("order.refund"));
    }

    @Test
    void create_missingUser_returns400() throws Exception {
        send(post(URL), "{\"permissionCodes\":[\"a\"]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("userAccountId"))
                .andExpect(jsonPath("$.errors[0].message").value(PermissionConstant.USER_ACCOUNT_REQUIRED));
        verify(service, never()).create(any());
    }

    @Test
    void create_emptyOrMissingList_returns400() throws Exception {
        for (String body : new String[] {"{\"userAccountId\":7,\"permissionCodes\":[]}", "{\"userAccountId\":7}"}) {
            send(post(URL), body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("permissionCodes"))
                    .andExpect(jsonPath("$.errors[0].message").value(PermissionConstant.PERMISSION_CODES_EMPTY));
        }
    }

    @Test
    void create_nullInTheList_returns400WithItsPlace() throws Exception {
        send(post(URL), "{\"userAccountId\":7,\"permissionCodes\":[null]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("permissionCodes[0]"));
    }

    @Test
    void create_adminOrOwner_returns409() throws Exception {
        when(service.create(any())).thenThrow(new ConflictException(ErrorCode.ROLE_PROTECTED, PermissionConstant.ROLE_PROTECTED));

        send(post(URL), "{\"userAccountId\":7,\"permissionCodes\":[\"a\"]}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROLE_PROTECTED"));
    }

    @Test
    void index_passesTheSearchText() throws Exception {
        when(service.findAll("dara")).thenReturn(List.of(response()));

        mockMvc.perform(get(URL).param("q", "dara"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].username").value("dara2026"));
    }

    @Test
    void getOne_unknownLogin_returns404() throws Exception {
        when(service.findByUserAccountId(99L)).thenThrow(new ResourceNotFoundException());

        mockMvc.perform(get(URL + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void replace_emptyListIsAllowedButMissingIsNot() throws Exception {
        when(service.replace(eq(7L), any())).thenReturn(response());

        send(put(URL + "/7"), "{\"permissionCodes\":[]}").andExpect(status().isOk());
        send(put(URL + "/7"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value(PermissionConstant.PERMISSION_CODES_REQUIRED));
    }
}
