package com.volunteerhub.filter;

import com.volunteerhub.dao.UserDAO;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.User;

import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Chặn theo URL (map trong web.xml): /admin/* -> ADMIN, /org/* -> ORG, /volunteer/* -> VOLUNTEER.
 * Chưa đăng nhập -> chuyển tới trang login; sai vai trò -> 403.
 */
public class AuthFilter implements Filter {
    private final UserDAO userDAO = new UserDAO();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        HttpSession session = req.getSession(false);
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute("currentUser");
        if (user == null) {
            if ("GET".equals(req.getMethod()) && session != null) {
                // lưu đường dẫn do server tự sinh (an toàn), để quay lại sau khi đăng nhập
                String back = path + (req.getQueryString() == null ? "" : "?" + req.getQueryString());
                session.setAttribute("redirectAfterLogin", back);
            }
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }
        // Kiểm tra lại DB mỗi request: tài khoản bị khóa / đổi vai trò khi đang dùng thì bị đẩy ra ngay.
        User fresh = userDAO.findById(user.getId());
        if (fresh == null || !"ACTIVE".equals(fresh.getStatus()) || !fresh.getRole().equals(user.getRole())) {
            session.invalidate();
            HttpSession next = req.getSession(true);
            next.setAttribute("flashError", "Tài khoản của bạn đã bị khóa hoặc không còn hiệu lực. Vui lòng đăng nhập lại.");
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }
        if (!path.startsWith("/account")) {          // /account/* = chỉ cần đã đăng nhập, mọi vai trò
            if (path.startsWith("/report")) {
                if (!"ADMIN".equals(user.getRole()) && !"ORG".equals(user.getRole())) {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
            } else {
                String need = path.startsWith("/admin") ? "ADMIN" : path.startsWith("/org") ? "ORG" : "VOLUNTEER";
                if (!need.equals(user.getRole())) {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
            }
        }
        resp.setHeader("Cache-Control", "no-store");   // bấm Back sau khi đăng xuất không xem lại được
        chain.doFilter(req, resp);
    }
}
