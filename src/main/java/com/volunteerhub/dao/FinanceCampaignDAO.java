package com.volunteerhub.dao;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.FinanceCampaign;
import java.sql.*;
import java.util.*;

/** Chỉ đọc chiến dịch cho M3, không sửa DAO của thành viên B. */
public class FinanceCampaignDAO {
    private static final String SELECT = "SELECT c.id,c.title,c.status,c.goal_amount,o.user_id AS owner_id FROM campaigns c JOIN organizations o ON o.id=c.org_id ";
    public FinanceCampaign find(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE c.id=?")) {
            ps.setLong(1,id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }
    public List<FinanceCampaign> listPublicAccepting(Connection c) throws SQLException {
        List<FinanceCampaign> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE c.status IN ('APPROVED','ONGOING') ORDER BY c.id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        }
        return result;
    }
    public List<FinanceCampaign> listPublicAll(Connection c) throws SQLException {
        List<FinanceCampaign> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE c.status IN ('APPROVED','ONGOING','COMPLETED') ORDER BY c.id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        }
        return result;
    }
    public List<FinanceCampaign> list(Connection c, SessionUser user, boolean manage) throws SQLException {
        String where = manage ? ("ADMIN".equals(user.getRole()) ? "" : "WHERE o.user_id=? ")
                : "WHERE c.status IN ('APPROVED','ONGOING') ";
        List<FinanceCampaign> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + where + "ORDER BY c.id DESC")) {
            if (manage && !"ADMIN".equals(user.getRole())) ps.setLong(1,user.getId());
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) result.add(map(rs)); }
        }
        return result;
    }
    private FinanceCampaign map(ResultSet rs) throws SQLException {
        FinanceCampaign value = new FinanceCampaign();
        value.setId(rs.getLong("id")); value.setTitle(rs.getString("title"));
        value.setOwnerId(rs.getLong("owner_id")); value.setStatus(rs.getString("status"));
        value.setGoalAmount(rs.getBigDecimal("goal_amount"));
        return value;
    }
}
