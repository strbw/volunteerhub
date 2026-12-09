package com.volunteerhub.filter;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.NotificationService;
import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/** Nạp số thông báo chưa đọc vào request để layout hiển thị badge trên thanh điều hướng. */
public class NotificationFilter implements Filter {
    private final NotificationService notificationService = new NotificationService();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        if ("GET".equals(req.getMethod())) {
            String path = req.getRequestURI().substring(req.getContextPath().length());
            if (!path.startsWith("/assets/")
                    && !path.startsWith("/files/")
                    && !path.startsWith("/health")
                    && !path.startsWith("/account/finance/proof")
                    && !path.startsWith("/org/reports/")
                    && !path.startsWith("/admin/reports/")
                    && !path.startsWith("/report/")) {
                HttpSession session = req.getSession(false);
                SessionUser user = session == null ? null : (SessionUser) session.getAttribute("currentUser");
                if (user != null) {
                    try {
                        req.setAttribute("unreadNotificationCount", notificationService.countUnread(user));
                    } catch (RuntimeException ignored) {
                        // Tránh lỗi đếm badge làm gián đoạn tải trang chính.
                    }
                }
            }
        }
        chain.doFilter(request, response);
    }
}
