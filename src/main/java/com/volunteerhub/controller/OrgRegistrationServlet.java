package com.volunteerhub.controller;

import com.volunteerhub.dto.OwnCampaign;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.CampaignLifecycleService;
import com.volunteerhub.service.RegistrationService;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.Labels;

import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/** Tổ chức: tuyển tình nguyện viên (duyệt/từ chối/điểm danh) và đưa chiến dịch qua ONGOING/COMPLETED. */
@WebServlet({"/org/registrations", "/org/registrations/approve", "/org/registrations/reject",
        "/org/attendance", "/org/campaigns/start", "/org/campaigns/complete"})
public class OrgRegistrationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final RegistrationService regService;
    private final CampaignLifecycleService lifecycle;

    public OrgRegistrationServlet() {
        this(new RegistrationService(), new CampaignLifecycleService());
    }

    OrgRegistrationServlet(RegistrationService regService, CampaignLifecycleService lifecycle) {
        this.regService = regService;
        this.lifecycle = lifecycle;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!"/org/registrations".equals(req.getServletPath())) {
            resp.sendRedirect(req.getContextPath() + "/org/registrations");
            return;
        }
        SessionUser me = (SessionUser) req.getSession().getAttribute("currentUser");
        try {
            List<OwnCampaign> own = regService.ownCampaigns(me);
            req.setAttribute("campaigns", own);
            String cid = req.getParameter("campaignId");
            if (cid != null && !cid.isEmpty()) {
                try {
                    long id = Long.parseLong(cid);
                    req.setAttribute("rows", regService.listForCampaign(me, id));
                    for (OwnCampaign o : own) if (o.getId() == id) req.setAttribute("selected", o);
                } catch (NumberFormatException e) {
                    req.setAttribute("error", "Mã chiến dịch không hợp lệ.");
                }
            }
            req.setAttribute("regVn", Labels.REGISTRATION);
            req.setAttribute("campVn", Labels.CAMPAIGN);
            req.getRequestDispatcher("/WEB-INF/views/org/registrations.jsp").forward(req, resp);
        } catch (SecurityException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession();
        SessionUser me = (SessionUser) session.getAttribute("currentUser");
        String ctx = req.getContextPath();
        String path = req.getServletPath();
        String back = ctx + "/org/registrations";
        try {
            String campaignId = req.getParameter("campaignId");
            if (campaignId != null && !campaignId.isEmpty()) back += "?campaignId=" + Long.parseLong(campaignId);
            switch (path) {
                case "/org/registrations/approve":
                    regService.approve(me, Long.parseLong(req.getParameter("id")));
                    session.setAttribute("flash", "Đã duyệt đăng ký.");
                    break;
                case "/org/registrations/reject":
                    regService.reject(me, Long.parseLong(req.getParameter("id")));
                    session.setAttribute("flash", "Đã từ chối đăng ký.");
                    break;
                case "/org/attendance":
                    regService.markAttendance(me, Long.parseLong(req.getParameter("id")), "1".equals(req.getParameter("attended")));
                    session.setAttribute("flash", "Đã cập nhật điểm danh.");
                    break;
                case "/org/campaigns/start":
                    lifecycle.start(me, Long.parseLong(req.getParameter("campaignId")));
                    session.setAttribute("flash", "Chiến dịch đã bắt đầu.");
                    break;
                default: // /org/campaigns/complete
                    lifecycle.complete(me, Long.parseLong(req.getParameter("campaignId")));
                    session.setAttribute("flash", "Chiến dịch đã hoàn thành.");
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
