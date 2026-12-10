package com.volunteerhub.dto;

import java.math.BigDecimal;

public class FinanceExportRow {
    private final String kind;
    private final long recordId;
    private final String campaignTitle;
    private final String description;
    private final BigDecimal amount;
    private final String status;
    private final String dateText;

    public FinanceExportRow(String kind, long recordId, String campaignTitle, String description,
                            BigDecimal amount, String status, String dateText) {
        this.kind = kind;
        this.recordId = recordId;
        this.campaignTitle = campaignTitle;
        this.description = description;
        this.amount = amount == null ? BigDecimal.ZERO : amount;
        this.status = status;
        this.dateText = dateText;
    }

    public String getKind() { return kind; }
    public long getRecordId() { return recordId; }
    public String getCampaignTitle() { return campaignTitle; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public String getDateText() { return dateText; }
}
