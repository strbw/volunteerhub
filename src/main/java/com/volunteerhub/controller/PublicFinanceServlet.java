package com.volunteerhub.controller;

import com.volunteerhub.dto.CampaignFinanceReport;
import com.volunteerhub.service.FinanceService;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.FinanceValidation;
import com.volunteerhub.util.Labels;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Trang công khai tài chính chiến dịch (/campaigns/finance?id=...). */
@WebServlet("/campaigns/finance")
public class PublicFinanceServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final FinanceService financeService = new FinanceService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("publicCampaigns", financeService.publicFinanceCampaigns());
        req.setAttribute("campVn", Labels.CAMPAIGN);

        String rawId = req.getParameter("id");
        if (rawId != null && !rawId.isBlank()) {
            long campaignId;
            try {
                campaignId = FinanceValidation.id(rawId);
            } catch (BusinessException e) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            CampaignFinanceReport report = financeService.publicFinance(campaignId);
            if (report == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            req.setAttribute("report", report);
        }
        req.getRequestDispatcher("/WEB-INF/views/public/finance.jsp").forward(req, resp);
    }
}
