package com.volunteerhub.service;

import com.volunteerhub.dao.DonationDAO;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.Donation;
import com.volunteerhub.util.BusinessException;

import java.util.List;

public class DonationService {

    private final DonationDAO donationDAO = new DonationDAO();
    public List<Donation> getDonationsForAdmin(
            SessionUser currentUser, long campaignId) {
        if (currentUser == null
                || !"ADMIN".equals(currentUser.getRole())) {
            throw new SecurityException(
                "Bạn không có quyền xem danh sách này.");
        }

        if (campaignId <= 0) {
            throw new BusinessException(
                "Mã chiến dịch phải là số nguyên dương.");
        }

        return donationDAO.findByCampaignId(campaignId);
    }
}