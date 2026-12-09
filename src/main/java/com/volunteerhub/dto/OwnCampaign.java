package com.volunteerhub.dto;

import com.volunteerhub.util.RegistrationRules;

public class OwnCampaign {
    private long id;
    private String title, status;
    private int quota, approved, pending;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getQuota() { return quota; }
    public void setQuota(int quota) { this.quota = quota; }
    public int getApproved() { return approved; }
    public void setApproved(int approved) { this.approved = approved; }
    public int getPending() { return pending; }
    public void setPending(int pending) { this.pending = pending; }

    public boolean isStartable() { return RegistrationRules.canStart(status); }
    public boolean isCompletable() { return RegistrationRules.canComplete(status); }
}
