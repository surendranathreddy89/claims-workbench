package com.protectyou.claims.claim;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.protectyou.claims.common.Market;
import com.protectyou.claims.common.PageResponse;
import com.protectyou.claims.common.ProductType;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    /** Stand-in for authentication until real login exists. */
    public static final String ADJUSTER_HEADER = "X-Adjuster-Id";

    private final ClaimQueryService claimQueryService;

    public ClaimController(ClaimQueryService claimQueryService) {
        this.claimQueryService = claimQueryService;
    }

    @Operation(summary = "List claims",
            description = "Sorted by priority (URGENT, HIGH, MEDIUM, LOW), then oldest reported date. "
                    + "Filters accept several values, e.g. status=FNOL&status=UNDER_REVIEW.")
    @GetMapping
    public PageResponse<ClaimSummaryResponse> list(
            @RequestParam(required = false) List<ClaimStatus> status,
            @RequestParam(required = false) List<ClaimPriority> priority,
            @RequestParam(required = false) List<Market> market,
            @RequestParam(required = false) List<ProductType> type,
            @Parameter(description = "'me' (uses the X-Adjuster-Id header), 'unassigned', or an adjuster id such as adj-002")
            @RequestParam(required = false) String assignee,
            @Parameter(description = "Current adjuster id, e.g. adj-001. Required when assignee=me.")
            @RequestHeader(name = ADJUSTER_HEADER, required = false) String adjusterId,
            @Parameter(description = "0-based page number")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        ClaimFilter filter = ClaimFilter.of(status, priority, market, type, assignee, adjusterId);
        return claimQueryService.list(filter, page, size);
    }

    @Operation(summary = "Claim details with policy, claimant and exposure by reserve category")
    @GetMapping("/{id}")
    public ClaimDetailResponse get(@PathVariable Long id) {
        return claimQueryService.get(id);
    }
}
