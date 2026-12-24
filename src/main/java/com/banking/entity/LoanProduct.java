package com.banking.entity;

import java.math.BigDecimal;
import java.util.Set;

/** Demo products. The charge is a flat percentage of the amount borrowed. */
public enum LoanProduct {
    QUICK("Quick loan", 500, 10_000, 10, 1, "EMPLOYED", "SELF_EMPLOYED", "UNEMPLOYED"),
    EMERGENCY("Emergency loan", 500, 20_000, 8, 3, "EMPLOYED", "SELF_EMPLOYED", "UNEMPLOYED"),
    EDUCATION("Education loan", 1_000, 100_000, 9, 12, "EMPLOYED", "SELF_EMPLOYED", "UNEMPLOYED"),
    FARMING("Farming loan", 1_000, 100_000, 9, 9, "SELF_EMPLOYED", "UNEMPLOYED"),
    SALARY("Salary advance", 1_000, 100_000, 7, 3, "EMPLOYED"),
    PERSONAL("Personal loan", 5_000, 500_000, 13, 24, "EMPLOYED", "SELF_EMPLOYED"),
    BUSINESS("Business loan", 5_000, 500_000, 14, 24, "SELF_EMPLOYED"),
    ASSET("Asset finance", 20_000, 2_000_000, 15, 48, "EMPLOYED", "SELF_EMPLOYED"),
    MORTGAGE("Home loan", 500_000, 9_000_000, 18, 120, "EMPLOYED", "SELF_EMPLOYED");

    public final String title;
    public final BigDecimal min, max, rate;
    public final int months;
    public final Set<String> eligible;

    LoanProduct(String title, int min, int max, int rate, int months, String... eligible) {
        this.title = title;
        this.min = BigDecimal.valueOf(min);
        this.max = BigDecimal.valueOf(max);
        this.rate = BigDecimal.valueOf(rate);
        this.months = months;
        this.eligible = Set.of(eligible);
    }
}
