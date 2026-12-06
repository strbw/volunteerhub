package com.volunteerhub.dto;

import java.math.BigDecimal;

/** Tổng hợp quyên góp đã xác nhận (CONFIRMED) của một chiến dịch. */
public class DonationSummary {
    private final long campaignId;
    private final BigDecimal totalConfirmed;
    private final BigDecimal goalAmount;
    private final int progressPercent;
    private final long confirmedCount;

    public DonationSummary(long campaignId, BigDecimal totalConfirmed, BigDecimal goalAmount,
                           int progressPercent, long confirmedCount) {
        this.campaignId = campaignId;
        this.totalConfirmed = totalConfirmed == null ? BigDecimal.ZERO : totalConfirmed;
        this.goalAmount = goalAmount == null ? BigDecimal.ZERO : goalAmount;
        this.progressPercent = Math.max(0, progressPercent);
        this.confirmedCount = Math.max(0, confirmedCount);
    }

    public long getCampaignId() { return campaignId; }
    public BigDecimal getTotalConfirmed() { return totalConfirmed; }
    public BigDecimal getGoalAmount() { return goalAmount; }
    public int getProgressPercent() { return progressPercent; }
    public int getProgressBarPercent() { return Math.min(100, progressPercent); }
    public long getConfirmedCount() { return confirmedCount; }
}
