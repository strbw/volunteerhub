package com.volunteerhub.service;

import com.volunteerhub.dao.AuditDAO;
import com.volunteerhub.dao.UserDAO;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.User;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.FileUtil;
import com.volunteerhub.util.PasswordUtil;
import com.volunteerhub.util.TokenUtil;
import com.volunteerhub.util.Tx;
import com.volunteerhub.util.ValidationUtil;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;

/** Hồ sơ, đổi mật khẩu, quên mật khẩu, ảnh đại diện. */
public class AccountService {
    static final int AVATAR_MAX_BYTES = 2 * 1024 * 1024;
    static final long RESET_MINUTES = 30;

    private final UserDAO userDAO = new UserDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    public User getProfile(long userId) {
        User u = userDAO.findById(userId);
        if (u == null) throw new BusinessException("Không tìm thấy tài khoản.");
        return u;
    }

    public SessionUser updateProfile(SessionUser actor, String fullName, String phone) {
        String name = fullName == null ? "" : fullName.trim();
        String tel = phone == null ? "" : phone.trim();
        if (name.length() < 2 || name.length() > 100) throw new BusinessException("Họ tên phải từ 2 đến 100 ký tự.");
        if (!ValidationUtil.isValidPhone(tel)) throw new BusinessException("Số điện thoại không hợp lệ (VD: 0912345678).");
        userDAO.updateProfile(actor.getId(), name, tel.isEmpty() ? null : tel);
        return new SessionUser(actor.getId(), name, actor.getEmail(), actor.getRole());
    }

    public void changePassword(SessionUser actor, String current, String newPw, String confirm) {
        final User u = getProfile(actor.getId());
        if (!PasswordUtil.verify(current, u.getPasswordHash())) throw new BusinessException("Mật khẩu hiện tại không đúng.");
        checkNewPassword(newPw, confirm);
        if (newPw.equals(current)) throw new BusinessException("Mật khẩu mới phải khác mật khẩu hiện tại.");
        final String hash = PasswordUtil.hash(newPw);
        Tx.run(c -> {
            userDAO.updatePassword(c, u.getId(), hash);
            auditDAO.insert(c, u.getId(), "PASSWORD_CHANGE", "USER", u.getId(), null);
            return null;
        });
    }

    /** Luôn trả về như nhau dù email có tồn tại hay không (chống dò email). */
    public void requestPasswordReset(String email, String baseUrl) {
        User u = userDAO.findByEmail(ValidationUtil.normalizeEmail(email));
        if (u == null || !"ACTIVE".equals(u.getStatus())) return;
        String raw = TokenUtil.newToken();
        userDAO.setResetToken(u.getId(), TokenUtil.sha256Hex(raw),
                Timestamp.from(Instant.now().plus(Duration.ofMinutes(RESET_MINUTES))));
        String link = baseUrl + "/auth/reset?token=" + raw;
        MailService.send(u.getEmail(), "Đặt lại mật khẩu VolunteerHub",
                "Xin chào " + u.getFullName() + ",\n\nBấm vào liên kết sau để đặt lại mật khẩu (hiệu lực "
                + RESET_MINUTES + " phút):\n" + link + "\n\nNếu bạn không yêu cầu, hãy bỏ qua email này.");
    }

    public User validateResetToken(String token) {
        if (ValidationUtil.isBlank(token)) throw new BusinessException("Liên kết không hợp lệ hoặc đã hết hạn.");
        User u = userDAO.findByResetToken(TokenUtil.sha256Hex(token));
        if (u == null || u.getResetExpires() == null || !u.getResetExpires().toInstant().isAfter(Instant.now()))
            throw new BusinessException("Liên kết không hợp lệ hoặc đã hết hạn.");
        return u;
    }

    public void resetPassword(String token, String newPw, String confirm) {
        final User u = validateResetToken(token);
        checkNewPassword(newPw, confirm);
        final String hash = PasswordUtil.hash(newPw);
        Tx.run(c -> {
            userDAO.updatePassword(c, u.getId(), hash);     // đồng thời xóa token (dùng 1 lần)
            auditDAO.insert(c, u.getId(), "PASSWORD_RESET", "USER", u.getId(), null);
            return null;
        });
    }

    public void changeAvatar(long userId, InputStream in) {
        String rel;
        try {
            rel = FileUtil.saveImage(in, "avatars", AVATAR_MAX_BYTES);
        } catch (IOException e) {
            throw new BusinessException("Không lưu được ảnh, vui lòng thử lại.");
        }
        String old = getProfile(userId).getAvatar();
        userDAO.updateAvatar(userId, rel);
        if (old != null) FileUtil.delete(old);
    }

    private void checkNewPassword(String newPw, String confirm) {
        if (!ValidationUtil.isStrongPassword(newPw)) throw new BusinessException("Mật khẩu phải từ 8 ký tự, có cả chữ và số.");
        if (!newPw.equals(confirm)) throw new BusinessException("Mật khẩu nhập lại không khớp.");
    }
}
