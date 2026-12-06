package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.FinanceService;
import com.volunteerhub.util.*;
import java.io.*;
import javax.servlet.*;
import javax.servlet.annotation.*;
import javax.servlet.http.*;

@WebServlet({
    "/account/donations",
    "/admin/donations",
    "/admin/donations/confirm",
    "/admin/donations/reject",
    "/org/donations",
    "/org/donations/confirm",
    "/org/donations/reject"
})
@MultipartConfig(maxFileSize=5242880, maxRequestSize=6291456)
public class DonationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final FinanceService service = new FinanceService();
    private SessionUser user(HttpServletRequest req) { return (SessionUser) req.getSession().getAttribute("currentUser"); }
    private boolean manage(HttpServletRequest req) { return !req.getServletPath().startsWith("/account/"); }
    private String baseRoute(HttpServletRequest req) {
        String path = req.getServletPath();
        if (path.startsWith("/admin/")) return "/admin/donations";
        if (path.startsWith("/org/")) return "/org/donations";
        return "/account/donations";
    }
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try { show(req,resp); }
        catch (SecurityException e) { resp.sendError(403); }
        catch (BusinessException e) { resp.setStatus(400); req.setAttribute("error",e.getMessage()); view(req,resp); }
    }
    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        boolean manage = manage(req);
        req.setAttribute("manage",manage);
        req.setAttribute("campaigns",service.campaigns(user(req),manage));
        String raw = req.getParameter("campaignId");
        long campaignId = raw == null || raw.isBlank() ? 0 : FinanceValidation.id(raw);
        String status = req.getParameter("status");
        if (status == null) status = "";
        req.setAttribute("donations",service.donations(user(req),manage,campaignId,status));
        if (manage && campaignId > 0) {
            req.setAttribute("donationSummary", service.campaignSummary(campaignId));
        }
        req.setAttribute("campaignId",campaignId);
        req.setAttribute("status",status);
        view(req,resp);
    }
    private void view(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Chỉ truyền mã đã kiểm tra sang JSP, tránh ép kiểu dữ liệu không hợp lệ trong EL.
        long selectedCampaignId = 0;
        try { selectedCampaignId = FinanceValidation.id(req.getParameter("campaignId")); }
        catch (BusinessException ignored) { }
        req.setAttribute("selectedCampaignId",selectedCampaignId);
        req.getRequestDispatcher("/WEB-INF/views/finance/donations.jsp").forward(req,resp);
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            String path = req.getServletPath();
            String action = req.getParameter("action");
            if (manage(req)) {
                String decision;
                if (path.endsWith("/confirm")) {
                    decision = "CONFIRMED";
                } else if (path.endsWith("/reject")) {
                    decision = "REJECTED";
                } else if ("decide".equals(action)) {
                    decision = req.getParameter("decision");
                } else {
                    throw new BusinessException("Thao tác không hợp lệ.");
                }
                service.decide(user(req),FinanceValidation.id(req.getParameter("id")),decision);
                req.getSession().setAttribute("flash",
                    "CONFIRMED".equals(decision) ? "Đã xác nhận khoản quyên góp." : "Đã từ chối khoản quyên góp.");
                String backCampaign = req.getParameter("campaignId");
                String suffix = "";
                if (backCampaign != null && !backCampaign.isBlank()) {
                    try { suffix = "?campaignId=" + FinanceValidation.id(backCampaign); }
                    catch (BusinessException ignored) { }
                }
                resp.sendRedirect(req.getContextPath() + baseRoute(req) + suffix);
                return;
            } else {
                if (!"donate".equals(action)) throw new BusinessException("Thao tác không hợp lệ.");
                Part file = req.getContentType() != null && req.getContentType().toLowerCase(java.util.Locale.ROOT).startsWith("multipart/form-data") ? req.getPart("proof") : null;
                try (InputStream in = file == null || file.getSize() == 0 ? null : file.getInputStream()) {
                    service.donate(user(req),FinanceValidation.id(req.getParameter("campaignId")),req.getParameter("amount"),
                        req.getParameter("message"),"on".equals(req.getParameter("anonymous")),in);
                }
                req.getSession().setAttribute("flash","Đã ghi nhận quyên góp, đang chờ kiểm tra và xác nhận.");
            }
            resp.sendRedirect(req.getContextPath() + baseRoute(req));
        } catch (SecurityException e) { resp.sendError(403); }
        catch (BusinessException e) {
            resp.setStatus(400); req.setAttribute("error",e.getMessage());
            req.setAttribute("manage",manage(req));
            req.setAttribute("campaigns",service.campaigns(user(req),manage(req)));
            long filterCampaign = 0;
            try {
                String raw = req.getParameter("campaignId");
                if (raw != null && !raw.isBlank()) filterCampaign = FinanceValidation.id(raw);
            } catch (BusinessException ignored) { }
            req.setAttribute("campaignId", filterCampaign);
            req.setAttribute("status", "");
            req.setAttribute("donations",service.donations(user(req),manage(req), manage(req) ? filterCampaign : 0, ""));
            if (manage(req) && filterCampaign > 0) {
                req.setAttribute("donationSummary", service.campaignSummary(filterCampaign));
            }
            view(req,resp);
        } catch (IllegalStateException e) {
            resp.sendError(413,"Chứng từ vượt quá dung lượng cho phép.");
        }
    }
}
