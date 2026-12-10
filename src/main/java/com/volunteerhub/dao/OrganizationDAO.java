package com.volunteerhub.dao;

import com.volunteerhub.config.DBConnectionPool;
import com.volunteerhub.model.Organization;
import com.volunteerhub.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class OrganizationDAO {
    public void insert(Connection c, long userId, String orgName) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO organizations (user_id, org_name, verified) VALUES (?,?,0)")) {
            ps.setLong(1, userId);
            ps.setString(2, orgName);
            ps.executeUpdate();
        }
    }

    public void setVerified(Connection c, long userId, boolean verified) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE organizations SET verified = ? WHERE user_id = ?")) {
            ps.setBoolean(1, verified);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    public Long findUserIdByOrgId(Connection c, long orgId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT user_id FROM organizations WHERE id = ?")) {
            ps.setLong(1, orgId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Long.valueOf(rs.getLong(1)) : null;
            }
        }
    }

    public Organization findByUserId(long userId) {
        String sql = "SELECT id, user_id, org_name, description, address, license_file, verified "
                + "FROM organizations WHERE user_id = ?";
        try (Connection conn = DBConnectionPool.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Organization o = new Organization();
                o.setId(rs.getLong("id"));
                o.setUserId(rs.getLong("user_id"));
                o.setOrgName(rs.getString("org_name"));
                o.setDescription(rs.getString("description"));
                o.setAddress(rs.getString("address"));
                o.setLicenseFile(rs.getString("license_file"));
                o.setVerified(rs.getBoolean("verified"));
                return o;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được thông tin tổ chức: " + e.getMessage(), e);
        }
    }
}
