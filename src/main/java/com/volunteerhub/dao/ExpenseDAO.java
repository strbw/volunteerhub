package com.volunteerhub.dao;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.Expense;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public class ExpenseDAO {
    public Expense find(Connection c, long id, boolean lock) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM expenses WHERE id=?" + (lock ? " FOR UPDATE" : ""))) {
            ps.setLong(1,id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }
    public List<Expense> findByCampaign(Connection c, long campaignId) throws SQLException {
        String sql = "SELECT * FROM expenses WHERE campaign_id=? ORDER BY spent_date DESC, id DESC";
        List<Expense> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, campaignId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) result.add(map(rs)); }
        }
        return result;
    }
    public BigDecimal sumByCampaign(Connection c, long campaignId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE campaign_id=?")) {
            ps.setLong(1, campaignId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBigDecimal(1) != null ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }
    public List<Expense> list(Connection c, SessionUser user, long campaignId) throws SQLException {
        String sql = "SELECT e.*,c.title AS campaign_title FROM expenses e JOIN campaigns c ON c.id=e.campaign_id JOIN organizations o ON o.id=c.org_id WHERE 1=1";
        if (!"ADMIN".equals(user.getRole())) sql += " AND o.user_id=?";
        if (campaignId > 0) sql += " AND e.campaign_id=?";
        List<Expense> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql + " ORDER BY e.spent_date DESC,e.id DESC")) {
            int i=1;
            if (!"ADMIN".equals(user.getRole())) ps.setLong(i++,user.getId());
            if (campaignId > 0) ps.setLong(i,campaignId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) { Expense e=map(rs); e.setCampaignTitle(rs.getString("campaign_title")); result.add(e); } }
        }
        return result;
    }
    public long insert(Connection c, Expense e) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO expenses(campaign_id,title,amount,spent_date,proof_image,created_by) VALUES(?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1,e.getCampaignId()); ps.setString(2,e.getTitle()); ps.setBigDecimal(3,e.getAmount());
            ps.setDate(4,java.sql.Date.valueOf(e.getSpentDate())); ps.setString(5,e.getProofImage()); ps.setLong(6,e.getCreatedBy());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) return rs.getLong(1); }
            throw new SQLException("Không lấy được mã khoản chi");
        }
    }
    public void update(Connection c, Expense e) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE expenses SET title=?,amount=?,spent_date=?,proof_image=? WHERE id=?")) {
            ps.setString(1,e.getTitle()); ps.setBigDecimal(2,e.getAmount()); ps.setDate(3,java.sql.Date.valueOf(e.getSpentDate()));
            ps.setString(4,e.getProofImage()); ps.setLong(5,e.getId()); ps.executeUpdate();
        }
    }
    public void delete(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM expenses WHERE id=?")) { ps.setLong(1,id); ps.executeUpdate(); }
    }
    private Expense map(ResultSet rs) throws SQLException {
        Expense e = new Expense(); e.setId(rs.getLong("id")); e.setCampaignId(rs.getLong("campaign_id"));
        e.setTitle(rs.getString("title")); e.setAmount(rs.getBigDecimal("amount")); e.setSpentDate(rs.getDate("spent_date").toLocalDate());
        e.setProofImage(rs.getString("proof_image")); e.setCreatedBy(rs.getLong("created_by")); return e;
    }
}
