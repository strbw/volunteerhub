package com.volunteerhub.controller;

import com.volunteerhub.config.DBConnectionPool;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * /health          -> kiểm tra ứng dụng sống
 * /health?db=1     -> kiểm tra thêm kết nối tới DB Server từ xa và đo độ trễ
 */
@WebServlet("/health")
public class HealthServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/plain;charset=UTF-8");
        StringBuilder out = new StringBuilder("VolunteerHub OK\n");

        if (req.getParameter("db") != null) {
            long start = System.nanoTime();
            try (Connection conn = DBConnectionPool.getConnection();
                 PreparedStatement ps = conn.prepareStatement("SELECT 1");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                long ms = (System.nanoTime() - start) / 1_000_000;
                out.append("DB OK (").append(ms).append(" ms)\n");
            } catch (Exception e) {
                getServletContext().log("Health check DB lỗi", e);
                resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                out.append("DB LOI: ").append(e.getMessage()).append('\n');
            }
        }
        resp.getWriter().write(out.toString());
    }
}
