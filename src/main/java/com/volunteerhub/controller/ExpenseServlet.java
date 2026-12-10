package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.FinanceService;
import com.volunteerhub.util.*;
import java.io.*;
import javax.servlet.*;
import javax.servlet.annotation.*;
import javax.servlet.http.*;

@WebServlet({"/admin/expenses", "/org/expenses"})
@MultipartConfig(maxFileSize=5242880, maxRequestSize=6291456)
public class ExpenseServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final FinanceService service = new FinanceService();
    private SessionUser user(HttpServletRequest req) { return (SessionUser) req.getSession().getAttribute("currentUser"); }
    private long optionalId(String value) { return value == null || value.isBlank() ? 0 : FinanceValidation.id(value); }
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long id = optionalId(req.getParameter("edit"));
            if (id > 0) req.setAttribute("expense",service.expense(user(req),id));
            show(req,resp,optionalId(req.getParameter("campaignId")));
        } catch (SecurityException e) { resp.sendError(403); }
        catch (BusinessException e) {
            resp.setStatus(400); req.setAttribute("error",e.getMessage()); show(req,resp,0);
        }
    }
    private void show(HttpServletRequest req, HttpServletResponse resp, long campaignId) throws ServletException, IOException {
        req.setAttribute("campaigns",service.campaigns(user(req),true));
        req.setAttribute("expenses",service.expenses(user(req),campaignId));
        req.setAttribute("campaignId",campaignId);
        req.setAttribute("today",java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
        // Chỉ truyền mã đã kiểm tra sang JSP, tránh ép kiểu dữ liệu không hợp lệ trong EL.
        long selectedCampaignId = 0;
        try { selectedCampaignId = FinanceValidation.id(req.getParameter("campaignId")); }
        catch (BusinessException ignored) { }
        req.setAttribute("selectedCampaignId",selectedCampaignId);
        req.getRequestDispatcher("/WEB-INF/views/finance/expenses.jsp").forward(req,resp);
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long id = 0;
        try {
            id = optionalId(req.getParameter("id"));
            String action = req.getParameter("action");
            if ("delete".equals(action)) {
                if (id == 0) throw new BusinessException("Chưa chọn khoản chi cần xóa.");
                service.deleteExpense(user(req),id);
                req.getSession().setAttribute("flash","Đã xóa khoản chi và chứng từ kèm theo.");
            } else if ("save".equals(action)) {
                Part file = req.getContentType() != null && req.getContentType().toLowerCase(java.util.Locale.ROOT).startsWith("multipart/form-data") ? req.getPart("proof") : null;
                try (InputStream in = file == null || file.getSize()==0 ? null : file.getInputStream()) {
                    service.saveExpense(user(req),id,FinanceValidation.id(req.getParameter("campaignId")),req.getParameter("title"),
                        req.getParameter("amount"),req.getParameter("spentDate"),in);
                }
                req.getSession().setAttribute("flash",id==0 ? "Đã thêm khoản chi và chứng từ." : "Đã cập nhật khoản chi.");
            } else throw new BusinessException("Thao tác không hợp lệ.");
            String expensesPath = "ADMIN".equals(user(req).getRole()) ? "/admin/expenses" : "/org/expenses";
            resp.sendRedirect(req.getContextPath() + expensesPath);
        } catch (SecurityException e) { resp.sendError(403); }
        catch (BusinessException e) {
            resp.setStatus(400); req.setAttribute("error",e.getMessage());
            if (id > 0 && "save".equals(req.getParameter("action"))) {
                try { req.setAttribute("expense",service.expense(user(req),id)); }
                catch (SecurityException denied) { resp.sendError(403); return; }
                catch (BusinessException ignored) { /* Bản ghi đã bị xóa: quay về form tạo mới. */ }
            }
            req.setAttribute("formError","save".equals(req.getParameter("action")));
            show(req,resp,0);
        } catch (IllegalStateException e) { resp.sendError(413,"Chứng từ tối đa 5 MB."); }
    }
}
