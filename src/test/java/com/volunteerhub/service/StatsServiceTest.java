package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dao.FinanceCampaignDAO;
import com.volunteerhub.dao.RegistrationDAO;
import com.volunteerhub.dao.StatsDAO;
import com.volunteerhub.dto.AdminStats;
import com.volunteerhub.dto.CampaignStatRow;
import com.volunteerhub.dto.FinanceExportRow;
import com.volunteerhub.dto.MonthlyFinanceStat;
import com.volunteerhub.dto.OrgStats;
import com.volunteerhub.dto.RegistrationView;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.FinanceCampaign;
import com.volunteerhub.util.BusinessException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StatsServiceTest {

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

    private static FinanceCampaign campaign(long id, long ownerId, String title) {
        FinanceCampaign fc = new FinanceCampaign();
        fc.setId(id);
        fc.setOwnerId(ownerId);
        fc.setTitle(title);
        fc.setStatus("ONGOING");
        fc.setGoalAmount(new BigDecimal("10000000"));
        return fc;
    }

    @Test
    void calculateAttendanceRate_handlesZeroAndBounds() {
        assertEquals(0, StatsService.calculateAttendanceRate(0, 0));
        assertEquals(0, StatsService.calculateAttendanceRate(5, 0));
        assertEquals(0, StatsService.calculateAttendanceRate(-1, 10));
        assertEquals(50, StatsService.calculateAttendanceRate(10, 20));
        assertEquals(67, StatsService.calculateAttendanceRate(2, 3));
        assertEquals(100, StatsService.calculateAttendanceRate(15, 10));
    }

    @Test
    void buildMonthlySeries_fillsMissingMonthsInChronologicalOrder() {
        List<MonthlyFinanceStat> series = StatsService.buildMonthlySeries(
                YearMonth.of(2026, 12),
                3,
                Map.of("2026-10", new BigDecimal("1000000"), "2026-12", new BigDecimal("2500000")),
                Map.of("2026-11", new BigDecimal("400000")));

        assertEquals(3, series.size());
        assertEquals("2026-10", series.get(0).getMonth());
        assertEquals("10/2026", series.get(0).getLabel());
        assertEquals(new BigDecimal("1000000"), series.get(0).getDonationsConfirmed());
        assertEquals(BigDecimal.ZERO, series.get(0).getExpenses());

        assertEquals("2026-11", series.get(1).getMonth());
        assertEquals(BigDecimal.ZERO, series.get(1).getDonationsConfirmed());
        assertEquals(new BigDecimal("400000"), series.get(1).getExpenses());

        assertEquals("2026-12", series.get(2).getMonth());
        assertEquals(new BigDecimal("2500000"), series.get(2).getDonationsConfirmed());

        // Null maps & months <= 0 fallback to 1 month with zero values
        List<MonthlyFinanceStat> fallback = StatsService.buildMonthlySeries(YearMonth.of(2026, 12), 0, null, null);
        assertEquals(1, fallback.size());
        assertEquals(BigDecimal.ZERO, fallback.get(0).getDonationsConfirmed());
        assertEquals(BigDecimal.ZERO, fallback.get(0).getExpenses());
    }

    @Test
    void csvCell_escapesQuotesCommasNewlinesAndNeutralizesFormulas() {
        assertEquals("", StatsService.csvCell(null));
        assertEquals("", StatsService.csvCell(""));
        assertEquals("Nguyen Van A", StatsService.csvCell("Nguyen Van A"));
        assertEquals("\"Quy Nhon, Gia Lai\"", StatsService.csvCell("Quy Nhon, Gia Lai"));
        assertEquals("\"Say \"\"Hi\"\"\"", StatsService.csvCell("Say \"Hi\""));
        assertEquals("\"Line1\nLine2\"", StatsService.csvCell("Line1\nLine2"));
        assertEquals("'=SUM(A1:A2)", StatsService.csvCell("=SUM(A1:A2)"));
        assertEquals("'+123", StatsService.csvCell("+123"));
        assertEquals("'-cmd", StatsService.csvCell("-cmd"));
        assertEquals("'@hack", StatsService.csvCell("@hack"));
        assertEquals("'\tformula", StatsService.csvCell("\tformula"));
        assertEquals("\"'\rcmd\"", StatsService.csvCell("\rcmd"));
        assertEquals("\"'=HYPERLINK(\"\"http://evil\"\",\"\"click\"\")\"",
                StatsService.csvCell("=HYPERLINK(\"http://evil\",\"click\")"));
    }

    @Test
    void getAdminStats_aggregatesTotalsAndBlocksNonAdmin() {
        CampaignStatRow row1 = new CampaignStatRow(1L, "Chiến dịch A", "Org 1", "APPROVED", 50, 10, 8,
                new BigDecimal("10000000"), new BigDecimal("7000000"), new BigDecimal("2000000"));
        CampaignStatRow row2 = new CampaignStatRow(2L, "Chiến dịch B", "Org 2", "COMPLETED", 20, 5, 5,
                new BigDecimal("5000000"), new BigDecimal("5000000"), new BigDecimal("3000000"));

        StatsDAO statsDAO = new StatsDAO() {
            @Override public Map<String, Long> countCampaignsByStatus(Connection c, Long orgUserId) {
                assertNull(orgUserId);
                return Map.of("APPROVED", 1L, "COMPLETED", 1L, "DRAFT", 2L);
            }
            @Override public long countUsersByRole(Connection c, String role) { return 30L; }
            @Override public long countVerifiedOrgs(Connection c) { return 4L; }
            @Override public BigDecimal sumConfirmedDonations(Connection c, Long orgUserId) { return new BigDecimal("12000000"); }
            @Override public BigDecimal sumExpenses(Connection c, Long orgUserId) { return new BigDecimal("5000000"); }
            @Override public List<CampaignStatRow> campaignStats(Connection c, Long orgUserId) { return List.of(row1, row2); }
            @Override public Map<String, BigDecimal> monthlyConfirmedDonations(Connection c, Long orgUserId, Timestamp sinceUtc) { return Map.of(); }
            @Override public Map<String, BigDecimal> monthlyExpenses(Connection c, Long orgUserId, LocalDate sinceDate) { return Map.of(); }
        };

        StatsService service = new StatsService(statsDAO, new FinanceCampaignDAO(), new RegistrationDAO(), DIRECT_TX);

        AdminStats stats = service.getAdminStats(ADMIN);
        assertEquals(7, stats.getStatusCounts().size());
        assertEquals(4L, stats.getTotalCampaigns());
        assertEquals(30L, stats.getTotalVolunteers());
        assertEquals(4L, stats.getTotalOrganizations());
        assertEquals(15L, stats.getTotalApprovedRegistrations());
        assertEquals(13L, stats.getTotalAttendedRegistrations());
        assertEquals(new BigDecimal("12000000"), stats.getTotalConfirmedDonations());
        assertEquals(new BigDecimal("5000000"), stats.getTotalExpenses());
        assertEquals(new BigDecimal("7000000"), stats.getTotalBalance());
        assertEquals(6, stats.getMonthlyStats().size());
        assertEquals(2, stats.getCampaignRows().size());

        assertThrows(SecurityException.class, () -> service.getAdminStats(null));
        assertThrows(SecurityException.class, () -> service.getAdminStats(ORG1));
        assertThrows(SecurityException.class, () -> service.getAdminStats(VOL1));
    }

    @Test
    void getOrgStats_computesOrgMetricsAndBlocksNonOrg() {
        CampaignStatRow row = new CampaignStatRow(1L, "Chiến dịch Org1", "Org 1", "ONGOING", 20, 4, 3,
                new BigDecimal("10000000"), new BigDecimal("4000000"), new BigDecimal("1500000"));
        StatsDAO statsDAO = new StatsDAO() {
            @Override public List<CampaignStatRow> campaignStats(Connection c, Long orgUserId) {
                assertEquals(ORG1.getId(), orgUserId);
                return List.of(row);
            }
            @Override public BigDecimal sumConfirmedDonations(Connection c, Long orgUserId) { return new BigDecimal("4000000"); }
            @Override public BigDecimal sumExpenses(Connection c, Long orgUserId) { return new BigDecimal("1500000"); }
            @Override public Map<String, BigDecimal> monthlyConfirmedDonations(Connection c, Long orgUserId, Timestamp sinceUtc) { return Map.of(); }
            @Override public Map<String, BigDecimal> monthlyExpenses(Connection c, Long orgUserId, LocalDate sinceDate) { return Map.of(); }
        };

        StatsService service = new StatsService(statsDAO, new FinanceCampaignDAO(), new RegistrationDAO(), DIRECT_TX);

        OrgStats stats = service.getOrgStats(ORG1);
        assertEquals(1, stats.getTotalCampaigns());
        assertEquals(4, stats.getTotalApprovedVolunteers());
        assertEquals(3, stats.getTotalAttendedVolunteers());
        assertEquals(75, stats.getAttendanceRatePercent());
        assertEquals(new BigDecimal("2500000"), stats.getTotalBalance());
        assertEquals(6, stats.getMonthlyStats().size());

        assertThrows(SecurityException.class, () -> service.getOrgStats(null));
        assertThrows(SecurityException.class, () -> service.getOrgStats(ADMIN));
        assertThrows(SecurityException.class, () -> service.getOrgStats(VOL1));
    }

    @Test
    void exportRegistrationsCsv_includesBomEscapesSpecialCellsAndEnforcesOwnership() {
        FinanceCampaign c1 = campaign(1L, ORG1.getId(), "Dọn rác, bãi biển \"Xanh\"");
        RegistrationView rv = new RegistrationView();
        rv.setCampaignTitle(c1.getTitle());
        rv.setFullName("=CMD|'/C calc'!A0");
        rv.setEmail("vol@vh.com");
        rv.setPhone("0900000004");
        rv.setStatus("APPROVED");
        rv.setAttended(true);
        rv.setCreatedAt(Timestamp.from(Instant.parse("2026-12-01T01:30:00Z")));

        FinanceCampaignDAO campDAO = new FinanceCampaignDAO() {
            @Override public FinanceCampaign find(Connection c, long id) { return id == 1L ? c1 : null; }
        };
        RegistrationDAO regDAO = new RegistrationDAO() {
            @Override public List<RegistrationView> findByCampaign(long campaignId) { return List.of(rv); }
        };
        StatsService service = new StatsService(new StatsDAO(), campDAO, regDAO, DIRECT_TX);

        String csv = service.exportRegistrationsCsv(ORG1, 1L);
        assertTrue(csv.startsWith("\uFEFFSTT,Chiến dịch,Họ tên,Email,Số điện thoại,Trạng thái,Điểm danh,Ngày đăng ký\n"));
        assertTrue(csv.contains("\"Dọn rác, bãi biển \"\"Xanh\"\"\""));
        assertTrue(csv.contains("'=CMD|'/C calc'!A0"));
        assertTrue(csv.contains("Đã duyệt"));
        assertTrue(csv.contains("Có mặt"));
        assertTrue(csv.contains("01/12/2026 08:30"));

        // Admin can also export any campaign
        assertTrue(service.exportRegistrationsCsv(ADMIN, 1L).startsWith("\uFEFF"));

        // IDOR: ORG2 cannot export ORG1's campaign
        assertThrows(SecurityException.class, () -> service.exportRegistrationsCsv(ORG2, 1L));
        // Volunteer cannot export
        assertThrows(SecurityException.class, () -> service.exportRegistrationsCsv(VOL1, 1L));
        // Invalid or missing campaign
        assertThrows(BusinessException.class, () -> service.exportRegistrationsCsv(ORG1, 0L));
        assertThrows(BusinessException.class, () -> service.exportRegistrationsCsv(ORG1, 999L));
    }

    @Test
    void exportCampaignsAndFinanceCsv_includeBomScopeByRoleAndBlockForeignOrg() {
        CampaignStatRow statRow = new CampaignStatRow(2L, "=Mang sách, vùng cao", "Quỹ \"Xanh\"", "ONGOING",
                30, 10, 5, new BigDecimal("30000000"), new BigDecimal("7000000"), new BigDecimal("1000000"));
        FinanceExportRow finRow = new FinanceExportRow("THU", 10L, "Mang sách", "+Mạnh thường quân, A",
                new BigDecimal("2000000"), "CONFIRMED", "05/12/2026 09:00");
        FinanceCampaign c2 = campaign(2L, ORG1.getId(), "Mang sách");

        final Long[] capturedOrgFilter = new Long[2];
        StatsDAO statsDAO = new StatsDAO() {
            @Override public List<CampaignStatRow> campaignStats(Connection c, Long orgUserId) {
                capturedOrgFilter[0] = orgUserId;
                return List.of(statRow);
            }
            @Override public List<FinanceExportRow> findFinanceExportRows(Connection c, Long orgUserId, long campaignId) {
                capturedOrgFilter[1] = orgUserId;
                return List.of(finRow);
            }
        };
        FinanceCampaignDAO campDAO = new FinanceCampaignDAO() {
            @Override public FinanceCampaign find(Connection c, long id) { return id == 2L ? c2 : null; }
        };
        StatsService service = new StatsService(statsDAO, campDAO, new RegistrationDAO(), DIRECT_TX);

        String adminCampCsv = service.exportCampaignsCsv(ADMIN);
        assertNull(capturedOrgFilter[0]);
        assertTrue(adminCampCsv.startsWith("\uFEFFID,Tên chiến dịch"));
        assertTrue(adminCampCsv.contains("\"'=Mang sách, vùng cao\""));
        assertTrue(adminCampCsv.contains("\"Quỹ \"\"Xanh\"\"\""));

        String orgCampCsv = service.exportCampaignsCsv(ORG1);
        assertEquals(ORG1.getId(), capturedOrgFilter[0]);
        assertTrue(orgCampCsv.startsWith("\uFEFF"));

        String orgFinCsv = service.exportFinanceCsv(ORG1, 2L);
        assertEquals(ORG1.getId(), capturedOrgFilter[1]);
        assertTrue(orgFinCsv.startsWith("\uFEFFLoại,Mã,Chiến dịch"));
        assertTrue(orgFinCsv.contains("\"'+Mạnh thường quân, A\""));

        // IDOR: ORG2 cannot export ORG1's campaign finance
        assertThrows(SecurityException.class, () -> service.exportFinanceCsv(ORG2, 2L));
        assertThrows(BusinessException.class, () -> service.exportFinanceCsv(ADMIN, 999L));
        assertThrows(SecurityException.class, () -> service.exportCampaignsCsv(VOL1));
        assertThrows(SecurityException.class, () -> service.exportFinanceCsv(VOL1, 0L));
    }

    @Test
    void campaignStatRow_computesBalanceAttendanceAndProgressCaps() {
        CampaignStatRow row = new CampaignStatRow(1L, "Test", "Org", "ONGOING", 10, 4, 2,
                new BigDecimal("1000000"), new BigDecimal("1500000"), new BigDecimal("300000"));
        assertEquals(new BigDecimal("1200000"), row.getBalance());
        assertEquals(50, row.getAttendanceRatePercent());
        assertEquals(150, row.getProgressPercent());
        assertEquals(100, row.getProgressBarPercent());

        CampaignStatRow nullMoney = new CampaignStatRow(2L, "Zero", "Org", "DRAFT", 10, 0, 0, null, null, null);
        assertEquals(BigDecimal.ZERO, nullMoney.getBalance());
        assertEquals(0, nullMoney.getAttendanceRatePercent());
        assertEquals(0, nullMoney.getProgressPercent());
    }
}
