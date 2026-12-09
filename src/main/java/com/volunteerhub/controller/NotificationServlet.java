package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.NotificationService;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Xem và đánh dấu đã đọc thông báo cho người dùng đã đăng nhập (/account/notifications). */
@WebServlet({"/account/notifications", "/account/notifications/read", "/account/notifications/read-all"})
public class NotificationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final NotificationService service = new NotificationService();

    private SessionUser me(HttpServletRequest req) {
        return (SessionUser) req.getSession().getAttribute("currentUser");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("notifications", service.list(me(req)));
        req.getRequestDispatcher("/WEB-INF/views/account/notifications.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = me(req);
        String ctx = req.getContextPath();
        String path = req.getServletPath();
        if ("/account/notifications/read-all".equals(path)) {
            service.markAllRead(user);
            req.getSession().setAttribute("flash", "Đã đánh dấu tất cả thông báo là đã đọc.");
            resp.sendRedirect(ctx + "/account/notifications");
            return;
        }
        if ("/account/notifications/read".equals(path)) {
            try {
                long id = Long.parseLong(req.getParameter("id"));
                String target = service.markReadAndGetLink(user, id);
                if ("1".equals(req.getParameter("go")) && target != null) {
                    resp.sendRedirect(ctx + target);
                    return;
                }
            } catch (NumberFormatException ignored) {
                req.getSession().setAttribute("flashError", "Mã thông báo không hợp lệ.");
            }
        }
        resp.sendRedirect(ctx + "/account/notifications");
    }
}
