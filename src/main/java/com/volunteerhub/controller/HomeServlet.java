package com.volunteerhub.controller;

import com.volunteerhub.service.HomeService;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Servlet (Controller): nhận request -> gọi Service -> chuyển sang JSP. Không có SQL ở đây. */
@WebServlet(urlPatterns = {"", "/home"})
public class HomeServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private final HomeService homeService = new HomeService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("categories", homeService.getCategories());
        req.setAttribute("campaigns", homeService.getLatestPublicCampaigns());
        req.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(req, resp);
    }
}
