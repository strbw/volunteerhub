package com.volunteerhub.dao;

import com.volunteerhub.config.DBConnectionPool;
import com.volunteerhub.model.Campaign;
import com.volunteerhub.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Bản mẫu do A viết. Sau khi merge, B (module M2) là người sở hữu file này
 * và tự bổ sung insert/update/search/phân trang.
 */
public class CampaignDAO {

    /** Lấy chiến dịch mới nhất theo danh sách trạng thái do SERVICE quyết định. */
    public List<Campaign> findByStatuses(List<String> statuses, int limit) {
        if (statuses == null || statuses.isEmpty()) {
            return Collections.emptyList();
        }
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < statuses.size(); i++) {
            in.append(i == 0 ? "?" : ",?");
        }
        String sql = "SELECT c.id, c.org_id, c.category_id, cat.name AS category_name, c.title, "
                + "c.description, c.location, c.start_date, c.end_date, c.quota, c.goal_amount, c.status "
                + "FROM campaigns c JOIN categories cat ON cat.id = c.category_id "
                + "WHERE c.status IN (" + in + ") "
                + "ORDER BY c.start_date DESC LIMIT ?";
        List<Campaign> list = new ArrayList<>();
        try (Connection conn = DBConnectionPool.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (String s : statuses) {
                ps.setString(idx++, s);
            }
            ps.setInt(idx, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được chiến dịch: " + e.getMessage(), e);
        }
        return list;
    }

    private Campaign map(ResultSet rs) throws SQLException {
        Campaign c = new Campaign();
        c.setId(rs.getLong("id"));
        c.setOrgId(rs.getLong("org_id"));
        c.setCategoryId(rs.getLong("category_id"));
        c.setCategoryName(rs.getString("category_name"));
        c.setTitle(rs.getString("title"));
        c.setDescription(rs.getString("description"));
        c.setLocation(rs.getString("location"));
        c.setStartDate(rs.getTimestamp("start_date"));
        c.setEndDate(rs.getTimestamp("end_date"));
        c.setQuota(rs.getInt("quota"));
        c.setGoalAmount(rs.getBigDecimal("goal_amount"));
        c.setStatus(rs.getString("status"));
        return c;
    }
}
