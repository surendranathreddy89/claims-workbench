package com.protectyou.claims.claim;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Web layer only (no database): checks the 400 messages clients see. */
@WebMvcTest(ClaimController.class)
class ClaimControllerErrorTest {

    private static final String ALL_STATUSES =
            "FNOL, UNDER_REVIEW, AWAITING_INFO, APPROVED, REJECTED, IN_REPAIR, SETTLED, CLOSED, REOPENED";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClaimQueryService claimQueryService;

    @MockitoBean
    private ClaimTransitionService claimTransitionService;

    @MockitoBean
    private ClaimFinancialService claimFinancialService;

    @Test
    void pageSizeOutOfRange() throws Exception {
        mockMvc.perform(get("/api/claims").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("size must be between 1 and 100"))
                .andExpect(jsonPath("$.errors[0].field").value("size"));

        mockMvc.perform(get("/api/claims").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("size must be between 1 and 100"));
    }

    @Test
    void negativePage() throws Exception {
        mockMvc.perform(get("/api/claims").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("page must be 0 or greater"));
    }

    @Test
    void unknownEnumInQueryListsAllowedValues() throws Exception {
        mockMvc.perform(get("/api/claims").param("status", "OPEN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Invalid value 'OPEN' for 'status'. Allowed values: " + ALL_STATUSES));
    }

    @Test
    void onlyTheBadPartOfACommaListIsReported() throws Exception {
        mockMvc.perform(get("/api/claims").param("status", "FNOL,OPEN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Invalid value 'OPEN' for 'status'. Allowed values: " + ALL_STATUSES));
    }

    @Test
    void nonNumericId() throws Exception {
        mockMvc.perform(get("/api/claims/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid value 'abc' for 'id': expected a number"));
    }

    @Test
    void unknownEnumInBodyListsAllowedValues() throws Exception {
        mockMvc.perform(post("/api/claims/2/reserves")
                        .header("X-Adjuster-Id", "adj-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"FOO\",\"amount\":100,\"reason\":\"x\",\"version\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Invalid value 'FOO' for 'category'. Allowed values: INDEMNITY, EXPENSE"));
    }

    @Test
    void bodyValidationMessages() throws Exception {
        mockMvc.perform(post("/api/claims/2/payments")
                        .header("X-Adjuster-Id", "adj-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"INDEMNITY\",\"amount\":0,\"paidDate\":\"2026-12-01\",\"version\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("amount must be greater than 0"))
                .andExpect(jsonPath("$.errors[0].field").value("amount"));

        mockMvc.perform(post("/api/claims/2/reserves")
                        .header("X-Adjuster-Id", "adj-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"EXPENSE\",\"amount\":-1,\"version\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(2));
    }

    @Test
    void invalidDateInBody() throws Exception {
        mockMvc.perform(post("/api/claims/2/payments")
                        .header("X-Adjuster-Id", "adj-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"INDEMNITY\",\"amount\":10,\"paidDate\":\"2026-13-01\",\"version\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Invalid value '2026-13-01' for 'paidDate': expected a date like 2026-12-16"));
    }

    @Test
    void missingAdjusterHeader() throws Exception {
        mockMvc.perform(post("/api/claims/2/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"INDEMNITY\",\"amount\":10,\"paidDate\":\"2026-12-01\",\"version\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Required header 'X-Adjuster-Id' is not present."));
    }
}
