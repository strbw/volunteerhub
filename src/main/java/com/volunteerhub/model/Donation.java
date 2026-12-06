package com.volunteerhub.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;

/**
 *
 */
public class Donation {
    private long id;
    private long campaignId;
    private Long userId;
    private String donorName;
    private BigDecimal amount;
    private String message;
    private boolean anonymous;
    private String proofImage;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime confirmedAt;

    public Donation() {
    }

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public long getCampaignId() {
		return campaignId;
	}

	public void setCampaignId(long campaignId) {
		this.campaignId = campaignId;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public String getDonorName() {
		return donorName;
	}

	public void setDonorName(String donorName) {
		this.donorName = donorName;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public boolean isAnonymous() {
		return anonymous;
	}

	public void setAnonymous(boolean anonymous) {
		this.anonymous = anonymous;
	}

	public String getProofImage() {
		return proofImage;
	}

	public void setProofImage(String proofImage) {
		this.proofImage = proofImage;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getConfirmedAt() {
		return confirmedAt;
	}

	public void setConfirmedAt(LocalDateTime confirmedAt) {
		this.confirmedAt = confirmedAt;
	}

    private String campaignTitle;
    public String getCampaignTitle() { return campaignTitle; }
    public void setCampaignTitle(String value) { campaignTitle = value; }

    /** Chuyển thời gian UTC sang java.util.Date để JSP định dạng theo Asia/Ho_Chi_Minh. */
    public Date getCreatedAtDate() {
        return createdAt == null ? null : Date.from(createdAt.toInstant(ZoneOffset.UTC));
    }

    public Date getConfirmedAtDate() {
        return confirmedAt == null ? null : Date.from(confirmedAt.toInstant(ZoneOffset.UTC));
    }
}
