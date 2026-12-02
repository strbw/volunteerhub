package com.volunteerhub.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class AuditDAO {
    public void insert(Connection c, long userId, String action, String targetType, long targetId, String detail)
            throws SQLException {
        String sql = "INSERT INTO audit_logs (user_id, action, target_type, target_id, detail) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, action);
            ps.setString(3, targetType);
            ps.setLong(4, targetId);
            ps.setString(5, detail);
            ps.executeUpdate();
        }
    }
}
