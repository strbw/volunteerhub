package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dao.NotificationDAO;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.Notification;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    private static final SessionUser VOL1 = new SessionUser(4L, "Lê Minh Khoa", "vol@vh.com", "VOLUNTEER");
    private static final SessionUser VOL2 = new SessionUser(5L, "Phạm Thu Hà", "vol2@vh.com", "VOLUNTEER");
    private static final Connection FAKE_CONN = (Connection) Proxy.newProxyInstance(
            Connection.class.getClassLoader(),
            new Class<?>[] { Connection.class },
            (proxy, method, args) -> null);

    @Test
    void sanitizeLink_allowsOnlySafeRelativePaths() {
        assertEquals("/org/campaigns", NotificationService.sanitizeLink("/org/campaigns"));
        assertEquals("/campaigns/detail?id=1", NotificationService.sanitizeLink("  /campaigns/detail?id=1  "));
        assertNull(NotificationService.sanitizeLink(null));
        assertNull(NotificationService.sanitizeLink("   "));
        assertNull(NotificationService.sanitizeLink("https://evil.example/phish"));
        assertNull(NotificationService.sanitizeLink("http://evil.example/phish"));
        assertNull(NotificationService.sanitizeLink("javascript:alert(1)"));
        assertNull(NotificationService.sanitizeLink("//evil.example/phish"));
        assertNull(NotificationService.sanitizeLink("org/campaigns"));

        String longPath = "/" + "a".repeat(300);
        assertEquals(255, NotificationService.sanitizeLink(longPath).length());
    }

    @Test
    void listAndMarkRequireLogin() {
        NotificationService service = new NotificationService();
        assertEquals(0, service.countUnread(null));
        assertThrows(SecurityException.class, () -> service.list(null));
        assertThrows(SecurityException.class, () -> service.markReadAndGetLink(null, 1L));
        assertThrows(SecurityException.class, () -> service.markAllRead(null));
    }

    @Test
    void notify_truncatesContentSanitizesExternalLinkAndSkipsInvalidInputs() throws Exception {
        List<String[]> inserted = new ArrayList<>();
        NotificationDAO dao = new NotificationDAO() {
            @Override public void insert(Connection c, long userId, String content, String link) {
                inserted.add(new String[] { String.valueOf(userId), content, link });
            }
        };
        NotificationService service = new NotificationService(dao);

        // Ignored inputs
        service.notify(FAKE_CONN, 0L, "Nội dung", "/org/campaigns");
        service.notify(FAKE_CONN, 4L, "   ", "/org/campaigns");
        service.notify(FAKE_CONN, 4L, null, "/org/campaigns");
        assertTrue(inserted.isEmpty());

        // Unsafe external link is stripped to null, content > 500 chars is truncated
        service.notify(FAKE_CONN, 4L, "  " + "x".repeat(550) + "  ", "https://evil.example/redirect");
        assertEquals(1, inserted.size());
        assertEquals("4", inserted.get(0)[0]);
        assertEquals(500, inserted.get(0)[1].length());
        assertNull(inserted.get(0)[2]);

        // Safe internal link is preserved
        service.notify(FAKE_CONN, 4L, "Đăng ký đã được duyệt", "/volunteer/registrations");
        assertEquals(2, inserted.size());
        assertEquals("/volunteer/registrations", inserted.get(1)[2]);
    }

    @Test
    void listCountUnreadMarkReadAndMarkAllRead_enforcesUserIsolation() {
        Map<Long, Notification> store = new HashMap<>();
        Notification n1 = new Notification();
        n1.setId(1L);
        n1.setUserId(VOL1.getId());
        n1.setContent("Đã duyệt");
        n1.setLink("/volunteer/registrations");
        n1.setRead(false);
        store.put(1L, n1);

        Notification n2 = new Notification();
        n2.setId(2L);
        n2.setUserId(VOL1.getId());
        n2.setContent("Link lạ");
        n2.setLink("https://evil.example");
        n2.setRead(true);
        store.put(2L, n2);

        List<Long> markReadCalls = new ArrayList<>();
        List<Long> markAllCalls = new ArrayList<>();
        NotificationDAO dao = new NotificationDAO() {
            @Override public List<Notification> findByUser(long userId, int limit) {
                assertEquals(50, limit);
                List<Notification> out = new ArrayList<>();
                for (Notification n : store.values()) if (n.getUserId() == userId) out.add(n);
                return out;
            }
            @Override public int countUnread(long userId) {
                int c = 0;
                for (Notification n : store.values()) if (n.getUserId() == userId && !n.isRead()) c++;
                return c;
            }
            @Override public Notification findByIdForUser(long id, long userId) {
                Notification n = store.get(id);
                return (n != null && n.getUserId() == userId) ? n : null;
            }
            @Override public void markRead(long userId, long id) {
                markReadCalls.add(id);
                Notification n = store.get(id);
                if (n != null && n.getUserId() == userId) n.setRead(true);
            }
            @Override public void markAllRead(long userId) {
                markAllCalls.add(userId);
                for (Notification n : store.values()) if (n.getUserId() == userId) n.setRead(true);
            }
        };

        NotificationService service = new NotificationService(dao);

        assertEquals(2, service.list(VOL1).size());
        assertEquals(1, service.countUnread(VOL1));

        // Unread notification belonging to VOL1 -> marks read and returns internal link
        assertEquals("/volunteer/registrations", service.markReadAndGetLink(VOL1, 1L));
        assertEquals(List.of(1L), markReadCalls);
        assertEquals(0, service.countUnread(VOL1));

        // Already-read notification with unsafe external link -> does not re-mark, sanitizes link to null
        assertNull(service.markReadAndGetLink(VOL1, 2L));
        assertEquals(1, markReadCalls.size());

        // IDOR: VOL2 trying to read VOL1's notification -> returns null, no side effect
        assertNull(service.markReadAndGetLink(VOL2, 1L));
        assertEquals(1, markReadCalls.size());

        service.markAllRead(VOL1);
        assertEquals(List.of(VOL1.getId()), markAllCalls);
    }
}
