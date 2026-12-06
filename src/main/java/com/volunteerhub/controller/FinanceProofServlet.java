package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.FinanceService;
import com.volunteerhub.util.*;
import java.io.IOException;
import java.nio.file.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

/** Chỉ chủ quyên góp, tổ chức chủ chiến dịch hoặc ADMIN mới xem chứng từ. */
@WebServlet("/account/finance/proof")
public class FinanceProofServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final FinanceService service = new FinanceService();
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            SessionUser user = (SessionUser) req.getSession().getAttribute("currentUser");
            Path path = service.proof(user,req.getParameter("type"),FinanceValidation.id(req.getParameter("id")));
            if (path == null || !Files.isRegularFile(path)) { resp.sendError(404); return; }
            boolean png = path.toString().endsWith(".png");
            resp.setContentType(png ? "image/png" : "image/jpeg");
            resp.setHeader("X-Content-Type-Options","nosniff");
            resp.setHeader("Cache-Control","private, no-store");
            resp.setHeader("Content-Disposition","inline; filename=\"chung-tu." + (png ? "png" : "jpg") + "\"");
            resp.setContentLengthLong(Files.size(path));
            Files.copy(path,resp.getOutputStream());
        } catch (BusinessException e) { resp.sendError(404); }
        catch (SecurityException e) { resp.sendError(403); }
    }
}
