package com.volunteerhub.service;

import com.volunteerhub.dao.AuditDAO;
import com.volunteerhub.dao.CampaignLockDAO;
import com.volunteerhub.dao.RegistrationDAO;
import com.volunteerhub.dto.CampaignRef;
import com.volunteerhub.dto.OwnCampaign;
import com.volunteerhub.dto.RegistrationView;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.RegistrationRules;
import com.volunteerhub.util.Tx;

import java.time.Instant;
import java.util.List;

/**
 * Đăng ký tham gia chiến dịch. Mọi thao tác ghi: KHÓA dòng chiến dịch trước (FOR UPDATE) rồi mới đọc/kiểm tra,
 * nên hai người cùng bấm đăng ký/duyệt khi chỉ còn 1 chỗ thì chỉ một người thành công.
 */
public class RegistrationService {
    private final RegistrationDAO regs;
    private final CampaignLockDAO locks;
    private final AuditDAO audit;
    private final NotificationService notifications;
    private final TxRunner tx;

    public RegistrationService() {
        this(new RegistrationDAO(), new CampaignLockDAO(), new AuditDAO(), new NotificationService(), Tx::run);
    }

    RegistrationService(RegistrationDAO regs, CampaignLockDAO locks, AuditDAO audit,
                        NotificationService notifications, TxRunner tx) {
        this.regs = regs;
        this.locks = locks;
        this.audit = audit;
        this.notifications = notifications;
        this.tx = tx;
    }

    // ---------------- Tình nguyện viên ----------------
    public void register(SessionUser actor, long campaignId) {
        requireRole(actor, "VOLUNTEER");
        tx.run(c -> {
            CampaignRef camp = locks.lock(c, campaignId);
            if (camp == null) throw new BusinessException("Không tìm thấy chiến dịch.");
            if (!RegistrationRules.isOpen(camp.getStatus()))
                throw new BusinessException("Chiến dịch hiện không nhận đăng ký.");
            if (camp.getEndDate() != null && camp.getEndDate().toInstant().isBefore(Instant.now()))
                throw new BusinessException("Chiến dịch đã kết thúc.");

            RegistrationView old = regs.findByCampaignAndUser(c, campaignId, actor.getId());
            String action = RegistrationRules.registerAction(old == null ? null : old.getStatus());
            if ("DUPLICATE".equals(action)) throw new BusinessException("Bạn đã đăng ký chiến dịch này rồi.");
            if ("REJECTED".equals(action))
                throw new BusinessException("Đăng ký của bạn đã bị từ chối, không thể đăng ký lại.");
            if (RegistrationRules.isFull(regs.countByStatus(c, campaignId, "APPROVED"), camp.getQuota()))
                throw new BusinessException("Chiến dịch đã đủ số lượng tình nguyện viên.");

            long id;
            if (old == null) {
                id = regs.insert(c, campaignId, actor.getId());
            } else {                                  // REACTIVATE: đăng ký lại sau khi đã hủy
                regs.setStatus(c, old.getId(), "PENDING", true);
                id = old.getId();
            }
            audit.insert(c, actor.getId(), "REGISTRATION_CREATE", "REGISTRATION", id, "campaign=" + campaignId);
            notifications.notify(c, camp.getOwnerUserId(),
                    "Có tình nguyện viên mới (" + actor.getFullName() + ") đăng ký chiến dịch #" + campaignId + ".",
                    "/org/registrations?campaignId=" + campaignId);
            return id;
        });
    }

    public void cancel(SessionUser actor, long registrationId) {
        requireRole(actor, "VOLUNTEER");
        tx.run(c -> {
            RegistrationView r0 = regs.findById(c, registrationId);
            if (r0 == null) throw new BusinessException("Không tìm thấy đăng ký.");
            if (r0.getUserId() != actor.getId()) throw new SecurityException("Không đủ quyền");   // chỉ hủy đăng ký CỦA MÌNH
            CampaignRef camp = locks.lock(c, r0.getCampaignId());
            RegistrationView r = regs.findById(c, registrationId);
            if (camp == null || !RegistrationRules.canCancel(r.getStatus(), camp.getStatus(), r.isAttended()))
                throw new BusinessException("Không thể hủy đăng ký ở trạng thái hiện tại.");
            regs.setStatus(c, registrationId, "CANCELLED", false);
            audit.insert(c, actor.getId(), "REGISTRATION_CANCEL", "REGISTRATION", registrationId, null);
            return null;
        });
    }

