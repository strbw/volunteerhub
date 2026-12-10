package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.RegistrationService;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.Labels;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/** Tình nguyện viên: xem hoạt động của tôi, đăng ký, hủy. Quyền VOLUNTEER do AuthFilter chặn theo /volunteer/*. */
@WebServlet({"/volunteer/registrations", "/volunteer/register", "/volunteer/cancel"})
public class RegistrationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final RegistrationService service;

    public RegistrationServlet() {
        this(new RegistrationService());
    }

    RegistrationServlet(RegistrationService service) {
        this.service = service;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!"/volunteer/registrations".equals(req.getServletPath())) {
            resp.sendRedirect(req.getContextPath() + "/volunteer/registrations");
            return;
        }
        SessionUser me = (SessionUser) req.getSession().getAttribute("currentUser");
        try {
            req.setAttribute("rows", service.listMine(me));
            req.setAttribute("regVn", Labels.REGISTRATION);
            req.setAttribute("campVn", Labels.CAMPAIGN);
            req.getRequestDispatcher("/WEB-INF/views/volunteer/registrations.jsp").forward(req, resp);
        } catch (SecurityException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession();
        SessionUser me = (SessionUser) session.getAttribute("currentUser");
        String ctx = req.getContextPath();
        String back = ctx + "/volunteer/registrations";
        try {
            if ("/volunteer/register".equals(req.getServletPath())) {
                long campaignId = Long.parseLong(req.getParameter("campaignId"));
                back = ctx + "/campaigns/detail?id=" + campaignId;          // lỗi thì quay lại đúng trang chiến dịch
                service.register(me, campaignId);
                session.setAttribute("flash", "Đã gửi đăng ký. Vui lòng chờ tổ chức duyệt.");
                back = ctx + "/volunteer/registrations";
            } else {
                service.cancel(me, Long.parseLong(req.getParameter("id")));
                session.setAttribute("flash", "Đã hủy đăng ký.");
            }
        } catch (SecurityException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        } catch (BusinessException e) {
            session.setAttribute("flashError", e.getMessage());
        } catch (NumberFormatException e) {
            session.setAttribute("flashError", "Dữ liệu không hợp lệ.");
        }
        resp.sendRedirect(back);
    }
}
