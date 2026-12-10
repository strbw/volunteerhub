package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dao.AuditDAO;
import com.volunteerhub.dao.CampaignDAO;
import com.volunteerhub.dao.CategoryDAO;
import com.volunteerhub.dao.OrganizationDAO;
import com.volunteerhub.dto.PageResult;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.Campaign;
import com.volunteerhub.model.Category;
import com.volunteerhub.model.Organization;
import com.volunteerhub.util.BusinessException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CampaignServiceTest {

    private static final SessionUser ADMIN = new SessionUser(1L, "Quản trị viên", "admin@vh.com", "ADMIN");
    private static final SessionUser ORG1 = new SessionUser(2L, "Nguyễn Văn Tâm", "org@vh.com", "ORG");
    private static final SessionUser ORG2 = new SessionUser(3L, "Trần Thị Lan", "org2@vh.com", "ORG");
    private static final SessionUser VOL1 = new SessionUser(4L, "Lê Minh Khoa", "vol@vh.com", "VOLUNTEER");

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
        final Map<Long, Campaign> campaigns = new HashMap<>();
        final Map<Long, Organization> orgsByUser = new HashMap<>();
        final Map<Long, Long> ownerUserByOrg = new HashMap<>();
        final List<Category> categories = new ArrayList<>(List.of(new Category(1L, "Giáo dục"), new Category(2L, "Môi trường")));
        final List<String> audits = new ArrayList<>();
        final List<String> notifs = new ArrayList<>();
        long nextId = 100L;
        String lastAdminStatusFilter = "UNSET";
        List<String> lastSearchStatuses;
        int searchCalls;
        long totalSearchCount;
        List<Campaign> searchResults = List.of();

        final CampaignService service;

        Fixture() {
            Organization o1 = new Organization();
            o1.setId(1L);
            o1.setUserId(ORG1.getId());
            o1.setOrgName("Quỹ Nụ Cười Xanh");
            o1.setVerified(true);
            orgsByUser.put(ORG1.getId(), o1);
            ownerUserByOrg.put(1L, ORG1.getId());

            Organization o2 = new Organization();
            o2.setId(2L);
            o2.setUserId(ORG2.getId());
            o2.setOrgName("CLB Trái Tim Hồng");
            o2.setVerified(true);
            orgsByUser.put(ORG2.getId(), o2);
            ownerUserByOrg.put(2L, ORG2.getId());

            CampaignDAO campaignDAO = new CampaignDAO() {
                @Override public Campaign findById(long id) { return campaigns.get(id); }
                @Override public List<Campaign> findByOrgId(long orgId) {
                    List<Campaign> out = new ArrayList<>();
                    for (Campaign c : campaigns.values()) if (c.getOrgId() == orgId) out.add(c);
                    return out;
                }
                @Override public List<Campaign> findAllForAdmin(String statusFilter) {
                    lastAdminStatusFilter = statusFilter;
                    return new ArrayList<>(campaigns.values());
                }
                @Override public long countSearch(List<String> statuses, String keyword, Long categoryId, String location) {
                    lastSearchStatuses = statuses;
                    return totalSearchCount;
                }
                @Override public List<Campaign> search(List<String> statuses, String keyword, Long categoryId, String location, int limit, int offset) {
                    searchCalls++;
                    lastSearchStatuses = statuses;
                    return searchResults;
                }
                @Override public long insert(Connection c, Campaign x) {
                    long id = nextId++;
                    x.setId(id);
                    campaigns.put(id, x);
                    return id;
                }
                @Override public int update(Connection c, Campaign x) {
                    campaigns.put(x.getId(), x);
                    return 1;
                }
                @Override public int updateStatus(Connection c, long id, String status, String rejectReason) {
                    Campaign existing = campaigns.get(id);
                    existing.setStatus(status);
                    existing.setRejectReason(rejectReason);
                    return 1;
                }
            };
            OrganizationDAO orgDAO = new OrganizationDAO() {
                @Override public Organization findByUserId(long userId) { return orgsByUser.get(userId); }
                @Override public Long findUserIdByOrgId(Connection c, long orgId) { return ownerUserByOrg.get(orgId); }
            };
            CategoryDAO categoryDAO = new CategoryDAO() {
                @Override public List<Category> findAll() { return categories; }
            };
            AuditDAO auditDAO = new AuditDAO() {
                @Override public void insert(Connection c, Long userId, String action, String entity, long entityId, String detail) {
                    audits.add(action + ":" + entityId + ":" + detail);
                }
            };
            NotificationService notifService = new NotificationService() {
                @Override public void notify(Connection c, long userId, String content, String link) {
                    notifs.add(userId + "|" + content + "|" + link);
                }
            };
            service = new CampaignService(campaignDAO, orgDAO, categoryDAO, auditDAO, notifService, DIRECT_TX);
        }

        Campaign addCampaign(long id, long orgId, String status) {
            Campaign c = validInput();
            c.setId(id);
            c.setOrgId(orgId);
            c.setStatus(status);
            campaigns.put(id, c);
            return c;
        }
    }

    private static Campaign validInput() {
        Campaign c = new Campaign();
        c.setTitle("  Dọn rác bãi biển  ");
        c.setCategoryId(2L);
        c.setLocation("  Quy Nhơn  ");
        c.setDescription("  Mô tả chi tiết  ");
        c.setStartDate(CampaignService.parseVietnamDateTime("2026-12-10T08:00", "ngày bắt đầu"));
        c.setEndDate(CampaignService.parseVietnamDateTime("2026-12-12T17:00", "ngày kết thúc"));
        c.setQuota(20);
        c.setGoalAmount(new BigDecimal("5000000"));
        return c;
    }

    @Test
    void validateCampaignInput_validAndSameDayBoundary() {
        Timestamp start = CampaignService.parseVietnamDateTime("2026-12-10T08:00", "ngày bắt đầu");
        Timestamp endSame = CampaignService.parseVietnamDateTime("2026-12-10T08:00", "ngày kết thúc");
        Timestamp endAfter = CampaignService.parseVietnamDateTime("2026-12-12T17:00", "ngày kết thúc");

        assertDoesNotThrow(() -> CampaignService.validateCampaignInput(
                "Dọn rác bãi biển", "Quy Nhơn", "Mô tả", start, endSame, 20, new BigDecimal("5000000")));
        assertDoesNotThrow(() -> CampaignService.validateCampaignInput(
                "Dọn rác bãi biển", "Quy Nhơn", null, start, endAfter, 1, BigDecimal.ZERO));
    }

    @Test
    void validateCampaignInput_rejectsBlankTitleAndInvalidDatesAndLengthBounds() {
        Timestamp start = CampaignService.parseVietnamDateTime("2026-12-10T08:00", "ngày bắt đầu");
        Timestamp endBefore = CampaignService.parseVietnamDateTime("2026-12-09T08:00", "ngày kết thúc");

        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "   ", "Quy Nhơn", "", start, start, 10, BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "a".repeat(201), "Quy Nhơn", "", start, start, 10, BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "Chiến dịch", "   ", "", start, start, 10, BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "Chiến dịch", "b".repeat(256), "", start, start, 10, BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "Chiến dịch", "Quy Nhơn", "c".repeat(5001), start, start, 10, BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "Chiến dịch", "Quy Nhơn", "", null, start, 10, BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "Chiến dịch", "Quy Nhơn", "", start, endBefore, 10, BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "Chiến dịch", "Quy Nhơn", "", start, start, 0, BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "Chiến dịch", "Quy Nhơn", "", start, start, 10, new BigDecimal("-1")));
        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "Chiến dịch", "Quy Nhơn", "", start, start, 10, new BigDecimal("1000000000000000")));
    }

    @Test
    void parseQuota_rejectsZeroNegativeAndText() {
        assertEquals(20, CampaignService.parseQuota("20"));
        assertThrows(BusinessException.class, () -> CampaignService.parseQuota("0"));
        assertThrows(BusinessException.class, () -> CampaignService.parseQuota("-5"));
        assertThrows(BusinessException.class, () -> CampaignService.parseQuota("abc"));
        assertThrows(BusinessException.class, () -> CampaignService.parseQuota(""));
    }

    @Test
    void parseGoalAmount_handlesZeroValidAndOverflow() {
        assertEquals(BigDecimal.ZERO, CampaignService.parseGoalAmount(""));
        assertEquals(BigDecimal.ZERO, CampaignService.parseGoalAmount(null));
        assertEquals(new BigDecimal("5000000"), CampaignService.parseGoalAmount("5000000"));
        assertEquals(CampaignService.MAX_GOAL_AMOUNT, CampaignService.parseGoalAmount("999999999999999"));
        assertThrows(BusinessException.class, () -> CampaignService.parseGoalAmount("-1000"));
        assertThrows(BusinessException.class, () -> CampaignService.parseGoalAmount("100.5"));
        assertThrows(BusinessException.class, () -> CampaignService.parseGoalAmount("abc"));
        assertThrows(BusinessException.class, () -> CampaignService.parseGoalAmount("1000000000000000"));
    }

    @Test
    void vietnamDateTime_roundTripExactAndDateOnly() {
        Timestamp ts = CampaignService.parseVietnamDateTime("2026-12-15T14:30", "ngày bắt đầu");
        assertEquals("2026-12-15T14:30", CampaignService.formatVietnamDateTime(ts));
        Timestamp dateOnly = CampaignService.parseVietnamDateTime("2026-12-15", "ngày bắt đầu");
        assertEquals("2026-12-15T00:00", CampaignService.formatVietnamDateTime(dateOnly));
        assertEquals("", CampaignService.formatVietnamDateTime(null));
        assertThrows(BusinessException.class, () -> CampaignService.parseVietnamDateTime("", "ngày bắt đầu"));
        assertThrows(BusinessException.class, () -> CampaignService.parseVietnamDateTime("not-a-date", "ngày bắt đầu"));
    }

    @Test
    void normalizePage_clampsOutOfRangePages() {
        assertEquals(1, CampaignService.normalizePage(0, 20, 6));
        assertEquals(1, CampaignService.normalizePage(-1, 20, 6));
        assertEquals(2, CampaignService.normalizePage(2, 20, 6));
        assertEquals(4, CampaignService.normalizePage(9999, 20, 6));
        assertEquals(1, CampaignService.normalizePage(5, 0, 6));
        assertEquals(1, CampaignService.normalizePage(2, 5, 0));
    }

    @Test
    void statusTransitionAndVisibilityRules() {
        assertTrue(CampaignService.canEdit("DRAFT"));
        assertTrue(CampaignService.canEdit("REJECTED"));
        assertFalse(CampaignService.canEdit("PENDING"));
        assertFalse(CampaignService.canEdit("APPROVED"));

        assertTrue(CampaignService.canSubmit("DRAFT"));
        assertTrue(CampaignService.canSubmit("REJECTED"));
        assertFalse(CampaignService.canSubmit("APPROVED"));

        assertTrue(CampaignService.canCancel("DRAFT"));
        assertTrue(CampaignService.canCancel("PENDING"));
        assertTrue(CampaignService.canCancel("APPROVED"));
        assertFalse(CampaignService.canCancel("COMPLETED"));
        assertFalse(CampaignService.canCancel("CANCELLED"));
        assertFalse(CampaignService.canCancel(null));

        assertTrue(CampaignService.isPubliclyVisible("APPROVED"));
        assertTrue(CampaignService.isPubliclyVisible("ONGOING"));
        assertTrue(CampaignService.isPubliclyVisible("COMPLETED"));
        assertFalse(CampaignService.isPubliclyVisible("DRAFT"));
        assertFalse(CampaignService.isPubliclyVisible("PENDING"));
        assertFalse(CampaignService.isPubliclyVisible("REJECTED"));
        assertFalse(CampaignService.isPubliclyVisible("CANCELLED"));
        assertFalse(CampaignService.isPubliclyVisible(null));
    }

    @Test
    void create_verifiedOrgCreatesDraftAndLogsAudit() {
        Fixture f = new Fixture();
        Campaign input = validInput();
        input.setDescription("   ");

        long id = f.service.create(ORG1, input);

        Campaign saved = f.campaigns.get(id);
        assertNotNull(saved);
        assertEquals("DRAFT", saved.getStatus());
        assertEquals(1L, saved.getOrgId());
        assertEquals("Dọn rác bãi biển", saved.getTitle());
        assertEquals("Quy Nhơn", saved.getLocation());
        assertNull(saved.getDescription());
        assertNull(saved.getBanner());
        assertEquals(1, f.audits.size());
        assertTrue(f.audits.get(0).startsWith("CAMPAIGN_CREATE:" + id));
    }

    @Test
    void create_rejectsWrongRoleUnverifiedOrgAndUnknownCategory() {
        Fixture f = new Fixture();
        assertThrows(SecurityException.class, () -> f.service.create(null, validInput()));
        assertThrows(SecurityException.class, () -> f.service.create(VOL1, validInput()));
        assertThrows(SecurityException.class, () -> f.service.create(ADMIN, validInput()));

        f.orgsByUser.get(ORG1.getId()).setVerified(false);
        assertThrows(BusinessException.class, () -> f.service.create(ORG1, validInput()));

        f.orgsByUser.get(ORG1.getId()).setVerified(true);
        assertThrows(BusinessException.class, () -> f.service.create(ORG1, null));

        Campaign badCat = validInput();
        badCat.setCategoryId(999L);
        assertThrows(BusinessException.class, () -> f.service.create(ORG1, badCat));
    }

    @Test
    void editAndUpdate_enforceOwnershipAndEditableStatuses() {
        Fixture f = new Fixture();
        f.addCampaign(10L, 1L, "DRAFT");
        f.addCampaign(11L, 1L, "APPROVED");

        Campaign editable = f.service.getForOrgEdit(ORG1, 10L);
        assertEquals(10L, editable.getId());

        assertThrows(SecurityException.class, () -> f.service.getForOrgEdit(ORG2, 10L));
        assertThrows(BusinessException.class, () -> f.service.getForOrgEdit(ORG1, 11L));
        assertThrows(BusinessException.class, () -> f.service.getForOrgEdit(ORG1, 0L));
        assertThrows(BusinessException.class, () -> f.service.getForOrgEdit(ORG1, 999L));

        Campaign updated = validInput();
        updated.setTitle("Tên mới");
        f.service.update(ORG1, 10L, updated);
        assertEquals("Tên mới", f.campaigns.get(10L).getTitle());
        assertTrue(f.audits.stream().anyMatch(a -> a.startsWith("CAMPAIGN_UPDATE:10")));

        assertThrows(SecurityException.class, () -> f.service.update(ORG2, 10L, validInput()));
        assertThrows(BusinessException.class, () -> f.service.update(ORG1, 11L, validInput()));
    }

    @Test
    void submitAndCancel_transitionStatusesAndBlockInvalidStates() {
        Fixture f = new Fixture();
        Campaign rejected = f.addCampaign(20L, 1L, "REJECTED");
        rejected.setRejectReason("Thiếu kế hoạch");
        f.addCampaign(21L, 1L, "APPROVED");
        f.addCampaign(22L, 1L, "COMPLETED");

        f.service.submitForApproval(ORG1, 20L);
        assertEquals("PENDING", f.campaigns.get(20L).getStatus());
        assertNull(f.campaigns.get(20L).getRejectReason());

        assertThrows(BusinessException.class, () -> f.service.submitForApproval(ORG1, 21L));
        assertThrows(SecurityException.class, () -> f.service.submitForApproval(ORG2, 20L));

        f.service.cancel(ORG1, 21L);
        assertEquals("CANCELLED", f.campaigns.get(21L).getStatus());
        assertThrows(BusinessException.class, () -> f.service.cancel(ORG1, 21L));
        assertThrows(BusinessException.class, () -> f.service.cancel(ORG1, 22L));
        assertThrows(SecurityException.class, () -> f.service.cancel(ORG2, 20L));
    }

    @Test
    void adminApproveAndReject_updateStatusAuditAndNotifyOwner() {
        Fixture f = new Fixture();
        f.addCampaign(30L, 1L, "PENDING");
        f.addCampaign(31L, 1L, "PENDING");
        f.addCampaign(32L, 1L, "DRAFT");

        f.service.approve(ADMIN, 30L);
        assertEquals("APPROVED", f.campaigns.get(30L).getStatus());
        assertEquals(1, f.notifs.size());
        assertTrue(f.notifs.get(0).startsWith(ORG1.getId() + "|"));
        assertTrue(f.notifs.get(0).endsWith("|/org/campaigns"));

        f.service.reject(ADMIN, 31L, "  Nội dung chưa rõ ràng  ");
        assertEquals("REJECTED", f.campaigns.get(31L).getStatus());
        assertEquals("Nội dung chưa rõ ràng", f.campaigns.get(31L).getRejectReason());
        assertEquals(2, f.notifs.size());
        assertTrue(f.notifs.get(1).endsWith("|/org/campaigns/edit?id=31"));

        assertThrows(BusinessException.class, () -> f.service.reject(ADMIN, 31L, "   "));
        assertThrows(BusinessException.class, () -> f.service.reject(ADMIN, 31L, "x".repeat(501)));
        assertThrows(BusinessException.class, () -> f.service.approve(ADMIN, 32L));
        assertThrows(BusinessException.class, () -> f.service.approve(ADMIN, 999L));
        assertThrows(SecurityException.class, () -> f.service.approve(ORG1, 30L));
        assertThrows(SecurityException.class, () -> f.service.reject(VOL1, 31L, "Lý do"));
    }

    @Test
    void listByOrg_listForAdmin_searchPublic_andGetPublicDetail() {
        Fixture f = new Fixture();
        Campaign approved = f.addCampaign(1L, 1L, "APPROVED");
        f.addCampaign(5L, 1L, "DRAFT");

        assertEquals(2, f.service.listByOrg(ORG1).size());
        assertThrows(SecurityException.class, () -> f.service.listByOrg(VOL1));

        f.service.listForAdmin(ADMIN, "PENDING");
        assertEquals("PENDING", f.lastAdminStatusFilter);
        f.service.listForAdmin(ADMIN, "INVALID_STATUS");
        assertNull(f.lastAdminStatusFilter);
        assertThrows(SecurityException.class, () -> f.service.listForAdmin(ORG1, null));

        // searchPublic ignores private status filter and skips search query when count is 0
        f.totalSearchCount = 0;
        PageResult<Campaign> empty = f.service.searchPublic("sách", null, "", "DRAFT", 99, 6);
        assertEquals(CampaignService.PUBLIC_STATUSES, f.lastSearchStatuses);
        assertEquals(1, empty.getPage());
        assertEquals(0, empty.getTotalItems());
        assertEquals(0, f.searchCalls);

        f.totalSearchCount = 1;
        f.searchResults = List.of(approved);
        PageResult<Campaign> filtered = f.service.searchPublic("", 2L, "Quy Nhơn", "APPROVED", 1, 6);
        assertEquals(List.of("APPROVED"), f.lastSearchStatuses);
        assertEquals(1, filtered.getItems().size());
        assertEquals(1, f.searchCalls);

        assertNotNull(f.service.getPublicDetail(1L));
        assertNull(f.service.getPublicDetail(5L));
        assertNull(f.service.getPublicDetail(0L));
        assertNull(f.service.getPublicDetail(999L));
    }
}
