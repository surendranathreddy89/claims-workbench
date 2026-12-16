package com.protectyou.claims.claim;

import java.util.List;

import com.protectyou.claims.common.BadRequestException;
import com.protectyou.claims.common.Market;
import com.protectyou.claims.common.ProductType;

/**
 * Filters for the claims list. Empty lists mean "no filter".
 * Either assignedAdjuster is set, or unassignedOnly is true, or neither (all claims).
 */
public record ClaimFilter(List<ClaimStatus> statuses,
                          List<ClaimPriority> priorities,
                          List<Market> markets,
                          List<ProductType> types,
                          String assignedAdjuster,
                          boolean unassignedOnly) {

    public static final String ASSIGNEE_ME = "me";
    public static final String ASSIGNEE_UNASSIGNED = "unassigned";

    public ClaimFilter {
        statuses = statuses == null ? List.of() : List.copyOf(statuses);
        priorities = priorities == null ? List.of() : List.copyOf(priorities);
        markets = markets == null ? List.of() : List.copyOf(markets);
        types = types == null ? List.of() : List.copyOf(types);
    }

    /**
     * Resolves the assignee parameter:
     * "me" -> the X-Adjuster-Id header (required then), "unassigned" -> no adjuster,
     * any other value -> that adjuster id, empty -> no assignee filter.
     */
    public static ClaimFilter of(List<ClaimStatus> statuses, List<ClaimPriority> priorities,
                                 List<Market> markets, List<ProductType> types,
                                 String assignee, String currentAdjusterId) {
        if (assignee == null || assignee.isBlank()) {
            return new ClaimFilter(statuses, priorities, markets, types, null, false);
        }
        String value = assignee.trim();
        if (value.equalsIgnoreCase(ASSIGNEE_ME)) {
            if (currentAdjusterId == null || currentAdjusterId.isBlank()) {
                throw new BadRequestException("X-Adjuster-Id header is required when assignee=me");
            }
            return new ClaimFilter(statuses, priorities, markets, types, currentAdjusterId.trim(), false);
        }
        if (value.equalsIgnoreCase(ASSIGNEE_UNASSIGNED)) {
            return new ClaimFilter(statuses, priorities, markets, types, null, true);
        }
        return new ClaimFilter(statuses, priorities, markets, types, value, false);
    }
}
