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
import com.coffeehub.constant.BranchConstant;
import com.coffeehub.constant.ErrorCode;
import com.coffeehub.dto.BranchResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.service.BranchService;
import com.coffeehub.specification.filter.BranchRequestFilter;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(controllers = BranchController.class)
@Import(SecurityConfig.class)
class BranchControllerTest {

    private static final String URL = "/api/v1/branches";
    private static final String VALID_BODY = """
            {"code":"bkk-01","name":"បឹងកេងកង","nameEn":"BKK1","phone":"012 345 678",
             "address":"St. 278","city":"Phnom Penh"}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BranchService service;

    // --- helpers --------------------------------------------------------------------------------

    /** Sends a JSON body. No cookie or CSRF header: sign-in security is paused (2026-12-20). */
    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static BranchResponse response(long id, boolean active) {
        return new BranchResponse(id, "BKK-01", "បឹងកេងកង", "BKK1", null, null, "Phnom Penh", active, 4,
                Instant.parse("2026-12-20T10:20:24Z"), "sokha", null, null);
    }

    // --- GET list -------------------------------------------------------------------------------

    @Test
    void list_returnsThePageShapeAndPassesTheFilterAndPageable() throws Exception {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        ArgumentCaptor<BranchRequestFilter> filter = ArgumentCaptor.forClass(BranchRequestFilter.class);
        when(service.findAll(filter.capture(), pageable.capture()))
                .thenReturn(new PageResponse<>(List.of(response(5L, true)), 0, 20, 1, 1));

        mockMvc.perform(get(URL)
                        .param("q", "phnom").param("active", "true").param("page", "0").param("size", "20")
                        .param("sort", "name,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(5))
                .andExpect(jsonPath("$.data.content[0].code").value("BKK-01"))
                .andExpect(jsonPath("$.data.content[0].nameEn").value("BKK1"))
                .andExpect(jsonPath("$.data.content[0].phone").value(nullValue()))
                .andExpect(jsonPath("$.data.content[0].active").value(true))
                .andExpect(jsonPath("$.data.content[0].employeeCount").value(4))
                .andExpect(jsonPath("$.data.content[0].createdAt").value("2026-12-20T10:20:24Z"))
                .andExpect(jsonPath("$.data.content[0].createdBy").value("sokha"))
                .andExpect(jsonPath("$.data.content[0].updatedAt").value(nullValue()))
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.totalPages").value(1));
        assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "name"));
        assertThat(filter.getValue().getQ()).isEqualTo("phnom");
        assertThat(filter.getValue().getActive()).isTrue();
    }

    @Test
    void list_withoutPagingParameters_usesPage0Size20SortedByCode() throws Exception {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        when(service.findAll(any(), pageable.capture())).thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get(URL)).andExpect(status().isOk());

        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
        assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by("code"));
    }

    @Test
    void list_sizeAbove100_isReducedTo100() throws Exception {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        when(service.findAll(any(), pageable.capture())).thenReturn(new PageResponse<>(List.of(), 0, 100, 0, 0));

        mockMvc.perform(get(URL).param("size", "500")).andExpect(status().isOk());

        assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void list_badSortFromTheService_returns400OnSort() throws Exception {
        when(service.findAll(any(), any())).thenThrow(new ValidationFailedException("sort", BranchConstant.SORT_INVALID));

        mockMvc.perform(get(URL).param("sort", "phone"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED))
                .andExpect(jsonPath("$.errors[0].field").value("sort"));
    }

    @Test
    void list_withoutSigningIn_returns200() throws Exception {
        when(service.findAll(any(), any())).thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get(URL)).andExpect(status().isOk());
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
    void create_returns201WithTheWrapper() throws Exception {
        when(service.create(any())).thenReturn(response(7L, true));

        send(post(URL), VALID_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.message").value("Successfully"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.code").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.id").value(7));
    }

    @Test
    void create_missingCodeAndBadCharacters_returns400WithFieldErrors() throws Exception {
        send(post(URL), VALID_BODY.replace("\"bkk-01\"", "\"bkk 01!\"").replace("\"បឹងកេងកង\"", "\"  \""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED))
                .andExpect(jsonPath("$.errors[?(@.field=='code')].message").value(BranchConstant.CODE_INVALID))
                .andExpect(jsonPath("$.errors[?(@.field=='name')].message").value(BranchConstant.NAME_REQUIRED));
        verify(service, never()).create(any());
    }

    @Test
    void create_codeTaken_returns409WithTheField() throws Exception {
        when(service.create(any())).thenThrow(
                new ConflictException(ErrorCode.BRANCH_CODE_TAKEN, "code", BranchConstant.CODE_TAKEN));

        send(post(URL), VALID_BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value(BranchConstant.CODE_TAKEN))
                .andExpect(jsonPath("$.code").value(ErrorCode.BRANCH_CODE_TAKEN))
                .andExpect(jsonPath("$.data").value(nullValue()))
                .andExpect(jsonPath("$.errors[0].field").value("code"))
                .andExpect(jsonPath("$.errors[0].message").value(BranchConstant.CODE_TAKEN));
    }

    @Test
    void create_withoutCsrfHeader_isAccepted() throws Exception {
        when(service.create(any())).thenReturn(response(7L, true));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated());
    }

    // --- PATCH status ---------------------------------------------------------------------------

    @Test
    void changeStatus_returns200() throws Exception {
        when(service.changeStatus(eq(7L), any())).thenReturn(response(7L, false));

        send(patch(URL + "/7/status"), "{\"active\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));
    }

    @Test
    void changeStatus_missingActive_returns400() throws Exception {
        send(patch(URL + "/7/status"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("active"));
    }

    @Test
    void changeStatus_lastActiveBranch_returns409() throws Exception {
        when(service.changeStatus(eq(7L), any())).thenThrow(new ConflictException(
                ErrorCode.LAST_ACTIVE_BRANCH, "active", BranchConstant.LAST_ACTIVE_BRANCH));

        send(patch(URL + "/7/status"), "{\"active\":false}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.LAST_ACTIVE_BRANCH));
    }

    @Test
    void list_withoutActive_asksForActiveOnly() throws Exception {
        mockMvc.perform(get("/api/v1/branches")).andExpect(status().isOk());

        ArgumentCaptor<BranchRequestFilter> filter = ArgumentCaptor.forClass(BranchRequestFilter.class);
        verify(service).findAll(filter.capture(), any());
        assertThat(filter.getValue().getActive()).isTrue();
    }
}
