package com.volunteerhub.listener;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import com.volunteerhub.config.DBConnectionPool;

import java.sql.Driver;
import java.sql.DriverManager;
import java.util.Enumeration;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

/** Mở pool khi ứng dụng khởi động, đóng sạch khi Tomcat tắt/redeploy (tránh rò rỉ bộ nhớ). */
@WebListener
public class AppContextListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            DBConnectionPool.getDataSource();
            sce.getServletContext().log("VolunteerHub: đã mở pool kết nối DB");
        } catch (Exception e) {
            // Không làm sập app: trang lỗi sẽ báo khi người dùng truy cập.
            sce.getServletContext().log("VolunteerHub: KHÔNG kết nối được DB lúc khởi động", e);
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
