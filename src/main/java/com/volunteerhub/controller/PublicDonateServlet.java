package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.FinanceCampaign;
import com.volunteerhub.service.FinanceService;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.FinanceValidation;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;

/** Trang quyên góp công khai (/donate): hỗ trợ cả khách chưa đăng nhập và người đã đăng nhập. */
@WebServlet("/donate")
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 6 * 1024 * 1024)
public class PublicDonateServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final FinanceService service = new FinanceService();

    private SessionUser currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (SessionUser) session.getAttribute("currentUser");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("acceptingCampaigns", service.publicAcceptingCampaigns());
        String rawId = req.getParameter("campaignId");
        if (rawId != null && !rawId.isBlank()) {
            long campaignId;
            try {
                campaignId = FinanceValidation.id(rawId);
            } catch (BusinessException e) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            FinanceCampaign campaign = service.publicCampaign(campaignId);
            if (campaign == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            loadCampaignViewData(req, campaign);
        }
        req.getRequestDispatcher("/WEB-INF/views/public/donate.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long campaignId = 0;
        try {
            campaignId = FinanceValidation.id(req.getParameter("campaignId"));
            boolean multipart = req.getContentType() != null
                    && req.getContentType().toLowerCase(Locale.ROOT).startsWith("multipart/form-data");
            Part file = multipart ? req.getPart("proof") : null;
            try (InputStream in = (file == null || file.getSize() == 0) ? null : file.getInputStream()) {
                service.donate(
                        currentUser(req),
                        req.getParameter("donorName"),
                        campaignId,
                        req.getParameter("amount"),
                        req.getParameter("message"),
                        "on".equals(req.getParameter("anonymous")),
                        in);
            }
            req.getSession(true).setAttribute("flash",
                    "Đã ghi nhận quyên góp, đang chờ tổ chức kiểm tra và xác nhận.");
            String returnTo = safeReturnPath(req.getParameter("returnTo"));
            if (returnTo != null) {
                resp.sendRedirect(req.getContextPath() + returnTo);
            } else {
                resp.sendRedirect(req.getContextPath() + "/donate?campaignId=" + campaignId);
            }
        } catch (BusinessException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("error", e.getMessage());
            String returnTo = safeReturnPath(req.getParameter("returnTo"));
            if (returnTo != null) {
                req.setAttribute("donateReturnTo", returnTo);
            }
            req.setAttribute("acceptingCampaigns", service.publicAcceptingCampaigns());
            if (campaignId > 0) {
                FinanceCampaign campaign = service.publicCampaign(campaignId);
                if (campaign != null) {
                    loadCampaignViewData(req, campaign);
                }
            }
            req.getRequestDispatcher("/WEB-INF/views/public/donate.jsp").forward(req, resp);
        } catch (IllegalStateException e) {
            resp.sendError(413, "Ảnh biên lai vượt quá dung lượng cho phép.");
        }
    }

    private void loadCampaignViewData(HttpServletRequest req, FinanceCampaign campaign) {
        req.setAttribute("campaign", campaign);
        req.setAttribute("donationSummary", service.campaignSummary(campaign.getId()));
        req.setAttribute("publicDonors", service.publicDonors(campaign.getId()));
    }

    /** Chỉ cho phép redirect về đường dẫn nội bộ an toàn (tránh Open Redirect). */
    private String safeReturnPath(String path) {
        if (path == null) {
            return null;
        }
        String[] parts = path.split("\\?", -1);
        if (parts.length != 2) {
            return null;
        }
        if ("/campaigns/detail".equals(parts[0]) && parts[1].startsWith("id=")) {
            try {
                return "/campaigns/detail?id=" + FinanceValidation.id(parts[1].substring(3));
            } catch (BusinessException e) {
                return null;
            }
        }
        if ("/donate".equals(parts[0]) && parts[1].startsWith("campaignId=")) {
            try {
                return "/donate?campaignId=" + FinanceValidation.id(parts[1].substring(11));
            } catch (BusinessException e) {
                return null;
            }
        }
        return null;
    }
}
