package com.protectyou.claims.claim;

import com.protectyou.claims.common.BadRequestException;

/** Moving to REJECTED, REOPENED or AWAITING_INFO needs a reason. HTTP 400. */
public class ReasonRequiredException extends BadRequestException {

    private final ClaimStatus target;

    public ReasonRequiredException(ClaimStatus target) {
        super("A reason is required when changing status to " + target);
        this.target = target;
    }

    public ClaimStatus getTarget() {
        return target;
    }
}
