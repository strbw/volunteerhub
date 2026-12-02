package com.volunteerhub.controller;

import com.volunteerhub.service.AuthService;
import com.volunteerhub.util.BusinessException;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/auth/register")
public class RegisterServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String role = req.getParameter("role");
        try {
            authService.register(req.getParameter("email"), req.getParameter("password"),
                    req.getParameter("confirm"), req.getParameter("fullName"), req.getParameter("phone"),
                    role, req.getParameter("orgName"));
            req.getSession().setAttribute("flash", "ORG".equals(role)
                    ? "Đăng ký thành công. Vui lòng chờ quản trị viên duyệt tổ chức."
                    : "Đăng ký thành công. Mời bạn đăng nhập.");
            resp.sendRedirect(req.getContextPath() + "/auth/login");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("email", req.getParameter("email"));
            req.setAttribute("fullName", req.getParameter("fullName"));
            req.setAttribute("phone", req.getParameter("phone"));
            req.setAttribute("orgName", req.getParameter("orgName"));
            req.setAttribute("role", role);
            req.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(req, resp);
        }
    }
}
