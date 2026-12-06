package com.volunteerhub.dao;

import com.volunteerhub.config.DBConnectionPool;
import com.volunteerhub.model.Campaign;
import com.volunteerhub.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * DAO chiến dịch (module M2). Chỉ chứa truy vấn SQL thuần bằng PreparedStatement,
 * không chứa luật nghiệp vụ.
 */
public class CampaignDAO {

    private static final String BASE_SELECT =
            "SELECT c.id, c.org_id, o.org_name, c.category_id, cat.name AS category_name, "
            + "c.title, c.description, c.banner, c.location, c.start_date, c.end_date, "
            + "c.quota, c.goal_amount, c.status, c.reject_reason, c.created_at "
            + "FROM campaigns c "
            + "JOIN categories cat ON cat.id = c.category_id "
            + "JOIN organizations o ON o.id = c.org_id ";

    /** Lấy chiến dịch mới nhất theo danh sách trạng thái do SERVICE quyết định. */
    public List<Campaign> findByStatuses(List<String> statuses, int limit) {
        if (statuses == null || statuses.isEmpty()) {
            return Collections.emptyList();
        }
        String sql = BASE_SELECT
                + "WHERE c.status IN (" + placeholders(statuses.size()) + ") "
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

    public Campaign findById(long id) {
        String sql = BASE_SELECT + "WHERE c.id = ?";
        try (Connection conn = DBConnectionPool.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được chi tiết chiến dịch: " + e.getMessage(), e);
        }
    }

    public List<Campaign> findByOrgId(long orgId) {
        String sql = BASE_SELECT + "WHERE c.org_id = ? ORDER BY c.created_at DESC, c.id DESC";
        List<Campaign> list = new ArrayList<>();
        try (Connection conn = DBConnectionPool.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, orgId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được danh sách chiến dịch của tổ chức: " + e.getMessage(), e);
        }
        return list;
    }

    public List<Campaign> findAllForAdmin(String statusFilter) {
        boolean hasStatus = statusFilter != null && !statusFilter.isBlank();
        String sql = BASE_SELECT
                + (hasStatus ? "WHERE c.status = ? " : "")
                + "ORDER BY CASE WHEN c.status = 'PENDING' THEN 0 ELSE 1 END, c.created_at DESC, c.id DESC";
        List<Campaign> list = new ArrayList<>();
        try (Connection conn = DBConnectionPool.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasStatus) {
                ps.setString(1, statusFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được danh sách chiến dịch quản trị: " + e.getMessage(), e);
        }
        return list;
    }

    public List<Campaign> search(List<String> statuses, String keyword, Long categoryId,
                                 String location, int limit, int offset) {
        if (statuses == null || statuses.isEmpty()) {
            return Collections.emptyList();
        }
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<Object> params = new ArrayList<>();
        appendSearchWhere(sql, params, statuses, keyword, categoryId, location);
        sql.append(" ORDER BY c.start_date DESC, c.id DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        List<Campaign> list = new ArrayList<>();
        try (Connection conn = DBConnectionPool.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không tìm kiếm được chiến dịch: " + e.getMessage(), e);
        }
        return list;
    }

    public long countSearch(List<String> statuses, String keyword, Long categoryId, String location) {
        if (statuses == null || statuses.isEmpty()) {
            return 0;
        }
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM campaigns c ");
        List<Object> params = new ArrayList<>();
        appendSearchWhere(sql, params, statuses, keyword, categoryId, location);

        try (Connection conn = DBConnectionPool.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đếm được số chiến dịch: " + e.getMessage(), e);
        }
    }

    public long insert(Connection c, Campaign x) throws SQLException {
        String sql = "INSERT INTO campaigns (org_id, category_id, title, description, banner, location, "
                + "start_date, end_date, quota, goal_amount, status) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, x.getOrgId());
            ps.setLong(2, x.getCategoryId());
            ps.setString(3, x.getTitle());
            if (x.getDescription() == null) ps.setNull(4, Types.LONGVARCHAR);
            else ps.setString(4, x.getDescription());
            if (x.getBanner() == null) ps.setNull(5, Types.VARCHAR);
            else ps.setString(5, x.getBanner());
            ps.setString(6, x.getLocation());
            ps.setTimestamp(7, x.getStartDate());
            ps.setTimestamp(8, x.getEndDate());
            ps.setInt(9, x.getQuota());
            ps.setBigDecimal(10, x.getGoalAmount());
            ps.setString(11, x.getStatus());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Không lấy được id chiến dịch mới tạo.");
    }

    public int update(Connection c, Campaign x) throws SQLException {
        String sql = "UPDATE campaigns SET category_id = ?, title = ?, description = ?, location = ?, "
                + "start_date = ?, end_date = ?, quota = ?, goal_amount = ? WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, x.getCategoryId());
            ps.setString(2, x.getTitle());
            if (x.getDescription() == null) ps.setNull(3, Types.LONGVARCHAR);
            else ps.setString(3, x.getDescription());
            ps.setString(4, x.getLocation());
            ps.setTimestamp(5, x.getStartDate());
            ps.setTimestamp(6, x.getEndDate());
            ps.setInt(7, x.getQuota());
            ps.setBigDecimal(8, x.getGoalAmount());
            ps.setLong(9, x.getId());
            return ps.executeUpdate();
        }
    }

    public int updateStatus(Connection c, long id, String status, String rejectReason) throws SQLException {
        String sql = "UPDATE campaigns SET status = ?, reject_reason = ? WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            if (rejectReason == null) ps.setNull(2, Types.VARCHAR);
            else ps.setString(2, rejectReason);
            ps.setLong(3, id);
            return ps.executeUpdate();
        }
    }

    private void appendSearchWhere(StringBuilder sql, List<Object> params,
                                   List<String> statuses, String keyword, Long categoryId, String location) {
        sql.append("WHERE c.status IN (").append(placeholders(statuses.size())).append(")");
        params.addAll(statuses);

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim() + "%";
            sql.append(" AND (c.title LIKE ? OR c.description LIKE ?)");
            params.add(like);
            params.add(like);
        }
        if (categoryId != null && categoryId > 0) {
            sql.append(" AND c.category_id = ?");
            params.add(categoryId);
        }
        if (location != null && !location.isBlank()) {
            sql.append(" AND c.location LIKE ?");
            params.add("%" + location.trim() + "%");
        }
    }

