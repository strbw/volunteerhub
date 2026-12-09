package com.volunteerhub.dto;

import com.volunteerhub.service.FinanceService;
import com.volunteerhub.service.StatsService;
import java.math.BigDecimal;

public class CampaignStatRow {
    private final long campaignId;
    private final String title;
    private final String orgName;
    private final String status;
    private final int quota;
    private final int approvedVolunteers;
    private final int attendedVolunteers;
    private final BigDecimal goalAmount;
    private final BigDecimal totalConfirmed;
    private final BigDecimal totalExpense;

    public CampaignStatRow(long campaignId, String title, String orgName, String status, int quota,
                           int approvedVolunteers, int attendedVolunteers, BigDecimal goalAmount,
                           BigDecimal totalConfirmed, BigDecimal totalExpense) {
        this.campaignId = campaignId;
        this.title = title;
        this.orgName = orgName;
        this.status = status;
        this.quota = quota;
        this.approvedVolunteers = approvedVolunteers;
        this.attendedVolunteers = attendedVolunteers;
        this.goalAmount = goalAmount == null ? BigDecimal.ZERO : goalAmount;
        this.totalConfirmed = totalConfirmed == null ? BigDecimal.ZERO : totalConfirmed;
        this.totalExpense = totalExpense == null ? BigDecimal.ZERO : totalExpense;
    }

    public long getCampaignId() { return campaignId; }
    public String getTitle() { return title; }
    public String getOrgName() { return orgName; }
    public String getStatus() { return status; }
    public int getQuota() { return quota; }
    public int getApprovedVolunteers() { return approvedVolunteers; }
    public int getAttendedVolunteers() { return attendedVolunteers; }
    public BigDecimal getGoalAmount() { return goalAmount; }
    public BigDecimal getTotalConfirmed() { return totalConfirmed; }
    public BigDecimal getTotalExpense() { return totalExpense; }

    public BigDecimal getBalance() {
        return FinanceService.calculateBalance(totalConfirmed, totalExpense);
    }

    public int getAttendanceRatePercent() {
        return StatsService.calculateAttendanceRate(attendedVolunteers, approvedVolunteers);
    }

    public int getProgressPercent() {
        return FinanceService.calculateProgressPercent(totalConfirmed, goalAmount);
    }

    public int getProgressBarPercent() {
        return Math.min(100, getProgressPercent());
    }
}
