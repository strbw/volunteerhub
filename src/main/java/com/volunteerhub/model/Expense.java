package com.volunteerhub.model;

public class Expense {
    private long id;
    private long campaignId;
    private String campaignTitle;
    private String title;
    private java.math.BigDecimal amount;
    private java.time.LocalDate spentDate;
    private String proofImage;
    private long createdBy;
    public long getId() { return id; }
    public void setId(long value) { this.id = value; }
    public long getCampaignId() { return campaignId; }
    public void setCampaignId(long value) { this.campaignId = value; }
    public String getCampaignTitle() { return campaignTitle; }
    public void setCampaignTitle(String value) { this.campaignTitle = value; }
    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }
    public java.math.BigDecimal getAmount() { return amount; }
    public void setAmount(java.math.BigDecimal value) { this.amount = value; }
    public java.time.LocalDate getSpentDate() { return spentDate; }
    public void setSpentDate(java.time.LocalDate value) { this.spentDate = value; }
    public java.util.Date getSpentDateAsDate() { return spentDate == null ? null : java.sql.Date.valueOf(spentDate); }
    public String getProofImage() { return proofImage; }
    public void setProofImage(String value) { this.proofImage = value; }
    public long getCreatedBy() { return createdBy; }
    public void setCreatedBy(long value) { this.createdBy = value; }
}
