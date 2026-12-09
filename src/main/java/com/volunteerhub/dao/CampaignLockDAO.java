package com.volunteerhub.dao;

import com.volunteerhub.dto.CampaignRef;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Khóa dòng chiến dịch (SELECT ... FOR UPDATE) trong giao dịch. Mọi thao tác "đếm rồi ghi"
 * (kiểm tra quota, kiểm tra chi <= thu) phải khóa trước để hai yêu cầu đồng thời không vượt qua kiểm tra cùng lúc.
 */
public class CampaignLockDAO {

    /** @return null nếu không có chiến dịch. */
    public CampaignRef lock(Connection c, long campaignId) throws SQLException {
        CampaignRef ref = null;
        long orgId = 0;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, status, quota, end_date, org_id FROM campaigns WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, campaignId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ref = new CampaignRef();
                    ref.setId(rs.getLong("id"));
                    ref.setStatus(rs.getString("status"));
                    ref.setQuota(rs.getInt("quota"));
                    ref.setEndDate(rs.getTimestamp("end_date"));
                    orgId = rs.getLong("org_id");
                }
            }
        }
        if (ref == null) return null;
        try (PreparedStatement ps = c.prepareStatement("SELECT user_id FROM organizations WHERE id = ?")) {
            ps.setLong(1, orgId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) ref.setOwnerUserId(rs.getLong(1));
            }
        }
        return ref;
    }

    /** Chỉ đổi khi trạng thái hiện tại đúng là "from" (chống đổi hai lần). */
    public int changeStatus(Connection c, long campaignId, String from, String to) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE campaigns SET status = ? WHERE id = ? AND status = ?")) {
            ps.setString(1, to);
            ps.setLong(2, campaignId);
            ps.setString(3, from);
            return ps.executeUpdate();
        }
    }
}
