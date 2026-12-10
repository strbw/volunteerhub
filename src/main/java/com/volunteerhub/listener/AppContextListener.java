package com.volunteerhub.listener;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import com.volunteerhub.config.AppConfig;
import com.volunteerhub.config.DBConnectionPool;
import com.volunteerhub.util.FileUtil;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Driver;
import java.sql.DriverManager;
import java.util.Enumeration;
import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

/** Mở pool khi ứng dụng khởi động, cấu hình phiên/upload và đóng sạch khi Tomcat tắt. */
@WebListener
public class AppContextListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        try {
            int timeoutMin = AppConfig.getInt("SESSION_TIMEOUT_MIN", 30);
            if (timeoutMin > 0) {
                ctx.setSessionTimeout(timeoutMin);
            }
            ctx.getSessionCookieConfig().setHttpOnly(true);
            if (AppConfig.getBool("COOKIE_SECURE", false)) {
                ctx.getSessionCookieConfig().setSecure(true);
            }
        } catch (Exception e) {
            ctx.log("VolunteerHub: không áp dụng được cấu hình session/cookie động", e);
        }

        try {
            Path uploadDir = FileUtil.baseDir().toAbsolutePath().normalize();
            Files.createDirectories(uploadDir);
            ctx.log("VolunteerHub: thư mục upload = " + uploadDir);
        } catch (Exception e) {
            ctx.log("VolunteerHub: không tạo được thư mục UPLOAD_DIR", e);
        }

        try {
            DBConnectionPool.getDataSource();
            ctx.log("VolunteerHub: đã mở pool kết nối DB");
        } catch (Exception e) {
            // Không làm sập app: trang lỗi sẽ báo khi người dùng truy cập.
            ctx.log("VolunteerHub: KHÔNG kết nối được DB lúc khởi động", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        DBConnectionPool.shutdown();
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver d = drivers.nextElement();
            if (d.getClass().getClassLoader() == getClass().getClassLoader()) {
                try {
                    DriverManager.deregisterDriver(d);
                } catch (Exception ignored) {
                    // bỏ qua
                }
            }
        }
        AbandonedConnectionCleanupThread.uncheckedShutdown();
    }
}
