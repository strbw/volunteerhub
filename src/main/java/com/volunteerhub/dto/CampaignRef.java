package com.volunteerhub.dto;

import java.sql.Timestamp;

/** Thông tin tối thiểu của chiến dịch đã được KHÓA dòng (FOR UPDATE) trong một giao dịch. */
public class CampaignRef {
    private long id, ownerUserId;
    private String status;
    private int quota;
    private Timestamp endDate;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(long ownerUserId) { this.ownerUserId = ownerUserId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getQuota() { return quota; }
    public void setQuota(int quota) { this.quota = quota; }
    public Timestamp getEndDate() { return endDate; }
    public void setEndDate(Timestamp endDate) { this.endDate = endDate; }
}
