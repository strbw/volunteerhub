package com.volunteerhub.dto;

import com.volunteerhub.model.Donation;
import com.volunteerhub.model.Expense;
import com.volunteerhub.model.FinanceCampaign;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/** Báo cáo thu - chi công khai cho một chiến dịch (chỉ chứa dữ liệu công khai an toàn). */
public class CampaignFinanceReport {
    private final FinanceCampaign campaign;
    private final DonationSummary summary;
    private final BigDecimal totalExpense;
    private final BigDecimal balance;
    private final List<Donation> donors;
    private final List<Expense> expenses;

    public CampaignFinanceReport(FinanceCampaign campaign, DonationSummary summary, BigDecimal totalExpense,
                                 BigDecimal balance, List<Donation> donors, List<Expense> expenses) {
        this.campaign = campaign;
        this.summary = summary;
        this.totalExpense = totalExpense == null ? BigDecimal.ZERO : totalExpense;
        this.balance = balance == null ? BigDecimal.ZERO : balance;
        this.donors = donors == null ? Collections.emptyList() : donors;
        this.expenses = expenses == null ? Collections.emptyList() : expenses;
    }

    public FinanceCampaign getCampaign() { return campaign; }
    public DonationSummary getSummary() { return summary; }
    public BigDecimal getTotalExpense() { return totalExpense; }
    public BigDecimal getBalance() { return balance; }
    public List<Donation> getDonors() { return donors; }
    public List<Expense> getExpenses() { return expenses; }
}
