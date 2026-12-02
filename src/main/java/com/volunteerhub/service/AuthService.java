package com.volunteerhub.service;

import com.volunteerhub.dao.OrganizationDAO;
import com.volunteerhub.dao.UserDAO;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.User;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.DataAccessException;
import com.volunteerhub.util.PasswordUtil;
import com.volunteerhub.util.Tx;
import com.volunteerhub.util.ValidationUtil;

import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;

/** Toàn bộ NGHIỆP VỤ đăng ký / đăng nhập nằm ở đây (máy trạm), không nằm trong DB. */
public class AuthService {
    static final int MAX_FAILED = 5;
    static final long LOCK_MINUTES = 15;

    private final UserDAO userDAO = new UserDAO();
    private final OrganizationDAO orgDAO = new OrganizationDAO();

    public void register(String email, String password, String confirm, String fullName,
                         String phone, String role, String orgName) {
        final String mail = ValidationUtil.normalizeEmail(email);
        final String name = fullName == null ? "" : fullName.trim();
        final String tel = phone == null ? "" : phone.trim();
        final String org = orgName == null ? "" : orgName.trim();

        if (!ValidationUtil.isEmail(mail)) throw new BusinessException("Email không hợp lệ.");
        if (name.length() < 2 || name.length() > 100) throw new BusinessException("Họ tên phải từ 2 đến 100 ký tự.");
        if (!ValidationUtil.isValidPhone(tel)) throw new BusinessException("Số điện thoại không hợp lệ (VD: 0912345678).");
        if (!ValidationUtil.isStrongPassword(password))
            throw new BusinessException("Mật khẩu phải từ 8 ký tự, có cả chữ và số.");
        if (!password.equals(confirm)) throw new BusinessException("Mật khẩu nhập lại không khớp.");
        if (!"VOLUNTEER".equals(role) && !"ORG".equals(role))
            throw new BusinessException("Vai trò không hợp lệ.");   // không cho tự đăng ký ADMIN
        final boolean isOrg = "ORG".equals(role);
        if (isOrg && (org.length() < 2 || org.length() > 150))
            throw new BusinessException("Vui lòng nhập tên tổ chức (2-150 ký tự).");
        if (userDAO.findByEmail(mail) != null) throw new BusinessException("Email này đã được đăng ký.");

        final User u = new User();
        u.setEmail(mail);
        u.setPasswordHash(PasswordUtil.hash(password));
        u.setFullName(name);
        u.setPhone(tel.isEmpty() ? null : tel);
        u.setRole(role);
        u.setStatus(isOrg ? "PENDING" : "ACTIVE");   // tổ chức phải chờ Admin duyệt

        try {
            Tx.run(c -> {
                long id = userDAO.insert(c, u);
                if (isOrg) orgDAO.insert(c, id, org);
                return id;
            });
        } catch (DataAccessException e) {
            if (e.getCause() instanceof SQLIntegrityConstraintViolationException)
                throw new BusinessException("Email này đã được đăng ký.");
            throw e;
        }
    }

    public SessionUser login(String email, String password) {
        final String generic = "Email hoặc mật khẩu không đúng.";
        User u = userDAO.findByEmail(ValidationUtil.normalizeEmail(email));
        if (u == null || password == null) throw new BusinessException(generic);

        Instant now = Instant.now();
        if (u.getLockedUntil() != null && u.getLockedUntil().toInstant().isAfter(now)) {
            long mins = Duration.between(now, u.getLockedUntil().toInstant()).toMinutes() + 1;
            throw new BusinessException("Tài khoản tạm khóa do nhập sai nhiều lần. Thử lại sau " + mins + " phút.");
        }
        if (!PasswordUtil.verify(password, u.getPasswordHash())) {
            int failed = u.getFailedLogin() + 1;
            Timestamp lock = null;
            if (failed >= MAX_FAILED) {
                lock = Timestamp.from(now.plus(Duration.ofMinutes(LOCK_MINUTES)));
                failed = 0;
            }
            userDAO.updateLoginState(u.getId(), failed, lock);
            throw new BusinessException(generic);
        }
        if ("LOCKED".equals(u.getStatus())) throw new BusinessException("Tài khoản đã bị quản trị viên khóa.");
        if ("PENDING".equals(u.getStatus())) throw new BusinessException("Tài khoản đang chờ quản trị viên duyệt.");

        if (u.getFailedLogin() > 0 || u.getLockedUntil() != null) userDAO.updateLoginState(u.getId(), 0, null);
        return new SessionUser(u.getId(), u.getFullName(), u.getEmail(), u.getRole());
    }
}