    private void bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object p = params.get(i);
            int idx = i + 1;
            if (p instanceof String) ps.setString(idx, (String) p);
            else if (p instanceof Long) ps.setLong(idx, (Long) p);
            else if (p instanceof Integer) ps.setInt(idx, (Integer) p);
            else ps.setObject(idx, p);
        }
    }

    private String placeholders(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(i == 0 ? "?" : ",?");
        }
        return sb.toString();
    }

    private Campaign map(ResultSet rs) throws SQLException {
        Campaign c = new Campaign();
        c.setId(rs.getLong("id"));
        c.setOrgId(rs.getLong("org_id"));
        c.setOrgName(rs.getString("org_name"));
        c.setCategoryId(rs.getLong("category_id"));
        c.setCategoryName(rs.getString("category_name"));
        c.setTitle(rs.getString("title"));
        c.setDescription(rs.getString("description"));
        c.setBanner(rs.getString("banner"));
        c.setLocation(rs.getString("location"));
        c.setStartDate(rs.getTimestamp("start_date"));
        c.setEndDate(rs.getTimestamp("end_date"));
        c.setQuota(rs.getInt("quota"));
        c.setGoalAmount(rs.getBigDecimal("goal_amount"));
        c.setStatus(rs.getString("status"));
        c.setRejectReason(rs.getString("reject_reason"));
        c.setCreatedAt(rs.getTimestamp("created_at"));
        return c;
    }
}
