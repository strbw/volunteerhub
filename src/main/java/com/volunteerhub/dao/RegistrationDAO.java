package com.volunteerhub.dao;

import com.volunteerhub.config.DBConnectionPool;
import com.volunteerhub.dto.OwnCampaign;
import com.volunteerhub.dto.RegistrationView;
import com.volunteerhub.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Chỉ SQL cho bảng registrations. Method nhận Connection dùng trong Tx của Service. */
public class RegistrationDAO {

    public RegistrationView findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, campaign_id, user_id, status, attended, created_at FROM registrations WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapBasic(rs) : null;
            }
        }
    }

    public RegistrationView findByCampaignAndUser(Connection c, long campaignId, long userId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, campaign_id, user_id, status, attended, created_at FROM registrations "
                + "WHERE campaign_id = ? AND user_id = ?")) {
            ps.setLong(1, campaignId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapBasic(rs) : null;
            }
        }
    }

    public int countByStatus(Connection c, long campaignId, String status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM registrations WHERE campaign_id = ? AND status = ?")) {
            ps.setLong(1, campaignId);
            ps.setString(2, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public long insert(Connection c, long campaignId, long userId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO registrations (campaign_id, user_id, status) VALUES (?, ?, 'PENDING')",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, campaignId);
            ps.setLong(2, userId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Không lấy được id đăng ký mới");
    }

    public void setStatus(Connection c, long id, String status, boolean resetAttended) throws SQLException {
        String sql = "UPDATE registrations SET status = ?" + (resetAttended ? ", attended = 0" : "") + " WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void setAttended(Connection c, long id, boolean attended) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE registrations SET attended = ? WHERE id = ?")) {
            ps.setBoolean(1, attended);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    // ---------- Đọc cho giao diện ----------
    public List<RegistrationView> findByUser(long userId) {
        String sql = "SELECT r.id, r.campaign_id, r.user_id, r.status, r.attended, r.created_at, "
            + "c.title AS campaign_title, c.status AS campaign_status "
            + "FROM registrations r JOIN campaigns c ON c.id = r.campaign_id WHERE r.user_id = ? ORDER BY r.id DESC";
        List<RegistrationView> list = new ArrayList<>();
        try (Connection c = DBConnectionPool.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RegistrationView v = mapBasic(rs);
                    v.setCampaignTitle(rs.getString("campaign_title"));
                    v.setCampaignStatus(rs.getString("campaign_status"));
                    list.add(v);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được danh sách đăng ký", e);
        }
        return list;
    }

    public List<RegistrationView> findByCampaign(long campaignId) {
        String sql = "SELECT r.id, r.campaign_id, r.user_id, r.status, r.attended, r.created_at, "
            + "c.title AS campaign_title, c.status AS campaign_status, u.full_name, u.email, u.phone "
            + "FROM registrations r JOIN campaigns c ON c.id = r.campaign_id JOIN users u ON u.id = r.user_id "
            + "WHERE r.campaign_id = ? ORDER BY CASE r.status WHEN 'PENDING' THEN 0 WHEN 'APPROVED' THEN 1 ELSE 2 END, r.id";
        List<RegistrationView> list = new ArrayList<>();
        try (Connection c = DBConnectionPool.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, campaignId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RegistrationView v = mapBasic(rs);
                    v.setCampaignTitle(rs.getString("campaign_title"));
                    v.setCampaignStatus(rs.getString("campaign_status"));
                    v.setFullName(rs.getString("full_name"));
                    v.setEmail(rs.getString("email"));
                    v.setPhone(rs.getString("phone"));
                    list.add(v);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được danh sách đăng ký của chiến dịch", e);
        }
        return list;
    }

    public boolean isCampaignOwner(long campaignId, long userId) {
        String sql = "SELECT 1 FROM campaigns c JOIN organizations o ON o.id = c.org_id WHERE c.id = ? AND o.user_id = ?";
        try (Connection c = DBConnectionPool.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, campaignId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không kiểm tra được quyền sở hữu chiến dịch", e);
        }
    }

    public List<OwnCampaign> findOwnCampaigns(long ownerUserId) {
        String sql = "SELECT c.id, c.title, c.status, c.quota, "
            + "(SELECT COUNT(*) FROM registrations r WHERE r.campaign_id = c.id AND r.status = 'APPROVED') AS approved, "
            + "(SELECT COUNT(*) FROM registrations r WHERE r.campaign_id = c.id AND r.status = 'PENDING') AS pending "
            + "FROM campaigns c JOIN organizations o ON o.id = c.org_id WHERE o.user_id = ? ORDER BY c.id DESC";
        List<OwnCampaign> list = new ArrayList<>();
        try (Connection c = DBConnectionPool.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, ownerUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OwnCampaign o = new OwnCampaign();
                    o.setId(rs.getLong("id"));
                    o.setTitle(rs.getString("title"));
                    o.setStatus(rs.getString("status"));
                    o.setQuota(rs.getInt("quota"));
                    o.setApproved(rs.getInt("approved"));
                    o.setPending(rs.getInt("pending"));
                    list.add(o);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được chiến dịch của tổ chức", e);
        }
        return list;
    }

    private RegistrationView mapBasic(ResultSet rs) throws SQLException {
        RegistrationView v = new RegistrationView();
        v.setId(rs.getLong("id"));
        v.setCampaignId(rs.getLong("campaign_id"));
        v.setUserId(rs.getLong("user_id"));
        v.setStatus(rs.getString("status"));
        v.setAttended(rs.getBoolean("attended"));
        v.setCreatedAt(rs.getTimestamp("created_at"));
        return v;
    }
}
