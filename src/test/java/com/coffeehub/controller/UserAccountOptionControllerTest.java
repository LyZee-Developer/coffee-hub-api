package com.coffeehub.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coffeehub.config.SecurityConfig;
import com.coffeehub.dto.UserAccountSummary;
import com.coffeehub.service.UserAccountService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = UserAccountOptionController.class)
@Import(SecurityConfig.class)
class UserAccountOptionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserAccountService service;

    @Test
    void options_returnsTheContractFields() throws Exception {
        when(service.findOptions()).thenReturn(List.of(new UserAccountSummary(7L, "dara2026", "ដារ៉ា", "Dara", "CASHIER")));

        mockMvc.perform(get("/api/v1/user-accounts/options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(7))
                .andExpect(jsonPath("$.data[0].username").value("dara2026"))
                .andExpect(jsonPath("$.data[0].fullName").value("ដារ៉ា"))
                .andExpect(jsonPath("$.data[0].fullNameEn").value("Dara"))
                .andExpect(jsonPath("$.data[0].roleCode").value("CASHIER"));
    }
}
