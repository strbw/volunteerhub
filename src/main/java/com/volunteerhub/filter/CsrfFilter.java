package com.volunteerhub.filter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Chống CSRF: mỗi session có 1 token; mọi POST/PUT/DELETE phải gửi lại token
 * qua field ẩn "_csrf" (hoặc header X-CSRF-Token). Form JSP: 
 *   <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
 */
public class CsrfFilter implements Filter {
    private static final SecureRandom RND = new SecureRandom();

    public static String newToken() {
        byte[] b = new byte[32];
        RND.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    /** Đọc _csrf trực tiếp từ query string (không đụng tới body multipart đã lỗi) và so với token của session. */
    private static boolean tokenInQuery(HttpServletRequest req, String token) {
        String q = req.getQueryString();
        if (q == null) return false;
        for (String pair : q.split("&")) {
            if (pair.startsWith("_csrf=")) {
                String v = java.net.URLDecoder.decode(pair.substring(6), StandardCharsets.UTF_8);
                return MessageDigest.isEqual(v.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8));
            }
        }
        return false;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (path.startsWith("/assets/") || path.startsWith("/files/")) { chain.doFilter(req, resp); return; }

        HttpSession session = req.getSession(true);
        String token = (String) session.getAttribute("csrfToken");
        if (token == null) {
            token = newToken();
            session.setAttribute("csrfToken", token);
        }
        String m = req.getMethod();
        if ("POST".equals(m) || "PUT".equals(m) || "DELETE".equals(m)) {
            String sent;
            try {
                // Buộc Tomcat đọc multipart trước: getParameter có thể nuốt lỗi vượt dung lượng.
                if (req.getContentType() != null && req.getContentType().toLowerCase(java.util.Locale.ROOT).startsWith("multipart/form-data"))
                    req.getParts();
                sent = req.getParameter("_csrf");
            } catch (ServletException e) {
                resp.sendError(400, "Biểu mẫu tải file không hợp lệ.");
                return;
            }
            catch (IllegalStateException e) {
                if (req.getContentType() != null && req.getContentType().toLowerCase(java.util.Locale.ROOT).startsWith("multipart/")) {
                    // Ảnh đại diện: nếu token (đặt trên URL) hợp lệ thì báo lỗi ngay trên trang hồ sơ thay vì trang 413 chung.
                    if ("/account/avatar".equals(path) && tokenInQuery(req, token)) {
                        session.setAttribute("flashError", "Ảnh quá lớn (tối đa 2MB).");
                        resp.sendRedirect(req.getContextPath() + "/account/profile");
                        return;
                    }
                    resp.sendError(413, "File tải lên vượt quá dung lượng cho phép.");
                    return;
                }
                throw e;
            }
            if (sent == null) sent = req.getHeader("X-CSRF-Token");
            if (sent == null || !MessageDigest.isEqual(
                    sent.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "CSRF");
                return;
            }
        }
        chain.doFilter(req, resp);
    }
}
