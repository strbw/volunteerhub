package com.volunteerhub.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

public class OrgStats {
    private final long totalCampaigns;
    private final long totalApprovedVolunteers;
    private final long totalAttendedVolunteers;
    private final int attendanceRatePercent;
    private final BigDecimal totalConfirmedDonations;
    private final BigDecimal totalExpenses;
    private final BigDecimal totalBalance;
    private final List<MonthlyFinanceStat> monthlyStats;
    private final List<CampaignStatRow> campaignRows;

    public OrgStats(long totalCampaigns, long totalApprovedVolunteers, long totalAttendedVolunteers,
                    int attendanceRatePercent, BigDecimal totalConfirmedDonations, BigDecimal totalExpenses,
                    BigDecimal totalBalance, List<MonthlyFinanceStat> monthlyStats,
                    List<CampaignStatRow> campaignRows) {
        this.totalCampaigns = totalCampaigns;
        this.totalApprovedVolunteers = totalApprovedVolunteers;
        this.totalAttendedVolunteers = totalAttendedVolunteers;
        this.attendanceRatePercent = attendanceRatePercent;
        this.totalConfirmedDonations = totalConfirmedDonations == null ? BigDecimal.ZERO : totalConfirmedDonations;
        this.totalExpenses = totalExpenses == null ? BigDecimal.ZERO : totalExpenses;
        this.totalBalance = totalBalance == null ? BigDecimal.ZERO : totalBalance;
        this.monthlyStats = monthlyStats == null ? Collections.emptyList() : monthlyStats;
        this.campaignRows = campaignRows == null ? Collections.emptyList() : campaignRows;
    }

    public long getTotalCampaigns() { return totalCampaigns; }
    public long getTotalApprovedVolunteers() { return totalApprovedVolunteers; }
    public long getTotalAttendedVolunteers() { return totalAttendedVolunteers; }
    public int getAttendanceRatePercent() { return attendanceRatePercent; }
    public BigDecimal getTotalConfirmedDonations() { return totalConfirmedDonations; }
    public BigDecimal getTotalExpenses() { return totalExpenses; }
    public BigDecimal getTotalBalance() { return totalBalance; }
    public List<MonthlyFinanceStat> getMonthlyStats() { return monthlyStats; }
    public List<CampaignStatRow> getCampaignRows() { return campaignRows; }
}
