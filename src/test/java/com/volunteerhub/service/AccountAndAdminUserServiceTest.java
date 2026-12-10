package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dao.UserDAO;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.User;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.PasswordUtil;
import com.volunteerhub.util.TokenUtil;
import java.lang.reflect.Field;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccountAndAdminUserServiceTest {

    private static class FakeUserDAO extends UserDAO {
        final Map<Long, User> byId = new HashMap<>();
        final Map<String, User> byEmail = new HashMap<>();
        final Map<String, User> byResetHash = new HashMap<>();
        String lastUpdatedName;
        String lastUpdatedPhone;

        void put(User u) {
            byId.put(u.getId(), u);
            byEmail.put(u.getEmail(), u);
            if (u.getResetToken() != null) {
                byResetHash.put(u.getResetToken(), u);
            }
        }

        @Override
        public User findById(long id) {
            return byId.get(id);
        }

        @Override
        public User findByEmail(String email) {
            return byEmail.get(email);
        }

        @Override
        public User findByResetToken(String tokenHash) {
            return byResetHash.get(tokenHash);
        }

        @Override
        public List<User> findAll() {
            return new ArrayList<>(byId.values());
        }

        @Override
        public void updateProfile(long id, String fullName, String phone) {
            lastUpdatedName = fullName;
            lastUpdatedPhone = phone;
            User u = byId.get(id);
            if (u != null) {
                u.setFullName(fullName);
                u.setPhone(phone);
            }
        }
    }

    private AccountService accountService;
    private AdminUserService adminUserService;
    private FakeUserDAO fakeUserDAO;

    @BeforeEach
    void setUp() throws Exception {
        fakeUserDAO = new FakeUserDAO();
        accountService = new AccountService();
        adminUserService = new AdminUserService();

        Field accDao = AccountService.class.getDeclaredField("userDAO");
        accDao.setAccessible(true);
        accDao.set(accountService, fakeUserDAO);

        Field admDao = AdminUserService.class.getDeclaredField("userDAO");
        admDao.setAccessible(true);
        admDao.set(adminUserService, fakeUserDAO);
    }

    private User makeUser(long id, String email, String role, String status) {
        User u = new User();
        u.setId(id);
        u.setEmail(email);
        u.setFullName("User " + id);
        u.setPasswordHash(PasswordUtil.hash("Vh@12345"));
        u.setRole(role);
        u.setStatus(status);
        return u;
    }

    @Test
    void updateProfile_trimsValidInputAndRejectsInvalidNameOrPhone() {
        User u = makeUser(4L, "vol@vh.com", "VOLUNTEER", "ACTIVE");
        fakeUserDAO.put(u);
        SessionUser actor = new SessionUser(4L, "Old Name", "vol@vh.com", "VOLUNTEER");

        SessionUser updated = accountService.updateProfile(actor, "  Le Minh Khoa  ", "   ");
        assertEquals("Le Minh Khoa", updated.getFullName());
        assertEquals("Le Minh Khoa", fakeUserDAO.lastUpdatedName);
        assertNull(fakeUserDAO.lastUpdatedPhone);

        assertThrows(BusinessException.class, () -> accountService.updateProfile(actor, "A", "0912345678"));
        assertThrows(BusinessException.class, () -> accountService.updateProfile(actor, "a".repeat(101), "0912345678"));
        assertThrows(BusinessException.class, () -> accountService.updateProfile(actor, "Le Minh Khoa", "1234"));
    }

    @Test
    void changePassword_validatesCurrentStrengthConfirmAndReuse() {
        User u = makeUser(4L, "vol@vh.com", "VOLUNTEER", "ACTIVE");
        fakeUserDAO.put(u);
        SessionUser actor = new SessionUser(4L, "Khoa", "vol@vh.com", "VOLUNTEER");

        assertThrows(BusinessException.class, () ->
                accountService.changePassword(actor, "Wrong@123", "NewPass@1", "NewPass@1"));
        assertThrows(BusinessException.class, () ->
                accountService.changePassword(actor, "Vh@12345", "short1", "short1"));
        assertThrows(BusinessException.class, () ->
                accountService.changePassword(actor, "Vh@12345", "NewPass@1", "NewPass@2"));
        assertThrows(BusinessException.class, () ->
                accountService.changePassword(actor, "Vh@12345", "Vh@12345", "Vh@12345"));
    }

    @Test
    void validateResetToken_enforcesPresenceMatchAndExpiry() {
        String rawValid = "valid-token-123";
        User uValid = makeUser(4L, "vol@vh.com", "VOLUNTEER", "ACTIVE");
        uValid.setResetToken(TokenUtil.sha256Hex(rawValid));
        uValid.setResetExpires(Timestamp.from(Instant.now().plusSeconds(600)));
        fakeUserDAO.put(uValid);

        String rawExpired = "expired-token-456";
        User uExpired = makeUser(5L, "vol2@vh.com", "VOLUNTEER", "ACTIVE");
        uExpired.setResetToken(TokenUtil.sha256Hex(rawExpired));
        uExpired.setResetExpires(Timestamp.from(Instant.now().minusSeconds(60)));
        fakeUserDAO.put(uExpired);

        assertEquals(4L, accountService.validateResetToken(rawValid).getId());
        assertThrows(BusinessException.class, () -> accountService.validateResetToken(null));
        assertThrows(BusinessException.class, () -> accountService.validateResetToken("   "));
        assertThrows(BusinessException.class, () -> accountService.validateResetToken("unknown"));
        assertThrows(BusinessException.class, () -> accountService.validateResetToken(rawExpired));
    }

    @Test
    void requestPasswordReset_ignoresUnknownOrInactiveEmailSilently() {
        fakeUserDAO.put(makeUser(5L, "locked@vh.com", "VOLUNTEER", "LOCKED"));
        fakeUserDAO.put(makeUser(6L, "pending@vh.com", "ORG", "PENDING"));

        assertDoesNotThrow(() -> accountService.requestPasswordReset("nobody@vh.com", "http://localhost:8080/volunteerhub"));
        assertDoesNotThrow(() -> accountService.requestPasswordReset("locked@vh.com", "http://localhost:8080/volunteerhub"));
        assertDoesNotThrow(() -> accountService.requestPasswordReset("pending@vh.com", "http://localhost:8080/volunteerhub"));
    }

    @Test
    void adminUserService_enforcesRoleSelfTargetAdminTargetAndStatusGuards() {
        fakeUserDAO.put(makeUser(1L, "admin@vh.com", "ADMIN", "ACTIVE"));
        fakeUserDAO.put(makeUser(9L, "admin2@vh.com", "ADMIN", "ACTIVE"));
        fakeUserDAO.put(makeUser(4L, "vol@vh.com", "VOLUNTEER", "ACTIVE"));
        fakeUserDAO.put(makeUser(5L, "locked@vh.com", "VOLUNTEER", "LOCKED"));

        SessionUser admin = new SessionUser(1L, "Admin", "admin@vh.com", "ADMIN");
        SessionUser org = new SessionUser(2L, "Org", "org@vh.com", "ORG");
        SessionUser vol = new SessionUser(4L, "Vol", "vol@vh.com", "VOLUNTEER");

        assertThrows(SecurityException.class, () -> adminUserService.listUsers(null));
        assertThrows(SecurityException.class, () -> adminUserService.listUsers(org));
        assertThrows(SecurityException.class, () -> adminUserService.listUsers(vol));
        assertEquals(4, adminUserService.listUsers(admin).size());

        assertThrows(SecurityException.class, () -> adminUserService.changeStatus(vol, 4L, "lock"));
        assertThrows(BusinessException.class, () -> adminUserService.changeStatus(admin, 999L, "lock"));
        assertThrows(BusinessException.class, () -> adminUserService.changeStatus(admin, 1L, "lock"));
        assertThrows(BusinessException.class, () -> adminUserService.changeStatus(admin, 9L, "lock"));
        assertThrows(BusinessException.class, () -> adminUserService.changeStatus(admin, 4L, "unlock"));
        assertThrows(BusinessException.class, () -> adminUserService.changeStatus(admin, 4L, "approve"));
        assertThrows(BusinessException.class, () -> adminUserService.changeStatus(admin, 5L, "lock"));
        assertThrows(BusinessException.class, () -> adminUserService.changeStatus(admin, 4L, "delete"));
    }
}
