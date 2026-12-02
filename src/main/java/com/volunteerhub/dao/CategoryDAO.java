package com.volunteerhub.dao;

import com.volunteerhub.config.DBConnectionPool;
import com.volunteerhub.model.Category;
import com.volunteerhub.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** DAO chỉ làm CRUD thuần bằng PreparedStatement. KHÔNG chứa nghiệp vụ. */
public class CategoryDAO {

    public List<Category> findAll() {
        String sql = "SELECT id, name FROM categories ORDER BY name";
        List<Category> list = new ArrayList<>();
        try (Connection conn = DBConnectionPool.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(rs.getLong("id"), rs.getString("name")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được danh mục: " + e.getMessage(), e);
        }
        return list;
    }
}
