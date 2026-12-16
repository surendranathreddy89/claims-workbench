package com.protectyou.claims.common;

import java.math.BigDecimal;
import java.util.Locale;

/** Human-readable money for messages and audit details, e.g. "SGD 1,180,000.00". */
public final class MoneyFormat {

    private MoneyFormat() {
    }

    public static String format(CurrencyCode currency, BigDecimal amount) {
        return String.format(Locale.US, "%s %,.2f", currency, amount);
    }
}
