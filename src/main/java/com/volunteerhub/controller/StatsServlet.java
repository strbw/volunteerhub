package com.volunteerhub.controller;

import com.volunteerhub.dto.AdminStats;
import com.volunteerhub.dto.MonthlyFinanceStat;
import com.volunteerhub.dto.OrgStats;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.dto.StatusCount;
import com.volunteerhub.service.StatsService;
import com.volunteerhub.util.Labels;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Dashboard thống kê cho Admin (/admin/stats) và Tổ chức (/org/stats). */
@WebServlet({"/admin/stats", "/org/stats"})
public class StatsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final StatsService service = new StatsService();

    private SessionUser me(HttpServletRequest req) {
        return (SessionUser) req.getSession().getAttribute("currentUser");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            req.setAttribute("campVn", Labels.CAMPAIGN);
            if ("/admin/stats".equals(req.getServletPath())) {
                AdminStats stats = service.getAdminStats(me(req));
                req.setAttribute("stats", stats);
                setMonthlyChartAttributes(req, stats.getMonthlyStats());
                req.setAttribute("chartStatusLabels", stats.getStatusCounts().stream()
                        .map(StatusCount::getLabel).collect(Collectors.joining("|")));
                req.setAttribute("chartStatusCounts", stats.getStatusCounts().stream()
                        .map(s -> String.valueOf(s.getCount())).collect(Collectors.joining("|")));
                req.getRequestDispatcher("/WEB-INF/views/stats/admin-stats.jsp").forward(req, resp);
                return;
            }
            OrgStats stats = service.getOrgStats(me(req));
            req.setAttribute("stats", stats);
            setMonthlyChartAttributes(req, stats.getMonthlyStats());
            req.getRequestDispatcher("/WEB-INF/views/stats/org-stats.jsp").forward(req, resp);
        } catch (SecurityException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    private void setMonthlyChartAttributes(HttpServletRequest req, List<MonthlyFinanceStat> monthly) {
        req.setAttribute("chartMonthLabels", monthly.stream()
                .map(MonthlyFinanceStat::getLabel).collect(Collectors.joining("|")));
        req.setAttribute("chartDonations", monthly.stream()
                .map(m -> m.getDonationsConfirmed().toPlainString()).collect(Collectors.joining("|")));
        req.setAttribute("chartExpenses", monthly.stream()
                .map(m -> m.getExpenses().toPlainString()).collect(Collectors.joining("|")));
    }
}
