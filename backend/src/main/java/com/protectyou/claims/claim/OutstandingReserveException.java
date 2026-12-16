package com.protectyou.claims.claim;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import com.protectyou.claims.common.CurrencyCode;
import com.protectyou.claims.common.UnprocessableEntityException;

/** SETTLED / CLOSED requested while reserve is still outstanding. HTTP 422. */
public class OutstandingReserveException extends UnprocessableEntityException {

    public OutstandingReserveException(ClaimStatus target, BigDecimal outstanding, CurrencyCode currency) {
        super(ClaimStatusTransitions.zeroOutstandingMessage(target, outstanding, currency),
                properties(target, outstanding, currency));
    }

    private static Map<String, Object> properties(ClaimStatus target, BigDecimal outstanding, CurrencyCode currency) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("targetStatus", target);
        properties.put("outstanding", outstanding);
        properties.put("currency", currency);
        return properties;
    }
}
