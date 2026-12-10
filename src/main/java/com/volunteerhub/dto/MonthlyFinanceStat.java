package com.volunteerhub.dto;

import java.math.BigDecimal;

public class MonthlyFinanceStat {
    private final String month;
    private final String label;
    private final BigDecimal donationsConfirmed;
    private final BigDecimal expenses;

    public MonthlyFinanceStat(String month, String label, BigDecimal donationsConfirmed, BigDecimal expenses) {
        this.month = month;
        this.label = label;
        this.donationsConfirmed = donationsConfirmed == null ? BigDecimal.ZERO : donationsConfirmed;
        this.expenses = expenses == null ? BigDecimal.ZERO : expenses;
    }

    public String getMonth() { return month; }
    public String getLabel() { return label; }
    public BigDecimal getDonationsConfirmed() { return donationsConfirmed; }
    public BigDecimal getExpenses() { return expenses; }
}
