package com.protectyou.claims.claim;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import com.protectyou.claims.common.CurrencyCode;
import com.protectyou.claims.common.MoneyFormat;
import com.protectyou.claims.common.UnprocessableEntityException;

/** A reserve change would take incurred (paid + outstanding) above the policy coverage limit. HTTP 422. */
public class CoverageLimitExceededException extends UnprocessableEntityException {

    public CoverageLimitExceededException(BigDecimal newIncurred, BigDecimal paid, BigDecimal newOutstanding,
                                          BigDecimal coverageLimit, CurrencyCode currency) {
        super("Incurred would be " + MoneyFormat.format(currency, newIncurred)
                        + " (paid " + MoneyFormat.format(currency, paid)
                        + " + outstanding " + MoneyFormat.format(currency, newOutstanding)
                        + "), above the policy coverage limit of " + MoneyFormat.format(currency, coverageLimit),
                properties(newIncurred, paid, newOutstanding, coverageLimit, currency));
    }

    private static Map<String, Object> properties(BigDecimal newIncurred, BigDecimal paid, BigDecimal newOutstanding,
                                                  BigDecimal coverageLimit, CurrencyCode currency) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("newIncurred", newIncurred);
        properties.put("paid", paid);
        properties.put("newOutstanding", newOutstanding);
        properties.put("coverageLimit", coverageLimit);
        properties.put("currency", currency);
        return properties;
    }
}
