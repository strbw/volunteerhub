package com.volunteerhub.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

/** POJO chiến dịch. B sẽ bổ sung thêm trường khi làm module M2. */
public class Campaign {
    private long id;
    private long orgId;
    private long categoryId;
    private String categoryName;   // lấy từ JOIN categories
    private String title;
    private String description;
    private String location;
    private Timestamp startDate;
    private Timestamp endDate;
    private int quota;
    private BigDecimal goalAmount;
    private String status;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getOrgId() { return orgId; }
    public void setOrgId(long orgId) { this.orgId = orgId; }
    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Timestamp getStartDate() { return startDate; }
    public void setStartDate(Timestamp startDate) { this.startDate = startDate; }
    public Timestamp getEndDate() { return endDate; }
    public void setEndDate(Timestamp endDate) { this.endDate = endDate; }
    public int getQuota() { return quota; }
    public void setQuota(int quota) { this.quota = quota; }
    public BigDecimal getGoalAmount() { return goalAmount; }
    public void setGoalAmount(BigDecimal goalAmount) { this.goalAmount = goalAmount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
