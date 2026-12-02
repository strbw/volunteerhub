package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.DonationService;
import com.volunteerhub.util.BusinessException;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/admin/donations")
public class DonationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private final DonationService service = new DonationService();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = session == null ? null
                : (SessionUser) session.getAttribute("currentUser");

        if (currentUser == null) {
            response.sendRedirect(
                request.getContextPath() + "/auth/login");
            return;
        }

        if (!"ADMIN".equals(currentUser.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        String input = request.getParameter("campaignId");

        if (input != null && !input.trim().isEmpty()) {
            try {
                long campaignId = Long.parseLong(input.trim());

                request.setAttribute("donations",
                    service.getDonationsForAdmin(currentUser, campaignId));
                request.setAttribute("campaignId", campaignId);
                request.setAttribute("searched", true);

            } catch (NumberFormatException e) {
                request.setAttribute("error",
                    "Mã chiến dịch phải là số nguyên hợp lệ.");

            } catch (BusinessException e) {
                request.setAttribute("error", e.getMessage());
            }
        }

        request.getRequestDispatcher(
            "/WEB-INF/views/admin/donations.jsp"
        ).forward(request, response);
    }
}