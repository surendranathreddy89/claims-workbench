package com.protectyou.claims.claim;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.protectyou.claims.common.BadRequestException;
import com.protectyou.claims.common.Market;
import com.protectyou.claims.common.PageResponse;
import com.protectyou.claims.common.ProductType;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    /** Stand-in for authentication until real login exists. */
    public static final String ADJUSTER_HEADER = "X-Adjuster-Id";

    private static final String SIZE_MESSAGE = "size must be between 1 and 100";

    private final ClaimQueryService claimQueryService;
    private final ClaimTransitionService claimTransitionService;
    private final ClaimFinancialService claimFinancialService;

    public ClaimController(ClaimQueryService claimQueryService, ClaimTransitionService claimTransitionService,
                           ClaimFinancialService claimFinancialService) {
        this.claimQueryService = claimQueryService;
        this.claimTransitionService = claimTransitionService;
        this.claimFinancialService = claimFinancialService;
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
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page must be 0 or greater") int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = SIZE_MESSAGE) @Max(value = 100, message = SIZE_MESSAGE) int size) {

        ClaimFilter filter = ClaimFilter.of(status, priority, market, type, assignee, adjusterId);
        return claimQueryService.list(filter, page, size);
    }

    @Operation(summary = "Claim details with policy, claimant, exposure by reserve category and allowed transitions")
    @GetMapping("/{id}")
    public ClaimDetailResponse get(@PathVariable Long id) {
        return claimQueryService.get(id);
    }

    @Operation(summary = "Claim timeline: all audit events, newest first")
    @GetMapping("/{id}/timeline")
    public List<ClaimEventResponse> timeline(@PathVariable Long id) {
        return claimQueryService.timeline(id);
    }

    @Operation(summary = "Change claim status",
            description = "400 = invalid body or missing reason, 404 = unknown claim, 409 = stale version, "
                    + "422 = transition not allowed or reserve still outstanding for SETTLED/CLOSED. "
                    + "Returns the updated claim.")
    @PostMapping("/{id}/transitions")
    public ClaimDetailResponse transition(
            @PathVariable Long id,
            @Parameter(description = "Adjuster making the change, e.g. adj-001 (recorded as actor)")
            @RequestHeader(name = ADJUSTER_HEADER) String adjusterId,
            @Valid @RequestBody ClaimTransitionRequest request) {
        return claimTransitionService.transition(id, request, requireActor(adjusterId));
    }

    @Operation(summary = "Set the outstanding reserve of one category",
            description = "amount is the NEW outstanding amount (snapshot), currency comes from the claim. "
                    + "400 = invalid body, 404 = unknown claim, 409 = stale version, "
                    + "422 = total outstanding would exceed the policy coverage limit. Returns the updated claim.")
    @PostMapping("/{id}/reserves")
    public ClaimDetailResponse adjustReserve(
            @PathVariable Long id,
            @Parameter(description = "Adjuster making the change, e.g. adj-001 (recorded as actor)")
            @RequestHeader(name = ADJUSTER_HEADER) String adjusterId,
            @Valid @RequestBody ReserveAdjustmentRequest request) {
        return claimFinancialService.adjustReserve(id, request, requireActor(adjusterId));
    }

    @Operation(summary = "Record a payment",
            description = "Also lowers the reserve of the same category by the amount. "
                    + "400 = invalid body, 404 = unknown claim, 409 = stale version, "
                    + "422 = amount is more than the outstanding reserve of the category. Returns the updated claim.")
    @PostMapping("/{id}/payments")
    public ClaimDetailResponse recordPayment(
            @PathVariable Long id,
            @Parameter(description = "Adjuster making the change, e.g. adj-001 (recorded as actor)")
            @RequestHeader(name = ADJUSTER_HEADER) String adjusterId,
            @Valid @RequestBody PaymentRequest request) {
        return claimFinancialService.recordPayment(id, request, requireActor(adjusterId));
    }

    /** Header is required by Spring; also reject blank or too long (actor columns are VARCHAR(50)). */
    private static String requireActor(String adjusterId) {
        String actor = adjusterId == null ? "" : adjusterId.trim();
        if (actor.isEmpty() || actor.length() > 50) {
            throw new BadRequestException(ADJUSTER_HEADER + " header must be 1-50 characters");
        }
        return actor;
    }
}
