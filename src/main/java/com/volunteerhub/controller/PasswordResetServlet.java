package com.volunteerhub.controller;

import com.volunteerhub.config.AppConfig;
import com.volunteerhub.service.AccountService;
import com.volunteerhub.util.BusinessException;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Quên mật khẩu: /auth/forgot (nhập email) -> email chứa link -> /auth/reset?token=... (đặt mật khẩu mới). */
@WebServlet({"/auth/forgot", "/auth/reset"})
public class PasswordResetServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AccountService service = new AccountService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("/auth/forgot".equals(req.getServletPath())) {
            req.getRequestDispatcher("/WEB-INF/views/auth/forgot.jsp").forward(req, resp);
            return;
        }
        String token = req.getParameter("token");
        try {
            service.validateResetToken(token);
            req.setAttribute("token", token);
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
        }
        req.getRequestDispatcher("/WEB-INF/views/auth/reset.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("/auth/forgot".equals(req.getServletPath())) {
            service.requestPasswordReset(req.getParameter("email"), baseUrl(req));
            req.getSession().setAttribute("flash",
                    "Nếu email tồn tại trong hệ thống, chúng tôi đã gửi hướng dẫn đặt lại mật khẩu.");
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }
        String token = req.getParameter("token");
        try {
            service.validateResetToken(token);
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());          // token sai/hết hạn: không hiện form
            req.getRequestDispatcher("/WEB-INF/views/auth/reset.jsp").forward(req, resp);
            return;
        }
        try {
            service.resetPassword(token, req.getParameter("password"), req.getParameter("confirm"));
            req.getSession().setAttribute("flash", "Đã đặt lại mật khẩu. Mời bạn đăng nhập.");
            resp.sendRedirect(req.getContextPath() + "/auth/login");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("token", token);                   // lỗi mật khẩu: hiện lại form
            req.getRequestDispatcher("/WEB-INF/views/auth/reset.jsp").forward(req, resp);
        }
    }

    private String baseUrl(HttpServletRequest req) {
        String cfg = AppConfig.get("APP_BASE_URL", "");
        if (!cfg.isEmpty()) return cfg.endsWith("/") ? cfg.substring(0, cfg.length() - 1) : cfg;
        return req.getScheme() + "://" + req.getServerName() + ":" + req.getServerPort() + req.getContextPath();
    }
}
