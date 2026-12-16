package com.protectyou.claims.common;

/**
 * The six APAC markets. Each market has exactly one currency
 * (mirrors ck_policy_currency_matches_market in V1).
 */
public enum Market {
    SG(CurrencyCode.SGD),
    HK(CurrencyCode.HKD),
    MY(CurrencyCode.MYR),
    TH(CurrencyCode.THB),
    ID(CurrencyCode.IDR),
    PH(CurrencyCode.PHP);

    private final CurrencyCode currency;

    Market(CurrencyCode currency) {
        this.currency = currency;
    }

    public CurrencyCode currency() {
        return currency;
    }
}
