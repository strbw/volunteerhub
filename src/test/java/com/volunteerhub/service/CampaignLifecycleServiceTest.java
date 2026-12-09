package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dao.AuditDAO;
import com.volunteerhub.dao.CampaignLockDAO;
import com.volunteerhub.dto.CampaignRef;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.util.BusinessException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CampaignLifecycleServiceTest {

    private static final SessionUser ADMIN = new SessionUser(1L, "Admin", "admin@vh.com", "ADMIN");
    private static final SessionUser ORG1 = new SessionUser(2L, "Org 1", "org@vh.com", "ORG");
    private static final SessionUser ORG2 = new SessionUser(3L, "Org 2", "org2@vh.com", "ORG");
    private static final SessionUser VOL1 = new SessionUser(4L, "Vol 1", "vol@vh.com", "VOLUNTEER");

    private static final Connection FAKE_CONN = (Connection) Proxy.newProxyInstance(
            Connection.class.getClassLoader(),
            new Class<?>[] { Connection.class },
            (proxy, method, args) -> null);

    private static final TxRunner DIRECT_TX = new TxRunner() {
        @Override
        public <T> T run(com.volunteerhub.util.Tx.Work<T> work) {
            try {
                return work.run(FAKE_CONN);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    };

    private static CampaignRef camp(long id, long ownerUserId, String status) {
        CampaignRef ref = new CampaignRef();
        ref.setId(id);
        ref.setOwnerUserId(ownerUserId);
        ref.setStatus(status);
        return ref;
    }

    @Test
    void start_ownerOrgTransitionsApprovedToOngoingAndLogsAudit() {
        CampaignRef ref = camp(1L, ORG1.getId(), "APPROVED");
        List<String> audits = new ArrayList<>();
        CampaignLockDAO locks = new CampaignLockDAO() {
            @Override public CampaignRef lock(Connection c, long campaignId) { return campaignId == 1L ? ref : null; }
            @Override public int changeStatus(Connection c, long campaignId, String from, String to) {
                if (!from.equals(ref.getStatus())) return 0;
                ref.setStatus(to);
                return 1;
            }
        };
        AuditDAO audit = new AuditDAO() {
            @Override public void insert(Connection c, Long userId, String action, String entity, long entityId, String detail) {
                audits.add(action + ":" + detail);
            }
        };

        CampaignLifecycleService service = new CampaignLifecycleService(locks, audit, DIRECT_TX);
        service.start(ORG1, 1L);

        assertEquals("ONGOING", ref.getStatus());
        assertEquals(List.of("CAMPAIGN_START:APPROVED -> ONGOING"), audits);

        // Calling start again on ONGOING must fail
        assertThrows(BusinessException.class, () -> service.start(ORG1, 1L));
    }

    @Test
    void complete_ownerOrgTransitionsOngoingToCompletedAndLogsAudit() {
        CampaignRef ref = camp(2L, ORG1.getId(), "ONGOING");
        List<String> audits = new ArrayList<>();
        CampaignLockDAO locks = new CampaignLockDAO() {
            @Override public CampaignRef lock(Connection c, long campaignId) { return campaignId == 2L ? ref : null; }
            @Override public int changeStatus(Connection c, long campaignId, String from, String to) {
                if (!from.equals(ref.getStatus())) return 0;
                ref.setStatus(to);
                return 1;
            }
        };
        AuditDAO audit = new AuditDAO() {
            @Override public void insert(Connection c, Long userId, String action, String entity, long entityId, String detail) {
                audits.add(action + ":" + detail);
            }
        };

        CampaignLifecycleService service = new CampaignLifecycleService(locks, audit, DIRECT_TX);
        service.complete(ORG1, 2L);

        assertEquals("COMPLETED", ref.getStatus());
        assertEquals(List.of("CAMPAIGN_COMPLETE:ONGOING -> COMPLETED"), audits);
        assertThrows(BusinessException.class, () -> service.complete(ORG1, 2L));
    }

    @Test
    void startAndComplete_rejectWrongRoleForeignOwnerAndMissingCampaign() {
        CampaignRef ref = camp(1L, ORG1.getId(), "APPROVED");
        CampaignLockDAO locks = new CampaignLockDAO() {
            @Override public CampaignRef lock(Connection c, long campaignId) { return campaignId == 1L ? ref : null; }
            @Override public int changeStatus(Connection c, long campaignId, String from, String to) { return 0; }
        };
        CampaignLifecycleService service = new CampaignLifecycleService(locks, new AuditDAO(), DIRECT_TX);

        assertThrows(SecurityException.class, () -> service.start(null, 1L));
        assertThrows(SecurityException.class, () -> service.start(VOL1, 1L));
        assertThrows(SecurityException.class, () -> service.start(ADMIN, 1L));
        assertThrows(SecurityException.class, () -> service.start(ORG2, 1L));
        assertThrows(SecurityException.class, () -> service.complete(ORG2, 1L));
        assertThrows(BusinessException.class, () -> service.start(ORG1, 999L));
        assertThrows(BusinessException.class, () -> service.complete(ORG1, 999L));
    }
}