    public List<RegistrationView> listMine(SessionUser actor) {
        requireRole(actor, "VOLUNTEER");
        return regs.findByUser(actor.getId());
    }

    // ---------------- Tổ chức ----------------
    public List<OwnCampaign> ownCampaigns(SessionUser actor) {
        requireRole(actor, "ORG");
        return regs.findOwnCampaigns(actor.getId());
    }

    public List<RegistrationView> listForCampaign(SessionUser actor, long campaignId) {
        requireRole(actor, "ORG");
        if (!regs.isCampaignOwner(campaignId, actor.getId())) throw new SecurityException("Không đủ quyền");
        return regs.findByCampaign(campaignId);
    }

    public void approve(SessionUser actor, long registrationId) { decide(actor, registrationId, true); }

    public void reject(SessionUser actor, long registrationId) { decide(actor, registrationId, false); }

    private void decide(SessionUser actor, long registrationId, boolean approve) {
        requireRole(actor, "ORG");
        tx.run(c -> {
            RegistrationView r0 = regs.findById(c, registrationId);
            if (r0 == null) throw new BusinessException("Không tìm thấy đăng ký.");
            CampaignRef camp = locks.lock(c, r0.getCampaignId());
            if (camp == null || camp.getOwnerUserId() != actor.getId()) throw new SecurityException("Không đủ quyền");
            RegistrationView r = regs.findById(c, registrationId);          // đọc lại SAU khi đã khóa
            if (!"PENDING".equals(r.getStatus())) throw new BusinessException("Đăng ký này đã được xử lý.");
            if (!RegistrationRules.isOpen(camp.getStatus()))
                throw new BusinessException("Chiến dịch không còn nhận xử lý đăng ký.");
            if (approve && RegistrationRules.isFull(regs.countByStatus(c, camp.getId(), "APPROVED"), camp.getQuota()))
                throw new BusinessException("Đã đủ số lượng, không thể duyệt thêm.");
            regs.setStatus(c, registrationId, approve ? "APPROVED" : "REJECTED", false);
            audit.insert(c, actor.getId(), approve ? "REGISTRATION_APPROVE" : "REGISTRATION_REJECT",
                    "REGISTRATION", registrationId, "campaign=" + camp.getId());
            notifications.notify(c, r.getUserId(),
                    "Đăng ký tham gia chiến dịch #" + camp.getId() + " của bạn đã được "
                            + (approve ? "duyệt." : "từ chối."),
                    "/volunteer/registrations");
            return null;
        });
    }

    public void markAttendance(SessionUser actor, long registrationId, boolean attended) {
        requireRole(actor, "ORG");
        tx.run(c -> {
            RegistrationView r0 = regs.findById(c, registrationId);
            if (r0 == null) throw new BusinessException("Không tìm thấy đăng ký.");
            CampaignRef camp = locks.lock(c, r0.getCampaignId());
            if (camp == null || camp.getOwnerUserId() != actor.getId()) throw new SecurityException("Không đủ quyền");
            RegistrationView r = regs.findById(c, registrationId);
            if (!RegistrationRules.canMarkAttendance(r.getStatus(), camp.getStatus()))
                throw new BusinessException("Chỉ điểm danh được tình nguyện viên đã duyệt khi chiến dịch đang diễn ra.");
            regs.setAttended(c, registrationId, attended);
            audit.insert(c, actor.getId(), attended ? "ATTENDANCE_MARK" : "ATTENDANCE_UNMARK",
                    "REGISTRATION", registrationId, "campaign=" + camp.getId());
            notifications.notify(c, r.getUserId(),
                    attended ? "Bạn đã được điểm danh tham gia chiến dịch #" + camp.getId() + "."
                            : "Trạng thái điểm danh ở chiến dịch #" + camp.getId() + " đã được cập nhật.",
                    "/volunteer/registrations");
            return null;
        });
    }

    private void requireRole(SessionUser actor, String role) {
        if (actor == null || !role.equals(actor.getRole())) throw new SecurityException("Không đủ quyền");
    }
}
