package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.Campaign;
import com.volunteerhub.service.CampaignService;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.ValidationUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Timestamp;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Quản lý chiến dịch của tổ chức (tạo, sửa, danh sách, gửi duyệt, hủy). */
@WebServlet({
        "/org/campaigns",
        "/org/campaigns/create",
        "/org/campaigns/edit",
        "/org/campaigns/submit",
        "/org/campaigns/cancel"
})
public class OrgCampaignServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final CampaignService service = new CampaignService();

    private SessionUser actor(HttpServletRequest req) {
        return (SessionUser) req.getSession().getAttribute("currentUser");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = actor(req);
        String ctx = req.getContextPath();
        switch (req.getServletPath()) {
            case "/org/campaigns/create":
                req.setAttribute("mode", "create");
                req.setAttribute("categories", service.listCategories());
                req.getRequestDispatcher("/WEB-INF/views/org/campaign-form.jsp").forward(req, resp);
                return;
            case "/org/campaigns/edit":
                try {
                    long id = parseId(req.getParameter("id"));
                    Campaign c = service.getForOrgEdit(user, id);
                    populateFormFromCampaign(req, c);
                    req.setAttribute("mode", "edit");
                    req.setAttribute("categories", service.listCategories());
                    req.getRequestDispatcher("/WEB-INF/views/org/campaign-form.jsp").forward(req, resp);
                } catch (SecurityException e) {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                } catch (BusinessException e) {
                    req.getSession().setAttribute("flashError", e.getMessage());
                    resp.sendRedirect(ctx + "/org/campaigns");
                }
                return;
            case "/org/campaigns":
                try {
                    req.setAttribute("campaigns", service.listByOrg(user));
                } catch (SecurityException e) {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                } catch (BusinessException e) {
                    req.setAttribute("error", e.getMessage());
                }
                req.getRequestDispatcher("/WEB-INF/views/org/campaigns.jsp").forward(req, resp);
                return;
            default:
                resp.sendRedirect(ctx + "/org/campaigns");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = actor(req);
        String ctx = req.getContextPath();
        switch (req.getServletPath()) {
            case "/org/campaigns/create":
                handleCreate(req, resp, user, ctx);
                return;
            case "/org/campaigns/edit":
                handleEdit(req, resp, user, ctx);
                return;
            case "/org/campaigns/submit":
                try {
                    long id = parseId(req.getParameter("id"));
                    service.submitForApproval(user, id);
                    req.getSession().setAttribute("flash", "Đã gửi chiến dịch chờ quản trị viên duyệt.");
                } catch (SecurityException e) {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                } catch (BusinessException e) {
                    req.getSession().setAttribute("flashError", e.getMessage());
                }
                resp.sendRedirect(ctx + "/org/campaigns");
                return;
            case "/org/campaigns/cancel":
                try {
                    long id = parseId(req.getParameter("id"));
                    service.cancel(user, id);
                    req.getSession().setAttribute("flash", "Đã hủy chiến dịch.");
                } catch (SecurityException e) {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                } catch (BusinessException e) {
                    req.getSession().setAttribute("flashError", e.getMessage());
                }
                resp.sendRedirect(ctx + "/org/campaigns");
                return;
            default:
                resp.sendRedirect(ctx + "/org/campaigns");
        }
    }

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp, SessionUser user, String ctx)
            throws ServletException, IOException {
        try {
            Campaign in = readForm(req);
            service.create(user, in);
            req.getSession().setAttribute("flash", "Đã tạo chiến dịch mới (trạng thái DRAFT).");
            resp.sendRedirect(ctx + "/org/campaigns");
        } catch (SecurityException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("mode", "create");
            keepFormInput(req);
            req.setAttribute("categories", service.listCategories());
            req.getRequestDispatcher("/WEB-INF/views/org/campaign-form.jsp").forward(req, resp);
        }
    }

    private void handleEdit(HttpServletRequest req, HttpServletResponse resp, SessionUser user, String ctx)
            throws ServletException, IOException {
        long id;
        try {
            id = parseId(req.getParameter("id"));
        } catch (BusinessException e) {
            req.getSession().setAttribute("flashError", e.getMessage());
            resp.sendRedirect(ctx + "/org/campaigns");
            return;
        }
        try {
            Campaign in = readForm(req);
            service.update(user, id, in);
            req.getSession().setAttribute("flash", "Đã cập nhật chiến dịch.");
            resp.sendRedirect(ctx + "/org/campaigns");
        } catch (SecurityException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("mode", "edit");
            req.setAttribute("formId", String.valueOf(id));
            keepFormInput(req);
            req.setAttribute("categories", service.listCategories());
            req.getRequestDispatcher("/WEB-INF/views/org/campaign-form.jsp").forward(req, resp);
        }
    }

    private Campaign readForm(HttpServletRequest req) {
        String title = req.getParameter("title");
        if (ValidationUtil.isBlank(title)) {
            throw new BusinessException("Vui lòng nhập tên chiến dịch.");
        }
        long categoryId = parseCategoryId(req.getParameter("categoryId"));
        String location = req.getParameter("location");
        if (ValidationUtil.isBlank(location)) {
            throw new BusinessException("Vui lòng nhập địa điểm tổ chức.");
        }
        Timestamp startDate = CampaignService.parseVietnamDateTime(req.getParameter("startDate"), "ngày bắt đầu");
        Timestamp endDate = CampaignService.parseVietnamDateTime(req.getParameter("endDate"), "ngày kết thúc");
        int quota = CampaignService.parseQuota(req.getParameter("quota"));
        BigDecimal goalAmount = CampaignService.parseGoalAmount(req.getParameter("goalAmount"));

        Campaign c = new Campaign();
        c.setTitle(title);
        c.setCategoryId(categoryId);
        c.setLocation(location);
        c.setDescription(req.getParameter("description"));
        c.setStartDate(startDate);
        c.setEndDate(endDate);
        c.setQuota(quota);
        c.setGoalAmount(goalAmount);
        return c;
    }

    private long parseCategoryId(String raw) {
        if (ValidationUtil.isBlank(raw)) {
            throw new BusinessException("Vui lòng chọn lĩnh vực (danh mục) cho chiến dịch.");
        }
        try {
            long id = Long.parseLong(raw.trim());
            if (id <= 0) throw new BusinessException("Danh mục đã chọn không hợp lệ.");
            return id;
        } catch (NumberFormatException e) {
            throw new BusinessException("Danh mục đã chọn không hợp lệ.");
        }
    }

    private long parseId(String raw) {
        if (ValidationUtil.isBlank(raw)) {
            throw new BusinessException("Thiếu mã chiến dịch.");
        }
        try {
            long id = Long.parseLong(raw.trim());
            if (id <= 0) throw new BusinessException("Mã chiến dịch không hợp lệ.");
            return id;
        } catch (NumberFormatException e) {
            throw new BusinessException("Mã chiến dịch không hợp lệ.");
        }
    }

    private void populateFormFromCampaign(HttpServletRequest req, Campaign c) {
        req.setAttribute("formId", String.valueOf(c.getId()));
        req.setAttribute("formTitle", c.getTitle());
        req.setAttribute("formCategoryId", String.valueOf(c.getCategoryId()));
        req.setAttribute("formLocation", c.getLocation());
        req.setAttribute("formStartDate", CampaignService.formatVietnamDateTime(c.getStartDate()));
        req.setAttribute("formEndDate", CampaignService.formatVietnamDateTime(c.getEndDate()));
        req.setAttribute("formQuota", String.valueOf(c.getQuota()));
        req.setAttribute("formGoalAmount", c.getGoalAmount() == null ? "0" : c.getGoalAmount().toPlainString());
        req.setAttribute("formDescription", c.getDescription());
        req.setAttribute("campaignStatus", c.getStatus());
        req.setAttribute("rejectReason", c.getRejectReason());
    }

    private void keepFormInput(HttpServletRequest req) {
        req.setAttribute("formTitle", req.getParameter("title"));
        req.setAttribute("formCategoryId", req.getParameter("categoryId"));
        req.setAttribute("formLocation", req.getParameter("location"));
        req.setAttribute("formStartDate", req.getParameter("startDate"));
        req.setAttribute("formEndDate", req.getParameter("endDate"));
        req.setAttribute("formQuota", req.getParameter("quota"));
        req.setAttribute("formGoalAmount", req.getParameter("goalAmount"));
        req.setAttribute("formDescription", req.getParameter("description"));
    }
}
