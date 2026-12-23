package com.coffeehub.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coffeehub.config.SecurityConfig;
import com.coffeehub.dto.RoleSummary;
import com.coffeehub.service.RoleService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = RoleController.class)
@Import(SecurityConfig.class)
class RoleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RoleService service;

    @Test
    void options_returnsTheActiveRolesAsAList() throws Exception {
        when(service.findOptions()).thenReturn(List.of(
                new RoleSummary(3L, "CASHIER", "អ្នកគិតលុយ", "Cashier"),
                new RoleSummary(1L, "OWNER", "ម្ចាស់ហាង", null)));

        mockMvc.perform(get("/api/v1/roles/options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("CASHIER"))
                .andExpect(jsonPath("$.data[1].code").value("OWNER"));
    }
}
