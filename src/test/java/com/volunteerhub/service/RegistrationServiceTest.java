package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dao.AuditDAO;
import com.volunteerhub.dao.CampaignLockDAO;
import com.volunteerhub.dao.RegistrationDAO;
import com.volunteerhub.dto.CampaignRef;
import com.volunteerhub.dto.OwnCampaign;
import com.volunteerhub.dto.RegistrationView;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.util.BusinessException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RegistrationServiceTest {

    private static final SessionUser ADMIN = new SessionUser(1L, "Admin", "admin@vh.com", "ADMIN");
    private static final SessionUser ORG1 = new SessionUser(2L, "Nguyễn Văn Tâm", "org@vh.com", "ORG");
    private static final SessionUser ORG2 = new SessionUser(3L, "Trần Thị Lan", "org2@vh.com", "ORG");
    private static final SessionUser VOL1 = new SessionUser(4L, "Lê Minh Khoa", "vol@vh.com", "VOLUNTEER");
    private static final SessionUser VOL2 = new SessionUser(5L, "Phạm Thu Hà", "vol2@vh.com", "VOLUNTEER");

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

    private static class Fixture {
        final Map<Long, CampaignRef> campaigns = new HashMap<>();
        final Map<Long, RegistrationView> regs = new HashMap<>();
        final List<String> audits = new ArrayList<>();
        final List<String> notifs = new ArrayList<>();
        long nextRegId = 50L;

        final RegistrationService service;

        Fixture() {
            RegistrationDAO regDAO = new RegistrationDAO() {
                @Override public RegistrationView findById(Connection c, long id) { return regs.get(id); }
                @Override public RegistrationView findByCampaignAndUser(Connection c, long campaignId, long userId) {
                    for (RegistrationView r : regs.values()) {
                        if (r.getCampaignId() == campaignId && r.getUserId() == userId) return r;
                    }
                    return null;
                }
                @Override public int countByStatus(Connection c, long campaignId, String status) {
                    int cnt = 0;
                    for (RegistrationView r : regs.values()) {
                        if (r.getCampaignId() == campaignId && status.equals(r.getStatus())) cnt++;
                    }
                    return cnt;
                }
                @Override public long insert(Connection c, long campaignId, long userId) {
                    long id = nextRegId++;
                    RegistrationView v = new RegistrationView();
                    v.setId(id);
                    v.setCampaignId(campaignId);
                    v.setUserId(userId);
                    v.setStatus("PENDING");
                    v.setAttended(false);
                    regs.put(id, v);
                    return id;
                }
                @Override public void setStatus(Connection c, long id, String status, boolean resetAttended) {
                    RegistrationView v = regs.get(id);
                    v.setStatus(status);
                    if (resetAttended) v.setAttended(false);
                }
                @Override public void setAttended(Connection c, long id, boolean attended) {
                    regs.get(id).setAttended(attended);
                }
                @Override public List<RegistrationView> findByUser(long userId) {
                    List<RegistrationView> out = new ArrayList<>();
                    for (RegistrationView r : regs.values()) if (r.getUserId() == userId) out.add(r);
                    return out;
                }
                @Override public List<RegistrationView> findByCampaign(long campaignId) {
                    List<RegistrationView> out = new ArrayList<>();
                    for (RegistrationView r : regs.values()) if (r.getCampaignId() == campaignId) out.add(r);
                    return out;
                }
                @Override public boolean isCampaignOwner(long campaignId, long userId) {
                    CampaignRef c = campaigns.get(campaignId);
                    return c != null && c.getOwnerUserId() == userId;
                }
                @Override public List<OwnCampaign> findOwnCampaigns(long ownerUserId) {
                    List<OwnCampaign> out = new ArrayList<>();
                    for (CampaignRef c : campaigns.values()) {
                        if (c.getOwnerUserId() == ownerUserId) {
                            OwnCampaign o = new OwnCampaign();
                            o.setId(c.getId());
                            o.setStatus(c.getStatus());
                            o.setQuota(c.getQuota());
                            out.add(o);
                        }
                    }
                    return out;
                }
            };
            CampaignLockDAO lockDAO = new CampaignLockDAO() {
                @Override public CampaignRef lock(Connection c, long campaignId) { return campaigns.get(campaignId); }
            };
            AuditDAO auditDAO = new AuditDAO() {
                @Override public void insert(Connection c, Long userId, String action, String entity, long entityId, String detail) {
                    audits.add(action + ":" + entityId);
                }
            };
            NotificationService notifService = new NotificationService() {
                @Override public void notify(Connection c, long userId, String content, String link) {
                    notifs.add(userId + "|" + content + "|" + link);
                }
            };
            service = new RegistrationService(regDAO, lockDAO, auditDAO, notifService, DIRECT_TX);
        }

        CampaignRef addCampaign(long id, long ownerUserId, String status, int quota, Instant endDate) {
            CampaignRef c = new CampaignRef();
            c.setId(id);
            c.setOwnerUserId(ownerUserId);
            c.setStatus(status);
            c.setQuota(quota);
            c.setEndDate(endDate == null ? null : Timestamp.from(endDate));
            campaigns.put(id, c);
            return c;
        }

        RegistrationView addReg(long id, long campaignId, long userId, String status, boolean attended) {
            RegistrationView v = new RegistrationView();
            v.setId(id);
            v.setCampaignId(campaignId);
            v.setUserId(userId);
            v.setStatus(status);
            v.setAttended(attended);
            regs.put(id, v);
            return v;
        }
    }

    @Test
    void register_validInsertAndReactivateAfterCancelled() {
        Fixture f = new Fixture();
        f.addCampaign(1L, ORG1.getId(), "APPROVED", 2, Instant.now().plus(5, ChronoUnit.DAYS));

        f.service.register(VOL1, 1L);
        assertEquals(1, f.regs.size());
        assertEquals(1, f.notifs.size());
        assertTrue(f.notifs.get(0).startsWith(ORG1.getId() + "|"));
        assertTrue(f.notifs.get(0).endsWith("|/org/registrations?campaignId=1"));

        // Duplicate while PENDING must be rejected
        assertThrows(BusinessException.class, () -> f.service.register(VOL1, 1L));

        // Reactivate after CANCELLED resets status to PENDING and attended to false
        RegistrationView cancelled = f.addReg(10L, 1L, VOL2.getId(), "CANCELLED", true);
        f.service.register(VOL2, 1L);
        assertEquals("PENDING", cancelled.getStatus());
        assertFalse(cancelled.isAttended());
    }

    @Test
    void register_rejectsFullQuotaClosedExpiredRejectedAndWrongRole() {
        Fixture f = new Fixture();
        f.addCampaign(1L, ORG1.getId(), "APPROVED", 1, Instant.now().plus(5, ChronoUnit.DAYS));
        f.addReg(10L, 1L, VOL2.getId(), "APPROVED", false); // quota full: 1/1

        BusinessException fullEx = assertThrows(BusinessException.class, () -> f.service.register(VOL1, 1L));
        assertTrue(fullEx.getMessage().contains("đủ số lượng"));

        // Rejected volunteer cannot re-register even if quota available
        f.addCampaign(2L, ORG1.getId(), "APPROVED", 5, Instant.now().plus(5, ChronoUnit.DAYS));
        f.addReg(11L, 2L, VOL1.getId(), "REJECTED", false);
        assertThrows(BusinessException.class, () -> f.service.register(VOL1, 2L));

        // Closed campaign (COMPLETED)
        f.addCampaign(3L, ORG1.getId(), "COMPLETED", 5, Instant.now().plus(5, ChronoUnit.DAYS));
        assertThrows(BusinessException.class, () -> f.service.register(VOL1, 3L));

        // Expired end_date
        f.addCampaign(4L, ORG1.getId(), "ONGOING", 5, Instant.now().minus(1, ChronoUnit.DAYS));
        assertThrows(BusinessException.class, () -> f.service.register(VOL1, 4L));

        // Missing campaign
        assertThrows(BusinessException.class, () -> f.service.register(VOL1, 999L));

        // Wrong roles
        assertThrows(SecurityException.class, () -> f.service.register(null, 1L));
        assertThrows(SecurityException.class, () -> f.service.register(ORG1, 1L));
        assertThrows(SecurityException.class, () -> f.service.register(ADMIN, 1L));
    }

    @Test
    void cancel_allowsUnattendedOpen_blocksAttendedCompletedAndForeignIdor() {
        Fixture f = new Fixture();
        f.addCampaign(1L, ORG1.getId(), "ONGOING", 10, Instant.now().plus(2, ChronoUnit.DAYS));
        f.addCampaign(2L, ORG1.getId(), "COMPLETED", 10, Instant.now().minus(2, ChronoUnit.DAYS));

        RegistrationView pending = f.addReg(20L, 1L, VOL1.getId(), "PENDING", false);
        f.addReg(21L, 1L, VOL1.getId(), "APPROVED", true); // already attended!
        f.addReg(22L, 2L, VOL1.getId(), "APPROVED", false); // completed campaign

        f.service.cancel(VOL1, 20L);
        assertEquals("CANCELLED", pending.getStatus());
        assertTrue(f.audits.contains("REGISTRATION_CANCEL:20"));

        // Attended registration CANNOT be cancelled
        assertThrows(BusinessException.class, () -> f.service.cancel(VOL1, 21L));
        // Completed campaign registration CANNOT be cancelled
        assertThrows(BusinessException.class, () -> f.service.cancel(VOL1, 22L));
        // IDOR: VOL2 trying to cancel VOL1's registration -> SecurityException
        assertThrows(SecurityException.class, () -> f.service.cancel(VOL2, 21L));
        // Missing registration
        assertThrows(BusinessException.class, () -> f.service.cancel(VOL1, 999L));
        // Wrong role
        assertThrows(SecurityException.class, () -> f.service.cancel(ORG1, 20L));
    }

    @Test
    void approveAndReject_enforceQuotaOwnerStatusAndNotifyVolunteer() {
        Fixture f = new Fixture();
        f.addCampaign(1L, ORG1.getId(), "APPROVED", 1, Instant.now().plus(5, ChronoUnit.DAYS));
        f.addCampaign(2L, ORG1.getId(), "COMPLETED", 5, Instant.now().minus(1, ChronoUnit.DAYS));

        RegistrationView r1 = f.addReg(30L, 1L, VOL1.getId(), "PENDING", false);
        RegistrationView r2 = f.addReg(31L, 1L, VOL2.getId(), "PENDING", false);
        f.addReg(32L, 2L, VOL1.getId(), "PENDING", false);

        // First approve succeeds (0 -> 1 of quota 1)
        f.service.approve(ORG1, 30L);
        assertEquals("APPROVED", r1.getStatus());
        assertTrue(f.notifs.stream().anyMatch(n -> n.startsWith(VOL1.getId() + "|") && n.contains("duyệt")));

        // Second approve blocked because quota is now full (1 == 1)
        BusinessException fullEx = assertThrows(BusinessException.class, () -> f.service.approve(ORG1, 31L));
        assertTrue(fullEx.getMessage().contains("đủ số lượng"));

        // Reject still works on PENDING r2
        f.service.reject(ORG1, 31L);
        assertEquals("REJECTED", r2.getStatus());
        assertTrue(f.notifs.stream().anyMatch(n -> n.startsWith(VOL2.getId() + "|") && n.contains("từ chối")));

        // Already processed -> BusinessException
        assertThrows(BusinessException.class, () -> f.service.approve(ORG1, 30L));
        // Closed campaign -> BusinessException
        assertThrows(BusinessException.class, () -> f.service.approve(ORG1, 32L));
        // Foreign ORG -> SecurityException (IDOR)
        assertThrows(SecurityException.class, () -> f.service.approve(ORG2, 30L));
        assertThrows(SecurityException.class, () -> f.service.reject(ORG2, 31L));
        // Wrong role
        assertThrows(SecurityException.class, () -> f.service.approve(VOL1, 30L));
    }

    @Test
    void markAttendance_onlyApprovedOnOngoingAndOwnerOrg() {
        Fixture f = new Fixture();
        f.addCampaign(1L, ORG1.getId(), "ONGOING", 10, Instant.now().plus(2, ChronoUnit.DAYS));
        f.addCampaign(2L, ORG1.getId(), "APPROVED", 10, Instant.now().plus(2, ChronoUnit.DAYS));

        RegistrationView approvedOngoing = f.addReg(40L, 1L, VOL1.getId(), "APPROVED", false);
        f.addReg(41L, 1L, VOL2.getId(), "PENDING", false);
        f.addReg(42L, 2L, VOL1.getId(), "APPROVED", false);

        f.service.markAttendance(ORG1, 40L, true);
        assertTrue(approvedOngoing.isAttended());
        assertTrue(f.audits.contains("ATTENDANCE_MARK:40"));

        f.service.markAttendance(ORG1, 40L, false);
        assertFalse(approvedOngoing.isAttended());
        assertTrue(f.audits.contains("ATTENDANCE_UNMARK:40"));

        assertThrows(BusinessException.class, () -> f.service.markAttendance(ORG1, 41L, true));
        assertThrows(BusinessException.class, () -> f.service.markAttendance(ORG1, 42L, true));
        assertThrows(SecurityException.class, () -> f.service.markAttendance(ORG2, 40L, true));
        assertThrows(SecurityException.class, () -> f.service.markAttendance(VOL1, 40L, true));
        assertThrows(BusinessException.class, () -> f.service.markAttendance(ORG1, 999L, true));
    }

    @Test
    void listMethods_enforceRoleAndOwnership() {
        Fixture f = new Fixture();
        f.addCampaign(1L, ORG1.getId(), "APPROVED", 10, Instant.now().plus(2, ChronoUnit.DAYS));
        f.addReg(60L, 1L, VOL1.getId(), "APPROVED", false);

        assertEquals(1, f.service.listMine(VOL1).size());
        assertThrows(SecurityException.class, () -> f.service.listMine(ORG1));

        assertEquals(1, f.service.ownCampaigns(ORG1).size());
        assertThrows(SecurityException.class, () -> f.service.ownCampaigns(VOL1));

        assertEquals(1, f.service.listForCampaign(ORG1, 1L).size());
        assertThrows(SecurityException.class, () -> f.service.listForCampaign(ORG2, 1L));
        assertThrows(SecurityException.class, () -> f.service.listForCampaign(ADMIN, 1L));
    }
}
