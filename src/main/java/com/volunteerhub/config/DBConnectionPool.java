package com.volunteerhub.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;

/**
 * Cổng DUY NHẤT để lấy kết nối tới Data Server (MySQL/TiDB đặt từ xa).
 * Đây chính là "NETWORK" trong Mô hình 3: Tomcat (workstation) nói chuyện
 * với DB Server qua JDBC + SSL. Toàn bộ DAO phải gọi getConnection() ở đây.
 */
public final class DBConnectionPool {

    private static volatile HikariDataSource dataSource;

    private DBConnectionPool() { }

    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    public static DataSource getDataSource() {
        HikariDataSource ds = dataSource;
        if (ds == null) {
            synchronized (DBConnectionPool.class) {
                ds = dataSource;
                if (ds == null) {
                    ds = create();
                    dataSource = ds;
                }
            }
        }
        return ds;
    }

    private static HikariDataSource create() {
        String host = AppConfig.get("DB_HOST", "localhost");
        String port = AppConfig.get("DB_PORT", "3306");
        String name = AppConfig.get("DB_NAME", "volunteerhub");
        String user = AppConfig.get("DB_USER", "root");
        String pass = AppConfig.get("DB_PASSWORD", "");
        boolean useSsl = AppConfig.getBool("DB_USE_SSL", false);
        String sslMode = AppConfig.get("DB_SSL_MODE", useSsl ? "REQUIRED" : "DISABLED");
        int poolSize = Math.max(1, Math.min(20, AppConfig.getInt("DB_POOL_SIZE", 5)));
        int leakMs = Math.max(0, AppConfig.getInt("DB_LEAK_DETECTION_MS", 0));

        // DB lưu giờ UTC; khi hiển thị ra JSP thì đổi sang Asia/Ho_Chi_Minh.
        String url = "jdbc:mysql://" + host + ":" + port + "/" + name
                + "?sslMode=" + sslMode
                + "&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"
                + "&characterEncoding=UTF-8"
                + "&allowPublicKeyRetrieval=true";

        HikariConfig cfg = new HikariConfig();
        cfg.setPoolName("VolunteerHubPool");
        cfg.setDriverClassName("com.mysql.cj.jdbc.Driver");
        cfg.setJdbcUrl(url);
        cfg.setUsername(user);
        cfg.setPassword(pass);
        cfg.setMaximumPoolSize(poolSize);
        cfg.setMinimumIdle(1);
        cfg.setConnectionTimeout(10_000);   // DB ở xa: chờ tối đa 10 giây
        cfg.setValidationTimeout(5_000);
        cfg.setKeepaliveTime(120_000);      // giữ kết nối sống, tránh cloud tự ngắt
        cfg.setMaxLifetime(1_500_000);      // 25 phút, ngắn hơn timeout của cloud
        if (leakMs > 0) {
            cfg.setLeakDetectionThreshold(leakMs);
        }
        cfg.addDataSourceProperty("cachePrepStmts", "true");
        cfg.addDataSourceProperty("prepStmtCacheSize", "100");
        cfg.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

        System.out.println("[VolunteerHub] Cấu hình đọc từ: " + AppConfig.loadedFrom());
        System.out.println("[VolunteerHub] Kết nối DB từ xa: " + host + ":" + port + "/" + name
                + " (user=" + user + ", sslMode=" + sslMode + ", pool=" + poolSize + ")");
        return new HikariDataSource(cfg);
    }

    /** Gọi khi Tomcat tắt ứng dụng (xem AppContextListener). */
    public static synchronized void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }
}
