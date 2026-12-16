package com.protectyou.claims.claim;

import java.util.Map;

import com.protectyou.claims.common.UnprocessableEntityException;

/** Reserve adjustment or payment on a SETTLED, CLOSED or REJECTED claim. HTTP 422. */
public class FinancialChangeNotAllowedException extends UnprocessableEntityException {

    public FinancialChangeNotAllowedException(ClaimStatus status) {
        super(ClaimFinancialRules.financialChangesBlockedReason(status), Map.of("status", status));
    }
}
