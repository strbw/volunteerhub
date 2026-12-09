package com.volunteerhub.dao;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dto.SessionUser;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AuditDAOTest {

    private static class RecordedStatement {
        final Map<Integer, Object> setLongs = new HashMap<>();
        final Map<Integer, Integer> setNulls = new HashMap<>();
        final Map<Integer, String> setStrings = new HashMap<>();
        boolean executed;
    }

    private static Connection mockConnection(RecordedStatement rec) {
        PreparedStatement ps = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[] { PreparedStatement.class },
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setLong":
                            rec.setLongs.put((Integer) args[0], args[1]);
                            return null;
                        case "setNull":
                            rec.setNulls.put((Integer) args[0], (Integer) args[1]);
                            return null;
                        case "setString":
                            rec.setStrings.put((Integer) args[0], (String) args[1]);
                            return null;
                        case "executeUpdate":
                            rec.executed = true;
                            return 1;
                        case "close":
                            return null;
                        default:
                            return null;
                    }
                });

        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class },
                (proxy, method, args) -> {
                    if ("prepareStatement".equals(method.getName())) {
                        return ps;
                    }
                    return null;
                });
    }

    @Test
    void insert_nullUserId_setsSqlNullAndExecutes() throws SQLException {
        AuditDAO dao = new AuditDAO();
        RecordedStatement rec = new RecordedStatement();
        Connection conn = mockConnection(rec);

        SessionUser guest = null;
        assertDoesNotThrow(() -> dao.insert(
                conn,
                guest == null ? null : guest.getId(),
                "DONATION_CREATE",
                "DONATION",
                99L,
                "campaign=2; amount=100000"));

        assertTrue(rec.executed);
        assertEquals(Types.BIGINT, rec.setNulls.get(1));
        assertFalse(rec.setLongs.containsKey(1));
        assertEquals("DONATION_CREATE", rec.setStrings.get(2));
        assertEquals("DONATION", rec.setStrings.get(3));
        assertEquals(99L, rec.setLongs.get(4));
        assertEquals("campaign=2; amount=100000", rec.setStrings.get(5));
    }

    @Test
    void insert_primitiveUserId_setsLongAndExecutes() throws SQLException {
        AuditDAO dao = new AuditDAO();
        RecordedStatement rec = new RecordedStatement();
        Connection conn = mockConnection(rec);

        dao.insert(conn, 42L, "CAMPAIGN_CREATE", "CAMPAIGN", 7L, "test");

        assertTrue(rec.executed);
        assertEquals(42L, rec.setLongs.get(1));
        assertFalse(rec.setNulls.containsKey(1));
        assertEquals(7L, rec.setLongs.get(4));
    }
}

