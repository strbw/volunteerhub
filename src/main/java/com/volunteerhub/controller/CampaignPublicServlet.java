package com.volunteerhub.controller;

import com.volunteerhub.dto.PageResult;
import com.volunteerhub.model.Campaign;
import com.volunteerhub.service.CampaignService;
import com.volunteerhub.service.FinanceService;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Danh sách công khai (tìm kiếm, lọc, phân trang) và chi tiết chiến dịch. */
@WebServlet({"/campaigns", "/campaigns/detail"})
public class CampaignPublicServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final CampaignService service = new CampaignService();
    private final FinanceService financeService = new FinanceService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("/campaigns/detail".equals(req.getServletPath())) {
            handleDetail(req, resp);
            return;
        }
        handleList(req, resp);
    }

    private void handleList(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String keyword = trimOrEmpty(req.getParameter("q"));
        String location = trimOrEmpty(req.getParameter("location"));
        String status = trimOrEmpty(req.getParameter("status"));
        Long categoryId = parseOptionalPositiveLong(req.getParameter("categoryId"));
        int page = parsePage(req.getParameter("page"));

        PageResult<Campaign> result = service.searchPublic(
                keyword, categoryId, location, status, page, CampaignService.DEFAULT_PAGE_SIZE);

        req.setAttribute("result", result);
        req.setAttribute("categories", service.listCategories());
        req.setAttribute("q", keyword);
        req.setAttribute("location", location);
        req.setAttribute("status", CampaignService.PUBLIC_STATUSES.contains(status) ? status : "");
        req.setAttribute("categoryId", categoryId);
        req.getRequestDispatcher("/WEB-INF/views/public/campaigns.jsp").forward(req, resp);
    }

    private void handleDetail(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = parseOptionalPositiveLong(req.getParameter("id"));
        if (id == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Campaign campaign = service.getPublicDetail(id);
        if (campaign == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        boolean hasDonateFragment = getServletContext().getResource("/WEB-INF/views/fragments/donate-form.jsp") != null;
        req.setAttribute("campaign", campaign);
        req.setAttribute("hasDonateFragment", hasDonateFragment);
        // Tổng thu (chỉ khoản CONFIRMED), danh sách nhà hảo tâm công khai, và nơi quay lại sau khi quyên góp.
        req.setAttribute("donationSummary", financeService.campaignSummary(id));
        req.setAttribute("publicDonors", financeService.publicDonors(id));
        req.setAttribute("donateReturnTo", "/campaigns/detail?id=" + id);
        req.getRequestDispatcher("/WEB-INF/views/public/campaign-detail.jsp").forward(req, resp);
    }

    private static String trimOrEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    private static Long parseOptionalPositiveLong(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            long val = Long.parseLong(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int parsePage(String raw) {
        if (raw == null || raw.isBlank()) return 1;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
