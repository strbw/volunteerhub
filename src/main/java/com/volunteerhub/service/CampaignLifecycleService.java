package com.volunteerhub.service;

import com.volunteerhub.dao.AuditDAO;
import com.volunteerhub.dao.CampaignLockDAO;
import com.volunteerhub.dto.CampaignRef;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.Tx;

/** Vòng đời sau khi được duyệt: APPROVED -> ONGOING -> COMPLETED, do tổ chức chủ chiến dịch thực hiện. */
public class CampaignLifecycleService {
    private final CampaignLockDAO locks;
    private final AuditDAO audit;
    private final TxRunner tx;

    public CampaignLifecycleService() {
        this(new CampaignLockDAO(), new AuditDAO(), Tx::run);
    }

    CampaignLifecycleService(CampaignLockDAO locks, AuditDAO audit, TxRunner tx) {
        this.locks = locks;
        this.audit = audit;
        this.tx = tx;
    }

    public void start(SessionUser actor, long campaignId) {
        transition(actor, campaignId, "APPROVED", "ONGOING", "CAMPAIGN_START",
                "Chỉ bắt đầu được chiến dịch đã được duyệt.");
    }

    public void complete(SessionUser actor, long campaignId) {
        transition(actor, campaignId, "ONGOING", "COMPLETED", "CAMPAIGN_COMPLETE",
                "Chỉ hoàn thành được chiến dịch đang diễn ra.");
    }

    private void transition(SessionUser actor, long campaignId, String from, String to, String action, String errMsg) {
        if (actor == null || !"ORG".equals(actor.getRole())) throw new SecurityException("Không đủ quyền");
        tx.run(c -> {
            CampaignRef camp = locks.lock(c, campaignId);
            if (camp == null) throw new BusinessException("Không tìm thấy chiến dịch.");
            if (camp.getOwnerUserId() != actor.getId()) throw new SecurityException("Không đủ quyền");
            if (locks.changeStatus(c, campaignId, from, to) != 1) throw new BusinessException(errMsg);
            audit.insert(c, actor.getId(), action, "CAMPAIGN", campaignId, from + " -> " + to);
            return null;
        });
    }
}
