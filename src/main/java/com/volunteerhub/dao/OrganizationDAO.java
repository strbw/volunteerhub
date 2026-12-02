package com.volunteerhub.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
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
}
