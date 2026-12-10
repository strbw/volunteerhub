package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.AdminUserService;
import com.volunteerhub.util.BusinessException;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/admin/users")
public class AdminUserServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AdminUserService service = new AdminUserService();

    private SessionUser actor(HttpServletRequest req) {
        return (SessionUser) req.getSession().getAttribute("currentUser");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("users", service.listUsers(actor(req)));
        req.getRequestDispatcher("/WEB-INF/views/admin/users.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            long id = Long.parseLong(req.getParameter("id"));
            service.changeStatus(actor(req), id, req.getParameter("action"));
            req.getSession().setAttribute("flash", "Đã cập nhật tài khoản.");
        } catch (BusinessException e) {
            req.getSession().setAttribute("flashError", e.getMessage());
        } catch (NumberFormatException e) {
            req.getSession().setAttribute("flashError", "Dữ liệu không hợp lệ.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/users");
    }
}
