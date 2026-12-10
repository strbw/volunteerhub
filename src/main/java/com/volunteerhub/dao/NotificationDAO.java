package com.volunteerhub.dao;

import com.volunteerhub.config.DBConnectionPool;
import com.volunteerhub.model.Notification;
import com.volunteerhub.util.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    public void insert(Connection c, long userId, String content, String link) throws SQLException {
        String sql = "INSERT INTO notifications (user_id, content, link) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, content);
            if (link == null || link.isBlank()) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, link);
            }
            ps.executeUpdate();
        }
    }

    public List<Notification> findByUser(long userId, int limit) {
        String sql = "SELECT id, user_id, content, link, is_read, created_at "
                + "FROM notifications WHERE user_id = ? ORDER BY id DESC LIMIT ?";
        List<Notification> list = new ArrayList<>();
        try (Connection c = DBConnectionPool.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được danh sách thông báo.", e);
        }
        return list;
    }

    public int countUnread(long userId) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0";
        try (Connection c = DBConnectionPool.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đếm được thông báo chưa đọc.", e);
        }
    }

    public Notification findByIdForUser(long id, long userId) {
        String sql = "SELECT id, user_id, content, link, is_read, created_at "
                + "FROM notifications WHERE id = ? AND user_id = ?";
        try (Connection c = DBConnectionPool.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được thông báo.", e);
        }
    }

    public void markRead(long userId, long id) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE id = ? AND user_id = ?";
        try (Connection c = DBConnectionPool.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Không cập nhật được trạng thái thông báo.", e);
        }
    }

    public void markAllRead(long userId) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE user_id = ? AND is_read = 0";
        try (Connection c = DBConnectionPool.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Không cập nhật được trạng thái thông báo.", e);
        }
    }

    private Notification map(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setId(rs.getLong("id"));
        n.setUserId(rs.getLong("user_id"));
        n.setContent(rs.getString("content"));
        n.setLink(rs.getString("link"));
        n.setRead(rs.getBoolean("is_read"));
        n.setCreatedAt(rs.getTimestamp("created_at"));
        return n;
    }
}
