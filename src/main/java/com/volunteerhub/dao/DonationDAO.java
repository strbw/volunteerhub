package com.volunteerhub.dao;

import com.volunteerhub.config.DBConnectionPool;
import com.volunteerhub.model.Donation;
import com.volunteerhub.util.DataAccessException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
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

    public Donation find(Connection c, long id, boolean lock) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM donations WHERE id=?" + (lock ? " FOR UPDATE" : ""))) {
            ps.setLong(1,id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapRow(rs) : null; }
        }
    }
    public List<Donation> list(Connection c, com.volunteerhub.dto.SessionUser user, boolean manage, long campaignId, String status) throws SQLException {
        String sql = "SELECT d.*,c.title AS campaign_title FROM donations d JOIN campaigns c ON c.id=d.campaign_id JOIN organizations o ON o.id=c.org_id WHERE 1=1";
        if (!manage) sql += " AND d.user_id=?";
        else if (!"ADMIN".equals(user.getRole())) sql += " AND o.user_id=?";
        if (campaignId > 0) sql += " AND d.campaign_id=?";
        if (!status.isEmpty()) sql += " AND d.status=?";
        List<Donation> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql + " ORDER BY d.id DESC")) {
            int i=1;
            if (!manage || !"ADMIN".equals(user.getRole())) ps.setLong(i++,user.getId());
            if (campaignId > 0) ps.setLong(i++,campaignId);
            if (!status.isEmpty()) ps.setString(i,status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) { Donation d = mapRow(rs); d.setCampaignTitle(rs.getString("campaign_title")); result.add(d); }
            }
        }
        return result;
    }
    public long insert(Connection c, Donation d) throws SQLException {
        String sql = "INSERT INTO donations(campaign_id,user_id,donor_name,amount,message,is_anonymous,proof_image,status) VALUES(?,?,?,?,?,?,?,'PENDING')";
        try (PreparedStatement ps = c.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1,d.getCampaignId());
            if (d.getUserId() == null) ps.setNull(2, Types.BIGINT);
            else ps.setLong(2, d.getUserId());
            ps.setString(3,d.getDonorName());
            ps.setBigDecimal(4,d.getAmount()); ps.setString(5,d.getMessage()); ps.setBoolean(6,d.isAnonymous()); ps.setString(7,d.getProofImage());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) return rs.getLong(1); }
            throw new SQLException("Không lấy được mã quyên góp");
        }
    }
    public boolean decide(Connection c, long id, String status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE donations SET status=?,confirmed_at=CASE WHEN ?='CONFIRMED' THEN UTC_TIMESTAMP() ELSE NULL END WHERE id=? AND status='PENDING'")) {
            ps.setString(1,status); ps.setString(2,status); ps.setLong(3,id);
            return ps.executeUpdate()==1;
        }
    }
    public BigDecimal sumConfirmed(Connection c, long campaignId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COALESCE(SUM(amount), 0) FROM donations WHERE campaign_id=? AND status='CONFIRMED'")) {
            ps.setLong(1, campaignId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBigDecimal(1) != null ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }
    public long countConfirmed(Connection c, long campaignId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM donations WHERE campaign_id=? AND status='CONFIRMED'")) {
            ps.setLong(1, campaignId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getLong(1) : 0L; }
        }
    }
    public List<Donation> findConfirmedByCampaign(Connection c, long campaignId) throws SQLException {
        String sql = "SELECT * FROM donations WHERE campaign_id=? AND status='CONFIRMED' ORDER BY confirmed_at DESC, id DESC";
        List<Donation> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, campaignId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) result.add(mapRow(rs)); }
        }
        return result;
    }

}
