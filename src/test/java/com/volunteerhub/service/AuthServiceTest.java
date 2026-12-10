package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dao.UserDAO;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.User;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.PasswordUtil;
import java.lang.reflect.Field;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthServiceTest {

    private static class FakeUserDAO extends UserDAO {
        final Map<String, User> byEmail = new HashMap<>();
        int updateLoginStateCalls;

        void put(User u) {
            byEmail.put(u.getEmail(), u);
        }

        @Override
        public User findByEmail(String email) {
            return byEmail.get(email);
        }

        @Override
        public void updateLoginState(long id, int failed, Timestamp lockedUntil) {
            updateLoginStateCalls++;
            for (User u : byEmail.values()) {
                if (u.getId() == id) {
                    u.setFailedLogin(failed);
                    u.setLockedUntil(lockedUntil);
                }
            }
        }
    }

    private AuthService authService;
    private FakeUserDAO fakeUserDAO;

    @BeforeEach
    void setUp() throws Exception {
        authService = new AuthService();
        fakeUserDAO = new FakeUserDAO();
        Field f = AuthService.class.getDeclaredField("userDAO");
        f.setAccessible(true);
        f.set(authService, fakeUserDAO);
    }

    private User activeUser(long id, String email, String rawPassword, String role) {
        User u = new User();
        u.setId(id);
        u.setEmail(email);
        u.setPasswordHash(PasswordUtil.hash(rawPassword));
        u.setFullName("Test User");
        u.setRole(role);
        u.setStatus("ACTIVE");
        return u;
    }

    @Test
    void register_rejectsInvalidFieldsAdminSelfRegistrationAndDuplicateEmail() {
        fakeUserDAO.put(activeUser(1L, "exists@vh.com", "Vh@12345", "VOLUNTEER"));

        assertThrows(BusinessException.class, () ->
                authService.register("not-an-email", "Vh@12345", "Vh@12345", "Nguyen A", "0912345678", "VOLUNTEER", null));
        assertThrows(BusinessException.class, () ->
                authService.register("new@vh.com", "Vh@12345", "Vh@12345", "A", "0912345678", "VOLUNTEER", null));
        assertThrows(BusinessException.class, () ->
                authService.register("new@vh.com", "Vh@12345", "Vh@12345", "a".repeat(101), "0912345678", "VOLUNTEER", null));
        assertThrows(BusinessException.class, () ->
                authService.register("new@vh.com", "Vh@12345", "Vh@12345", "Nguyen A", "12345", "VOLUNTEER", null));
        assertThrows(BusinessException.class, () ->
                authService.register("new@vh.com", "weakpass", "weakpass", "Nguyen A", "", "VOLUNTEER", null));
        assertThrows(BusinessException.class, () ->
                authService.register("new@vh.com", "Vh@12345", "Vh@54321", "Nguyen A", "", "VOLUNTEER", null));
        assertThrows(BusinessException.class, () ->
                authService.register("new@vh.com", "Vh@12345", "Vh@12345", "Nguyen A", "", "ADMIN", null));
        assertThrows(BusinessException.class, () ->
                authService.register("orgnew@vh.com", "Vh@12345", "Vh@12345", "Nguyen A", "", "ORG", "X"));
        assertThrows(BusinessException.class, () ->
                authService.register("EXISTS@vh.com", "Vh@12345", "Vh@12345", "Nguyen A", "", "VOLUNTEER", null));
    }

    @Test
    void login_locksAccountFor15MinutesOnFifthConsecutiveFailure() {
        User u = activeUser(4L, "vol@vh.com", "Vh@12345", "VOLUNTEER");
        fakeUserDAO.put(u);

        for (int attempt = 1; attempt <= 4; attempt++) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> authService.login("vol@vh.com", "Wrong@123"));
            assertTrue(ex.getMessage().contains("không đúng"));
            assertEquals(attempt, u.getFailedLogin());
            assertNull(u.getLockedUntil());
        }

        assertThrows(BusinessException.class, () -> authService.login("vol@vh.com", "Wrong@123"));
        assertEquals(0, u.getFailedLogin());
        assertNotNull(u.getLockedUntil());
        long lockSeconds = Duration.between(Instant.now(), u.getLockedUntil().toInstant()).getSeconds();
        assertTrue(lockSeconds > 14 * 60 && lockSeconds <= 15 * 60 + 5);

        BusinessException lockedEx = assertThrows(BusinessException.class,
                () -> authService.login("vol@vh.com", "Vh@12345"));
        assertTrue(lockedEx.getMessage().contains("tạm khóa"));
    }

    @Test
    void login_succeedsAfterLockExpiresAndResetsFailedState() {
        User u = activeUser(4L, "vol@vh.com", "Vh@12345", "VOLUNTEER");
        u.setFailedLogin(3);
        u.setLockedUntil(Timestamp.from(Instant.now().minusSeconds(60)));
        fakeUserDAO.put(u);

        SessionUser session = authService.login("  VOL@VH.COM ", "Vh@12345");
        assertEquals(4L, session.getId());
        assertEquals("VOLUNTEER", session.getRole());
        assertEquals(0, u.getFailedLogin());
        assertNull(u.getLockedUntil());
        assertEquals(1, fakeUserDAO.updateLoginStateCalls);
    }

    @Test
    void login_rejectsUnknownNullPasswordLockedAndPendingAccounts() {
        User locked = activeUser(5L, "locked@vh.com", "Vh@12345", "VOLUNTEER");
        locked.setStatus("LOCKED");
        User pending = activeUser(6L, "pending@vh.com", "Vh@12345", "ORG");
        pending.setStatus("PENDING");
        fakeUserDAO.put(locked);
        fakeUserDAO.put(pending);

        assertThrows(BusinessException.class, () -> authService.login("missing@vh.com", "Vh@12345"));
        assertThrows(BusinessException.class, () -> authService.login("locked@vh.com", null));

        BusinessException lockEx = assertThrows(BusinessException.class,
                () -> authService.login("locked@vh.com", "Vh@12345"));
        assertTrue(lockEx.getMessage().contains("bị quản trị viên khóa"));

        BusinessException pendEx = assertThrows(BusinessException.class,
                () -> authService.login("pending@vh.com", "Vh@12345"));
        assertTrue(pendEx.getMessage().contains("chờ quản trị viên duyệt"));
    }
}
