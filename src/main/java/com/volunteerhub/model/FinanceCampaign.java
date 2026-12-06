package com.volunteerhub.model;

public class FinanceCampaign {
    private long id;
    private long ownerId;
    private String title;
    private String status;
    public long getId() { return id; }
    public void setId(long value) { this.id = value; }
    public long getOwnerId() { return ownerId; }
    public void setOwnerId(long value) { this.ownerId = value; }
    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
}
