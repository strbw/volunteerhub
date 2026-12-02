package com.volunteerhub.service;

import com.volunteerhub.dao.AuditDAO;
import com.volunteerhub.dao.OrganizationDAO;
import com.volunteerhub.dao.UserDAO;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.User;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.Tx;

import java.util.List;

public class AdminUserService {
    private final UserDAO userDAO = new UserDAO();
    private final OrganizationDAO orgDAO = new OrganizationDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    public List<User> listUsers(SessionUser actor) {
        requireAdmin(actor);
        return userDAO.findAll();
    }

    /** action: lock | unlock | approve */
    public void changeStatus(SessionUser actor, long targetId, String action) {
        requireAdmin(actor);
        final User t = userDAO.findById(targetId);
        if (t == null) throw new BusinessException("Không tìm thấy người dùng.");
        if (t.getId() == actor.getId()) throw new BusinessException("Không thể tự thay đổi tài khoản của mình.");
        if ("ADMIN".equals(t.getRole())) throw new BusinessException("Không thể thay đổi tài khoản quản trị viên.");

        final String newStatus;
        final boolean approveOrg;
        switch (action == null ? "" : action) {
            case "lock":
                if (!"ACTIVE".equals(t.getStatus())) throw new BusinessException("Chỉ khóa được tài khoản đang hoạt động.");
                newStatus = "LOCKED"; approveOrg = false; break;
            case "unlock":
                if (!"LOCKED".equals(t.getStatus())) throw new BusinessException("Tài khoản này không bị khóa.");
                newStatus = "ACTIVE"; approveOrg = false; break;
            case "approve":
                if (!"PENDING".equals(t.getStatus())) throw new BusinessException("Tài khoản này không chờ duyệt.");
                newStatus = "ACTIVE"; approveOrg = true; break;
            default:
                throw new BusinessException("Hành động không hợp lệ.");
        }
        Tx.run(c -> {
            userDAO.setStatus(c, t.getId(), newStatus);
            if (approveOrg && "ORG".equals(t.getRole())) orgDAO.setVerified(c, t.getId(), true);
            auditDAO.insert(c, actor.getId(), "USER_" + action.toUpperCase(), "USER", t.getId(), t.getEmail());
            return null;
        });
    }

    /** Kiểm tra quyền ở cả Service (không chỉ ở Filter). */
    private void requireAdmin(SessionUser actor) {
        if (actor == null || !"ADMIN".equals(actor.getRole())) throw new SecurityException("Không đủ quyền");
    }
}
