package com.volunteerhub.dao;

import com.volunteerhub.dto.CampaignStatRow;
import com.volunteerhub.dto.FinanceExportRow;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Truy vấn SQL thuần phục vụ thống kê M4 và xuất CSV. */
public class StatsDAO {
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter D_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public Map<String, Long> countCampaignsByStatus(Connection c, Long orgUserId) throws SQLException {
        String sql = "SELECT c.status, COUNT(*) AS cnt "
                + "FROM campaigns c JOIN organizations o ON o.id = c.org_id "
                + (orgUserId != null ? "WHERE o.user_id = ? " : "")
                + "GROUP BY c.status";
        Map<String, Long> map = new LinkedHashMap<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (orgUserId != null) ps.setLong(1, orgUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("status"), rs.getLong("cnt"));
                }
            }
        }
        return map;
    }

    public long countUsersByRole(Connection c, String role) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM users WHERE role = ?")) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    public long countVerifiedOrgs(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM organizations WHERE verified = 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    public BigDecimal sumConfirmedDonations(Connection c, Long orgUserId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(d.amount), 0) "
                + "FROM donations d JOIN campaigns c ON c.id = d.campaign_id JOIN organizations o ON o.id = c.org_id "
                + "WHERE d.status = 'CONFIRMED'"
                + (orgUserId != null ? " AND o.user_id = ?" : "");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (orgUserId != null) ps.setLong(1, orgUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBigDecimal(1) != null ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    public BigDecimal sumExpenses(Connection c, Long orgUserId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(e.amount), 0) "
                + "FROM expenses e JOIN campaigns c ON c.id = e.campaign_id JOIN organizations o ON o.id = c.org_id "
                + (orgUserId != null ? "WHERE o.user_id = ?" : "");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (orgUserId != null) ps.setLong(1, orgUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBigDecimal(1) != null ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    public Map<String, BigDecimal> monthlyConfirmedDonations(Connection c, Long orgUserId, Timestamp sinceUtc)
            throws SQLException {
        String sql = "SELECT DATE_FORMAT(DATE_ADD(d.confirmed_at, INTERVAL 7 HOUR), '%Y-%m') AS ym, "
                + "COALESCE(SUM(d.amount), 0) AS total "
                + "FROM donations d JOIN campaigns c ON c.id = d.campaign_id JOIN organizations o ON o.id = c.org_id "
                + "WHERE d.status = 'CONFIRMED' AND d.confirmed_at IS NOT NULL AND d.confirmed_at >= ? "
                + (orgUserId != null ? "AND o.user_id = ? " : "")
                + "GROUP BY ym ORDER BY ym";
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, sinceUtc);
            if (orgUserId != null) ps.setLong(2, orgUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("ym"), rs.getBigDecimal("total"));
                }
            }
        }
        return map;
    }

    public Map<String, BigDecimal> monthlyExpenses(Connection c, Long orgUserId, LocalDate sinceDate)
            throws SQLException {
        String sql = "SELECT DATE_FORMAT(e.spent_date, '%Y-%m') AS ym, COALESCE(SUM(e.amount), 0) AS total "
                + "FROM expenses e JOIN campaigns c ON c.id = e.campaign_id JOIN organizations o ON o.id = c.org_id "
                + "WHERE e.spent_date >= ? "
                + (orgUserId != null ? "AND o.user_id = ? " : "")
                + "GROUP BY ym ORDER BY ym";
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(sinceDate));
            if (orgUserId != null) ps.setLong(2, orgUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("ym"), rs.getBigDecimal("total"));
                }
            }
        }
        return map;
    }

    public List<CampaignStatRow> campaignStats(Connection c, Long orgUserId) throws SQLException {
        String sql = "SELECT c.id, c.title, o.org_name, c.status, c.quota, c.goal_amount, "
                + "(SELECT COUNT(*) FROM registrations r WHERE r.campaign_id = c.id AND r.status = 'APPROVED') AS approved_cnt, "
                + "(SELECT COUNT(*) FROM registrations r WHERE r.campaign_id = c.id AND r.status = 'APPROVED' AND r.attended = 1) AS attended_cnt, "
                + "(SELECT COALESCE(SUM(d.amount), 0) FROM donations d WHERE d.campaign_id = c.id AND d.status = 'CONFIRMED') AS total_confirmed, "
                + "(SELECT COALESCE(SUM(e.amount), 0) FROM expenses e WHERE e.campaign_id = c.id) AS total_expense "
                + "FROM campaigns c JOIN organizations o ON o.id = c.org_id "
                + (orgUserId != null ? "WHERE o.user_id = ? " : "")
                + "ORDER BY c.id DESC";
        List<CampaignStatRow> rows = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (orgUserId != null) ps.setLong(1, orgUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new CampaignStatRow(
                            rs.getLong("id"),
                            rs.getString("title"),
                            rs.getString("org_name"),
                            rs.getString("status"),
                            rs.getInt("quota"),
                            rs.getInt("approved_cnt"),
                            rs.getInt("attended_cnt"),
                            rs.getBigDecimal("goal_amount"),
                            rs.getBigDecimal("total_confirmed"),
                            rs.getBigDecimal("total_expense")));
                }
            }
        }
        return rows;
    }

    public List<FinanceExportRow> findFinanceExportRows(Connection c, Long orgUserId, long campaignId)
            throws SQLException {
        List<FinanceExportRow> rows = new ArrayList<>();

        String donationSql = "SELECT d.id, c.title AS campaign_title, d.donor_name, d.is_anonymous, "
                + "d.amount, d.status, d.confirmed_at, d.created_at "
                + "FROM donations d JOIN campaigns c ON c.id = d.campaign_id JOIN organizations o ON o.id = c.org_id "
                + "WHERE 1=1"
                + (orgUserId != null ? " AND o.user_id = ?" : "")
                + (campaignId > 0 ? " AND d.campaign_id = ?" : "")
                + " ORDER BY d.id DESC";
        try (PreparedStatement ps = c.prepareStatement(donationSql)) {
            int i = 1;
            if (orgUserId != null) ps.setLong(i++, orgUserId);
            if (campaignId > 0) ps.setLong(i, campaignId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("confirmed_at");
                    if (ts == null) ts = rs.getTimestamp("created_at");
                    String timeStr = ts == null ? "" : ts.toInstant().atZone(VN_ZONE).toLocalDateTime().format(DT_FMT);
                    String donor = rs.getString("donor_name");
                    if (rs.getBoolean("is_anonymous")) {
                        donor = (donor == null ? "" : donor) + " (ẩn danh công khai)";
                    }
                    rows.add(new FinanceExportRow(
                            "THU",
                            rs.getLong("id"),
                            rs.getString("campaign_title"),
                            donor,
                            rs.getBigDecimal("amount"),
                            rs.getString("status"),
                            timeStr));
                }
            }
        }

        String expenseSql = "SELECT e.id, c.title AS campaign_title, e.title, e.amount, e.spent_date "
                + "FROM expenses e JOIN campaigns c ON c.id = e.campaign_id JOIN organizations o ON o.id = c.org_id "
                + "WHERE 1=1"
                + (orgUserId != null ? " AND o.user_id = ?" : "")
                + (campaignId > 0 ? " AND e.campaign_id = ?" : "")
                + " ORDER BY e.spent_date DESC, e.id DESC";
        try (PreparedStatement ps = c.prepareStatement(expenseSql)) {
            int i = 1;
            if (orgUserId != null) ps.setLong(i++, orgUserId);
            if (campaignId > 0) ps.setLong(i, campaignId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date d = rs.getDate("spent_date");
                    String dateStr = d == null ? "" : d.toLocalDate().format(D_FMT);
                    rows.add(new FinanceExportRow(
                            "CHI",
                            rs.getLong("id"),
                            rs.getString("campaign_title"),
                            rs.getString("title"),
                            rs.getBigDecimal("amount"),
                            "SPENT",
                            dateStr));
                }
            }
        }
        return rows;
    }
}
