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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coffeehub.config.SecurityConfig;
import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.UserAccountConstant;
import com.coffeehub.dto.UserAccountResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.service.UserAccountService;
import com.coffeehub.vo.useraccount.CreateUserAccountRequest;
import java.time.Instant;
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

/** No cookie or CSRF header: sign-in security is paused (2026-12-20). The passwords here are made up. */
@WebMvcTest(controllers = UserAccountController.class)
@Import(SecurityConfig.class)
class UserAccountControllerTest {

    private static final String URL = "/api/v1/employees/1092/user-account";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserAccountService service;

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static UserAccountResponse response(boolean enabled) {
        Instant created = Instant.parse("2026-12-23T03:10:00Z");
        return new UserAccountResponse(7L, 1092L, "sreyneang", enabled, false, null, 0, null, created,
                created, null, created, null);
    }

    @Test
    void getOne_returnsTheContractFieldsAndNoPassword() throws Exception {
        when(service.findByEmployeeId(1092L)).thenReturn(response(true));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(7))
                .andExpect(jsonPath("$.data.employeeId").value(1092))
                .andExpect(jsonPath("$.data.username").value("sreyneang"))
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andExpect(jsonPath("$.data.locked").value(false))
                .andExpect(jsonPath("$.data.lockedUntil").value(nullValue()))
                .andExpect(jsonPath("$.data.failedLoginAttempts").value(0))
                .andExpect(jsonPath("$.data.passwordChangedAt").value("2026-12-23T03:10:00Z"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }

    @Test
    void getOne_noLogin_returns404() throws Exception {
        when(service.findByEmployeeId(1092L)).thenThrow(new ResourceNotFoundException());

        mockMvc.perform(get(URL)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.NOT_FOUND));
    }

    @Test
    void create_returns201AndAcceptsAnAtSign() throws Exception {
        when(service.create(eq(1092L), any())).thenReturn(response(true));

        send(post(URL), "{\"username\":\"admin@9900\",\"password\":\"test-pass-123\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.username").value("sreyneang"));

        ArgumentCaptor<CreateUserAccountRequest> request = ArgumentCaptor.forClass(CreateUserAccountRequest.class);
        verify(service).create(eq(1092L), request.capture());
        assertThat(request.getValue().getUsername()).isEqualTo("admin@9900");
    }

    @Test
    void create_usernameWithOtherCharactersSpacesOrTooShort_returns400() throws Exception {
        for (String username : new String[] {"sok.dara", "sok_dara", "sok-dara", "sok dara", " sokdara ", "ab"}) {
            send(post(URL), "{\"username\":\"" + username + "\",\"password\":\"test-pass-123\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("username"))
                    .andExpect(jsonPath("$.errors[0].message").value(UserAccountConstant.USERNAME_INVALID));
        }
        verify(service, never()).create(any(), any());
    }

    @Test
    void create_shortPasswordAndMissingUsername_returns400ForEach() throws Exception {
        send(post(URL), "{\"password\":\"short\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field=='username')].message").value(UserAccountConstant.USERNAME_REQUIRED))
                .andExpect(jsonPath("$.errors[?(@.field=='password')].message").value("Password is 8–128 characters."));
    }

    @Test
    void create_employeeAlreadyHasALogin_returns409WithEmptyErrors() throws Exception {
        when(service.create(eq(1092L), any())).thenThrow(
                new ConflictException(ErrorCode.USER_ACCOUNT_EXISTS, UserAccountConstant.USER_ACCOUNT_EXISTS));

        send(post(URL), "{\"username\":\"sreyneang\",\"password\":\"test-pass-123\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.USER_ACCOUNT_EXISTS))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void resetPassword_returns200WithNullData() throws Exception {
        send(post(URL + "/reset-password"), "{\"newPassword\":\"test-pass-456\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data").value(nullValue()));

        verify(service).resetPassword(eq(1092L), any());
    }

    @Test
    void resetPassword_missingPassword_returns400() throws Exception {
        send(post(URL + "/reset-password"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("newPassword"));
        verify(service, never()).resetPassword(any(), any());
    }

    @Test
    void changeStatus_returns200WithTheAccount() throws Exception {
        when(service.changeStatus(eq(1092L), any())).thenReturn(response(false));

        send(patch(URL + "/status"), "{\"enabled\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));
    }

    @Test
    void changeStatus_missingEnabled_returns400() throws Exception {
        send(patch(URL + "/status"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("enabled"));
    }
}
