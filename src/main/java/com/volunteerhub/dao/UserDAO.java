package com.volunteerhub.dao;

import com.volunteerhub.config.DBConnectionPool;
import com.volunteerhub.model.User;
import com.volunteerhub.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** Chỉ SQL. Method nhận Connection = dùng được trong Tx của Service. */
public class UserDAO {
    private static final String COLS =
        "id, email, password_hash, full_name, phone, role, status, failed_login, locked_until, created_at, "
        + "avatar, reset_token, reset_expires";

    public User findByEmail(String email) {
        return findOne("SELECT " + COLS + " FROM users WHERE email = ?", email);
    }

    public User findById(long id) {
        return findOne("SELECT " + COLS + " FROM users WHERE id = ?", id);
    }

    public List<User> findAll() {
        List<User> list = new ArrayList<>();
        try (Connection c = DBConnectionPool.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM users ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được danh sách người dùng", e);
        }
        return list;
    }

    public long insert(Connection c, User u) throws SQLException {
        String sql = "INSERT INTO users (email, password_hash, full_name, phone, role, status) VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getEmail());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getFullName());
            ps.setString(4, u.getPhone());
            ps.setString(5, u.getRole());
            ps.setString(6, u.getStatus());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Không lấy được id người dùng mới");
    }

    public void setStatus(Connection c, long id, String status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET status = ? WHERE id = ?")) {
            ps.setString(1, status);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void updateLoginState(long id, int failed, Timestamp lockedUntil) {
        String sql = "UPDATE users SET failed_login = ?, locked_until = ? WHERE id = ?";
        try (Connection c = DBConnectionPool.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, failed);
            ps.setTimestamp(2, lockedUntil);
            ps.setLong(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Không cập nhật được trạng thái đăng nhập", e);
        }
    }

    public User findByResetToken(String tokenHash) {
        return findOne("SELECT " + COLS + " FROM users WHERE reset_token = ?", tokenHash);
    }

    public void setResetToken(long id, String tokenHash, Timestamp expires) {
        exec("UPDATE users SET reset_token = ?, reset_expires = ? WHERE id = ?", tokenHash, expires, id);
    }

    /** Đổi mật khẩu + xóa token đặt lại + mở khóa đăng nhập sai. */
    public void updatePassword(Connection c, long id, String passwordHash) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash = ?, reset_token = NULL, "
                + "reset_expires = NULL, failed_login = 0, locked_until = NULL WHERE id = ?")) {
            ps.setString(1, passwordHash);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void updateProfile(long id, String fullName, String phone) {
        exec("UPDATE users SET full_name = ?, phone = ? WHERE id = ?", fullName, phone, id);
    }

    public void updateAvatar(long id, String avatar) {
        exec("UPDATE users SET avatar = ? WHERE id = ?", avatar, id);
    }

    private void exec(String sql, Object... params) {
        try (Connection c = DBConnectionPool.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Lỗi cập nhật người dùng", e);
        }
    }

    private User findOne(String sql, Object param) {
        try (Connection c = DBConnectionPool.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được người dùng", e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFullName(rs.getString("full_name"));
        u.setPhone(rs.getString("phone"));
        u.setRole(rs.getString("role"));
        u.setStatus(rs.getString("status"));
        u.setFailedLogin(rs.getInt("failed_login"));
        u.setLockedUntil(rs.getTimestamp("locked_until"));
        u.setCreatedAt(rs.getTimestamp("created_at"));
        u.setAvatar(rs.getString("avatar"));
        u.setResetToken(rs.getString("reset_token"));
        u.setResetExpires(rs.getTimestamp("reset_expires"));
        return u;
    }
}
