package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.CampaignService;
import com.volunteerhub.util.BusinessException;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Duyệt hoặc từ chối chiến dịch cho quản trị viên. */
@WebServlet({"/admin/campaigns", "/admin/campaigns/approve", "/admin/campaigns/reject"})
public class AdminCampaignServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final CampaignService service = new CampaignService();

    private SessionUser actor(HttpServletRequest req) {
        return (SessionUser) req.getSession().getAttribute("currentUser");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            String status = req.getParameter("status");
            req.setAttribute("campaigns", service.listForAdmin(actor(req), status));
            req.setAttribute("statusFilter", status == null ? "" : status.trim());
            req.getRequestDispatcher("/WEB-INF/views/admin/campaigns.jsp").forward(req, resp);
        } catch (SecurityException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = actor(req);
        String ctx = req.getContextPath();
        try {
            long id = Long.parseLong(req.getParameter("id"));
            switch (req.getServletPath()) {
                case "/admin/campaigns/approve":
                    service.approve(user, id);
                    req.getSession().setAttribute("flash", "Đã duyệt chiến dịch #" + id + ".");
                    break;
                case "/admin/campaigns/reject":
                    service.reject(user, id, req.getParameter("reason"));
                    req.getSession().setAttribute("flash", "Đã từ chối chiến dịch #" + id + ".");
                    break;
                default:
                    req.getSession().setAttribute("flashError", "Hành động không hợp lệ.");
            }
        } catch (SecurityException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        } catch (BusinessException e) {
            req.getSession().setAttribute("flashError", e.getMessage());
        } catch (NumberFormatException | NullPointerException e) {
            req.getSession().setAttribute("flashError", "Mã chiến dịch không hợp lệ.");
        }
        resp.sendRedirect(ctx + "/admin/campaigns");
    }
}
