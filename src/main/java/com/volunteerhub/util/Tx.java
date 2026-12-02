package com.volunteerhub.util;

import com.volunteerhub.config.DBConnectionPool;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Giúp Service điều khiển TRANSACTION (đúng Mô hình 3: logic nằm ở máy trạm).
 * Ví dụ xác nhận quyên góp + ghi audit trong cùng một giao dịch:
 *
 *   Tx.run(conn -> {
 *       donationDao.updateStatus(conn, id, "CONFIRMED");
 *       auditDao.insert(conn, ...);
 *       return null;
 *   });
 *
 * Lỗi giữa chừng -> rollback toàn bộ. DAO nhận Connection làm tham số đầu tiên.
 */
public final class Tx {

    @FunctionalInterface
    public interface Work<T> {
        T run(Connection conn) throws SQLException;
    }

    private Tx() { }

    public static <T> T run(Work<T> work) {
        try (Connection conn = DBConnectionPool.getConnection()) {
            boolean oldAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(oldAutoCommit);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lỗi giao dịch CSDL: " + e.getMessage(), e);
        }
    }
}
