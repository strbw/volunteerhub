package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.AccountService;
import com.volunteerhub.util.BusinessException;

import java.io.IOException;
import java.io.InputStream;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;

/** Hồ sơ cá nhân, đổi mật khẩu, ảnh đại diện. Mọi vai trò đã đăng nhập đều dùng được (/account/*). */
@WebServlet({"/account/profile", "/account/password", "/account/avatar"})
@MultipartConfig(maxFileSize = 2 * 1024 * 1024, maxRequestSize = 3 * 1024 * 1024)
public class AccountServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AccountService service = new AccountService();

    private SessionUser me(HttpServletRequest req) {
        return (SessionUser) req.getSession().getAttribute("currentUser");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (req.getServletPath()) {
            case "/account/password":
                req.getRequestDispatcher("/WEB-INF/views/account/password.jsp").forward(req, resp);
                break;
            case "/account/profile":
                req.setAttribute("profile", service.getProfile(me(req).getId()));
                req.getRequestDispatcher("/WEB-INF/views/account/profile.jsp").forward(req, resp);
                break;
            default:
                resp.sendRedirect(req.getContextPath() + "/account/profile");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession();
        SessionUser user = me(req);
        String ctx = req.getContextPath();
        switch (req.getServletPath()) {
            case "/account/password":
                try {
                    service.changePassword(user, req.getParameter("current"), req.getParameter("password"),
                            req.getParameter("confirm"));
                    session.setAttribute("flash", "Đã đổi mật khẩu.");
                    resp.sendRedirect(ctx + "/account/profile");
                } catch (BusinessException e) {
                    req.setAttribute("error", e.getMessage());
                    req.getRequestDispatcher("/WEB-INF/views/account/password.jsp").forward(req, resp);
                }
                return;
            case "/account/avatar":
                try {
                    Part part = req.getPart("avatar");
                    if (part == null || part.getSize() == 0) throw new BusinessException("Bạn chưa chọn ảnh.");
                    try (InputStream in = part.getInputStream()) {
                        service.changeAvatar(user.getId(), in);
                    }
                    session.setAttribute("flash", "Đã cập nhật ảnh đại diện.");
                } catch (BusinessException e) {
                    session.setAttribute("flashError", e.getMessage());
                } catch (IllegalStateException e) {
                    session.setAttribute("flashError", "Ảnh quá lớn (tối đa 2MB).");
                }
                break;
            default: // /account/profile
                try {
                    SessionUser updated = service.updateProfile(user, req.getParameter("fullName"), req.getParameter("phone"));
                    session.setAttribute("currentUser", updated);
                    session.setAttribute("flash", "Đã lưu hồ sơ.");
                } catch (BusinessException e) {
                    session.setAttribute("flashError", e.getMessage());
                }
        }
        resp.sendRedirect(ctx + "/account/profile");
    }
}
