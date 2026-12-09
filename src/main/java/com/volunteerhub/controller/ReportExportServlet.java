package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.StatsService;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.FinanceValidation;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/** Xuất báo cáo CSV cho Admin và Tổ chức (registrations, campaigns, finance). */
@WebServlet({"/org/reports/export", "/admin/reports/export", "/report/export"})
public class ReportExportServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final StatsService service = new StatsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute("currentUser");
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }
        String type = req.getParameter("type");
        if (type == null || type.isBlank()) {
            type = "campaigns";
        }
        try {
            String csv;
            String filename;
            if ("registrations".equals(type)) {
                long campaignId = FinanceValidation.id(req.getParameter("campaignId"));
                csv = service.exportRegistrationsCsv(user, campaignId);
                filename = "danh-sach-tnv-chien-dich-" + campaignId + ".csv";
            } else if ("finance".equals(type)) {
                String raw = req.getParameter("campaignId");
                long campaignId = (raw == null || raw.isBlank()) ? 0 : FinanceValidation.id(raw);
                csv = service.exportFinanceCsv(user, campaignId);
                filename = campaignId > 0 ? "sao-ke-thu-chi-" + campaignId + ".csv" : "sao-ke-thu-chi.csv";
            } else if ("campaigns".equals(type)) {
                csv = service.exportCampaignsCsv(user);
                filename = "bao-cao-chien-dich.csv";
            } else {
                throw new BusinessException("Loại báo cáo không hợp lệ.");
            }

            byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
            resp.setContentType("text/csv; charset=UTF-8");
            resp.setCharacterEncoding("UTF-8");
            resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
            resp.setHeader("X-Content-Type-Options", "nosniff");
            resp.setHeader("Cache-Control", "private, no-store");
            resp.setContentLength(bytes.length);
            resp.getOutputStream().write(bytes);
        } catch (SecurityException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (BusinessException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }
}
