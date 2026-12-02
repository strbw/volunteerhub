package com.volunteerhub.dao;

import com.volunteerhub.config.DBConnectionPool;
import com.volunteerhub.model.Donation;
import com.volunteerhub.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class DonationDAO {

    public List<Donation> findByCampaignId(long campaignId) {
        String sql = "SELECT * FROM donations "
                   + "WHERE campaign_id = ? "
                   + "ORDER BY created_at DESC, id DESC";

        List<Donation> donations = new ArrayList<>();

        try (Connection conn = DBConnectionPool.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, campaignId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    donations.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            throw new DataAccessException(
                "Không đọc được danh sách quyên góp", e);
        }

        return donations;
    }

    private Donation mapRow(ResultSet rs) throws SQLException {
        Donation donation = new Donation();

        donation.setId(rs.getLong("id"));
        donation.setCampaignId(rs.getLong("campaign_id"));

        long userId = rs.getLong("user_id");
        donation.setUserId(rs.wasNull() ? null : Long.valueOf(userId));

        donation.setDonorName(rs.getString("donor_name"));
        donation.setAmount(rs.getBigDecimal("amount"));
        donation.setMessage(rs.getString("message"));
        donation.setAnonymous(rs.getBoolean("is_anonymous"));
        donation.setProofImage(rs.getString("proof_image"));
        donation.setStatus(rs.getString("status"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            donation.setCreatedAt(createdAt.toLocalDateTime());
        }

        Timestamp confirmedAt = rs.getTimestamp("confirmed_at");
        if (confirmedAt != null) {
            donation.setConfirmedAt(confirmedAt.toLocalDateTime());
        }

        return donation;
    }
}