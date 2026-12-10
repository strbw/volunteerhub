package com.volunteerhub.service;

import com.volunteerhub.dao.NotificationDAO;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.Notification;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Nghiệp vụ thông báo trong hệ thống (tạo trong Tx của nghiệp vụ gốc, đọc/đánh dấu theo user). */
public class NotificationService {
    private static final int DEFAULT_LIMIT = 50;
    private final NotificationDAO dao;

    public NotificationService() {
        this(new NotificationDAO());
    }

    NotificationService(NotificationDAO dao) {
        this.dao = dao;
    }

    public void notify(Connection c, long userId, String content, String link) throws SQLException {
        if (userId <= 0 || content == null || content.isBlank()) {
            return;
        }
        String safeContent = truncate(content.trim(), 500);
        String safeLink = sanitizeLink(link);
        dao.insert(c, userId, safeContent, safeLink);
    }

    public List<Notification> list(SessionUser actor) {
        requireLogin(actor);
        return dao.findByUser(actor.getId(), DEFAULT_LIMIT);
    }

    public int countUnread(SessionUser actor) {
        if (actor == null) {
            return 0;
        }
        return dao.countUnread(actor.getId());
    }

    public String markReadAndGetLink(SessionUser actor, long id) {
        requireLogin(actor);
        Notification n = dao.findByIdForUser(id, actor.getId());
        if (n == null) {
            return null;
        }
        if (!n.isRead()) {
            dao.markRead(actor.getId(), id);
        }
        return sanitizeLink(n.getLink());
    }

    public void markAllRead(SessionUser actor) {
        requireLogin(actor);
        dao.markAllRead(actor.getId());
    }

    public static String sanitizeLink(String link) {
        if (link == null) return null;
        String trimmed = link.trim();
        if (trimmed.isEmpty() || !trimmed.startsWith("/") || trimmed.startsWith("//")) {
            return null;
        }
        return truncate(trimmed, 255);
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static void requireLogin(SessionUser actor) {
        if (actor == null) {
            throw new SecurityException("Bạn cần đăng nhập.");
        }
    }
}
