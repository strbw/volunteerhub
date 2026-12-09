package com.volunteerhub.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

public class AuditDAO {
    public void insert(Connection c, long userId, String action, String targetType, long targetId, String detail)
            throws SQLException {
        insert(c, Long.valueOf(userId), action, targetType, targetId, detail);
    }

    /** Cho phép userId = null với thao tác của khách chưa đăng nhập (vd: quyên góp công khai). */
    public void insert(Connection c, Long userId, String action, String targetType, long targetId, String detail)
            throws SQLException {
        String sql = "INSERT INTO audit_logs (user_id, action, target_type, target_id, detail) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId == null) {
                ps.setNull(1, Types.BIGINT);
            } else {
                ps.setLong(1, userId);
            }
            ps.setString(2, action);
            ps.setString(3, targetType);
            ps.setLong(4, targetId);
            ps.setString(5, detail);
            ps.executeUpdate();
        }
    }
}
