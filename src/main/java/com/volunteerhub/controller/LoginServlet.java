package com.volunteerhub.controller;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.filter.CsrfFilter;
import com.volunteerhub.service.AuthService;
import com.volunteerhub.util.BusinessException;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/auth/login")
public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession s = req.getSession(false);
        SessionUser u = s == null ? null : (SessionUser) s.getAttribute("currentUser");
        if (u != null) { resp.sendRedirect(req.getContextPath() + u.getHomePath()); return; }
        req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = req.getParameter("email");
        try {
            SessionUser user = authService.login(email, req.getParameter("password"));
            req.getSession(true);
            req.changeSessionId();                       // chống session fixation
            HttpSession s = req.getSession();
            s.setAttribute("currentUser", user);
            s.setAttribute("csrfToken", CsrfFilter.newToken());
            String back = (String) s.getAttribute("redirectAfterLogin");
            s.removeAttribute("redirectAfterLogin");
            boolean safe = back != null && back.startsWith("/") && !back.startsWith("//");
            resp.sendRedirect(req.getContextPath() + (safe ? back : user.getHomePath()));
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("email", email);
            req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
        }
    }
}
