package com.coffeehub.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coffeehub.config.SecurityConfig;
import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.BranchSummary;
import com.coffeehub.dto.BusinessSummary;
import com.coffeehub.dto.EmployeeSummary;
import com.coffeehub.dto.RoleSummary;
import com.coffeehub.dto.SessionResponse;
import com.coffeehub.exception.AccountDisabledException;
import com.coffeehub.exception.AccountLockedException;
import com.coffeehub.exception.InvalidCredentialsException;
import com.coffeehub.service.AuthService;
import com.coffeehub.vo.auth.LoginRequest;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Sign-in security is paused: login only checks the password, no cookie and no CSRF header are involved. */
@WebMvcTest(controllers = {AuthController.class, AuthControllerTest.ProbeController.class})
@Import({SecurityConfig.class, AuthControllerTest.ProbeController.class})
class AuthControllerTest {

    /** Test-only endpoint that blows up, to check the 500 body. */
    @RestController
    @RequestMapping("/api/v1/probe")
    static class ProbeController {

        @GetMapping("/boom")
        String boom() {
            throw new IllegalStateException("secret internal detail");
        }
    }

    private static final String LOGIN = "/api/v1/auth/login";
    private static final String VALID_BODY = "{\"username\":\"sokha\",\"password\":\"pw\"}";

    private static final BranchSummary RIVERSIDE = new BranchSummary(7L, "RS-01", "មាត់ទន្លេ", "Riverside");
    private static final BranchSummary TOUL_KORK = new BranchSummary(8L, "TK-01", "ទួលគោក", null);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    // --- helpers --------------------------------------------------------------------------------

    private static SessionResponse session() {
        EmployeeSummary employee = new EmployeeSummary(12L, "EMP012", "សុខា", "Sokha", "sokha",
                new RoleSummary(2L, RoleConstant.MANAGER, "អ្នកគ្រប់គ្រង", null));
        return new SessionResponse(employee, new BusinessSummary("ហាងកាហ្វេ", "Coffee Hub"),
                List.of(RIVERSIDE, TOUL_KORK), null);
    }

    private ResultActions login(String body) throws Exception {
        return mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    // --- success --------------------------------------------------------------------------------

    @Test
    void login_rightPassword_returns200WithTheSessionAndNoCookie() throws Exception {
        when(authService.login(any())).thenReturn(session());

        login(VALID_BODY)
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.message").value("Successfully"))
                .andExpect(jsonPath("$.data.employee.id").value(12))
                .andExpect(jsonPath("$.data.employee.employeeCode").value("EMP012"))
                .andExpect(jsonPath("$.data.employee.fullName").value("សុខា"))
                .andExpect(jsonPath("$.data.employee.fullNameEn").value("Sokha"))
                .andExpect(jsonPath("$.data.employee.username").value("sokha"))
                .andExpect(jsonPath("$.data.employee.role.code").value("MANAGER"))
                .andExpect(jsonPath("$.data.employee.role.nameEn").value(nullValue()))
                .andExpect(jsonPath("$.data.business.name").value("ហាងកាហ្វេ"))
                .andExpect(jsonPath("$.data.business.nameEn").value("Coffee Hub"))
                .andExpect(jsonPath("$.data.branches", hasSize(2)))
                .andExpect(jsonPath("$.data.branches[0].nameEn").value("Riverside"))
                .andExpect(jsonPath("$.data.currentBranch").value(nullValue()))
                .andExpect(jsonPath("$.data.token").doesNotExist());
    }

    @Test
    void login_passesUsernameAndPasswordAsSent() throws Exception {
        when(authService.login(any())).thenReturn(session());

        login("{\"username\":\"admin@9900\",\"password\":\" pw \"}").andExpect(status().isOk());

        ArgumentCaptor<LoginRequest> captor = ArgumentCaptor.forClass(LoginRequest.class);
        verify(authService).login(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("admin@9900");
        assertThat(captor.getValue().getPassword()).isEqualTo(" pw ");
    }

    // --- bad body -------------------------------------------------------------------------------

    @Test
    void login_invalidBody_returns400WithFieldErrors() throws Exception {
        login("{\"username\":\" \",\"password\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("Some fields are invalid."))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[?(@.field=='username')].message").value("Enter your username."))
                .andExpect(jsonPath("$.errors[?(@.field=='password')].message").value("Enter your password."));
        verify(authService, never()).login(any());
    }

    @Test
    void login_emptyBody_returns400ForBothFields() throws Exception {
        login("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors", hasSize(2)));
    }

    @Test
    void login_malformedJson_returns400MalformedRequest() throws Exception {
        login("{not json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    // --- refused sign-in ------------------------------------------------------------------------

    @Test
    void login_wrongPassword_returns401InvalidCredentials() throws Exception {
        when(authService.login(any())).thenThrow(new InvalidCredentialsException());

        login(VALID_BODY)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void login_lockedAccount_returns401WithLockedUntil() throws Exception {
        when(authService.login(any())).thenThrow(new AccountLockedException(Instant.parse("2026-12-13T09:15:00Z")));

        login(VALID_BODY)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"))
                .andExpect(jsonPath("$.data.lockedUntil").value("2026-12-13T09:15:00Z"));
    }

    @Test
    void login_disabledAccount_returns401AccountDisabled() throws Exception {
        when(authService.login(any())).thenThrow(new AccountDisabledException());

        login(VALID_BODY)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    }

    // --- shared error format --------------------------------------------------------------------

    @Test
    void unknownPath_returns404InTheErrorShape() throws Exception {
        mockMvc.perform(get("/api/v1/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void unexpectedError_returns500WithAGenericBodyAndNoStackTrace() throws Exception {
        mockMvc.perform(get("/api/v1/probe/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(not(containsString("secret internal detail"))))
                .andExpect(content().string(not(containsString("IllegalStateException"))));
    }

    @Test
    void wrongMethod_returns405WithACode() throws Exception {
        mockMvc.perform(delete(LOGIN))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }
}
