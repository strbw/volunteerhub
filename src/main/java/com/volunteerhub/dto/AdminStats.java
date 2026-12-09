package com.volunteerhub.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

public class AdminStats {
    private final List<StatusCount> statusCounts;
    private final long totalCampaigns;
    private final long totalVolunteers;
    private final long totalOrganizations;
    private final long totalApprovedRegistrations;
    private final long totalAttendedRegistrations;
    private final BigDecimal totalConfirmedDonations;
    private final BigDecimal totalExpenses;
    private final BigDecimal totalBalance;
    private final List<MonthlyFinanceStat> monthlyStats;
    private final List<CampaignStatRow> campaignRows;

    public AdminStats(List<StatusCount> statusCounts, long totalCampaigns, long totalVolunteers,
                      long totalOrganizations, long totalApprovedRegistrations, long totalAttendedRegistrations,
                      BigDecimal totalConfirmedDonations, BigDecimal totalExpenses, BigDecimal totalBalance,
                      List<MonthlyFinanceStat> monthlyStats, List<CampaignStatRow> campaignRows) {
        this.statusCounts = statusCounts == null ? Collections.emptyList() : statusCounts;
        this.totalCampaigns = totalCampaigns;
        this.totalVolunteers = totalVolunteers;
        this.totalOrganizations = totalOrganizations;
        this.totalApprovedRegistrations = totalApprovedRegistrations;
        this.totalAttendedRegistrations = totalAttendedRegistrations;
        this.totalConfirmedDonations = totalConfirmedDonations == null ? BigDecimal.ZERO : totalConfirmedDonations;
        this.totalExpenses = totalExpenses == null ? BigDecimal.ZERO : totalExpenses;
        this.totalBalance = totalBalance == null ? BigDecimal.ZERO : totalBalance;
        this.monthlyStats = monthlyStats == null ? Collections.emptyList() : monthlyStats;
        this.campaignRows = campaignRows == null ? Collections.emptyList() : campaignRows;
    }

    public List<StatusCount> getStatusCounts() { return statusCounts; }
    public long getTotalCampaigns() { return totalCampaigns; }
    public long getTotalVolunteers() { return totalVolunteers; }
    public long getTotalOrganizations() { return totalOrganizations; }
    public long getTotalApprovedRegistrations() { return totalApprovedRegistrations; }
    public long getTotalAttendedRegistrations() { return totalAttendedRegistrations; }
    public BigDecimal getTotalConfirmedDonations() { return totalConfirmedDonations; }
    public BigDecimal getTotalExpenses() { return totalExpenses; }
    public BigDecimal getTotalBalance() { return totalBalance; }
    public List<MonthlyFinanceStat> getMonthlyStats() { return monthlyStats; }
    public List<CampaignStatRow> getCampaignRows() { return campaignRows; }
}
