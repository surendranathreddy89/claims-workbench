package com.protectyou.claims.claim;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.protectyou.claims.common.UnprocessableEntityException;

/** from -> to is not in the allowed transitions. HTTP 422. */
public class InvalidStatusTransitionException extends UnprocessableEntityException {

    private final ClaimStatus from;
    private final ClaimStatus to;

    public InvalidStatusTransitionException(ClaimStatus from, ClaimStatus to, Set<ClaimStatus> allowed) {
        super("Status change " + from + " -> " + to + " is not allowed", properties(from, to, allowed));
        this.from = from;
        this.to = to;
    }

    public ClaimStatus getFrom() {
        return from;
    }

    public ClaimStatus getTo() {
        return to;
    }

    private static Map<String, Object> properties(ClaimStatus from, ClaimStatus to, Set<ClaimStatus> allowed) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("currentStatus", from);
        properties.put("targetStatus", to);
        properties.put("allowedTransitions", allowed);
        return properties;
    }
}
