package com.volunteerhub.service;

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
import com.volunteerhub.dto.StatusCount;
import com.volunteerhub.model.FinanceCampaign;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.Labels;
import com.volunteerhub.util.Tx;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Nghiệp vụ thống kê M4 và xuất báo cáo CSV (chỉ Admin và Tổ chức). */
public class StatsService {
    public static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final List<String> STATUS_ORDER = List.of(
            "DRAFT", "PENDING", "APPROVED", "ONGOING", "COMPLETED", "REJECTED", "CANCELLED");
    private static final DateTimeFormatter YM_FMT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter LABEL_FMT = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int CHART_MONTHS = 6;

    private final StatsDAO statsDAO;
    private final FinanceCampaignDAO campaignDAO;
    private final RegistrationDAO registrationDAO;
    private final TxRunner tx;

    public StatsService() {
        this(new StatsDAO(), new FinanceCampaignDAO(), new RegistrationDAO(), Tx::run);
    }

    StatsService(StatsDAO statsDAO, FinanceCampaignDAO campaignDAO, RegistrationDAO registrationDAO, TxRunner tx) {
        this.statsDAO = statsDAO;
        this.campaignDAO = campaignDAO;
        this.registrationDAO = registrationDAO;
        this.tx = tx;
    }

    public static int calculateAttendanceRate(long attended, long approved) {
        if (attended <= 0 || approved <= 0) {
            return 0;
        }
        return (int) Math.min(100, Math.round((attended * 100.0) / approved));
    }

    public static List<MonthlyFinanceStat> buildMonthlySeries(
            YearMonth endMonth, int months,
            Map<String, BigDecimal> donationsByYm,
            Map<String, BigDecimal> expensesByYm) {
        int count = Math.max(1, months);
        YearMonth start = endMonth.minusMonths(count - 1L);
        List<MonthlyFinanceStat> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            YearMonth ym = start.plusMonths(i);
            String key = ym.format(YM_FMT);
            String label = ym.format(LABEL_FMT);
            BigDecimal d = donationsByYm == null ? BigDecimal.ZERO : donationsByYm.getOrDefault(key, BigDecimal.ZERO);
            BigDecimal e = expensesByYm == null ? BigDecimal.ZERO : expensesByYm.getOrDefault(key, BigDecimal.ZERO);
            result.add(new MonthlyFinanceStat(key, label, d, e));
        }
        return result;
    }

    /** Chống CSV formula injection (=, +, -, @, tab, CR) và chuẩn hóa RFC 4180. */
    public static String csvCell(String raw) {
        String val = raw == null ? "" : raw;
        if (!val.isEmpty()) {
            char first = val.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                val = "'" + val;
            }
        }
        if (val.contains(",") || val.contains("\"") || val.contains("\n") || val.contains("\r")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }

    public AdminStats getAdminStats(SessionUser actor) {
        requireAdmin(actor);
        return tx.run(c -> {
            Map<String, Long> byStatus = statsDAO.countCampaignsByStatus(c, null);
            List<StatusCount> statusCounts = new ArrayList<>();
            long totalCampaigns = 0;
            for (String st : STATUS_ORDER) {
                long cnt = byStatus.getOrDefault(st, 0L);
                totalCampaigns += cnt;
                statusCounts.add(new StatusCount(st, Labels.CAMPAIGN.getOrDefault(st, st), cnt));
            }
            long totalVolunteers = statsDAO.countUsersByRole(c, "VOLUNTEER");
            long totalOrganizations = statsDAO.countVerifiedOrgs(c);
            BigDecimal totalConfirmed = statsDAO.sumConfirmedDonations(c, null);
            BigDecimal totalExpenses = statsDAO.sumExpenses(c, null);
            BigDecimal totalBalance = FinanceService.calculateBalance(totalConfirmed, totalExpenses);

            List<CampaignStatRow> rows = statsDAO.campaignStats(c, null);
            long totalApproved = 0;
            long totalAttended = 0;
            for (CampaignStatRow r : rows) {
                totalApproved += r.getApprovedVolunteers();
                totalAttended += r.getAttendedVolunteers();
            }

            YearMonth nowYm = YearMonth.now(VN_ZONE);
            LocalDate startVnDate = nowYm.minusMonths(CHART_MONTHS - 1L).atDay(1);
            Timestamp sinceUtc = Timestamp.from(startVnDate.atStartOfDay(VN_ZONE).toInstant());
            List<MonthlyFinanceStat> monthly = buildMonthlySeries(
                    nowYm, CHART_MONTHS,
                    statsDAO.monthlyConfirmedDonations(c, null, sinceUtc),
                    statsDAO.monthlyExpenses(c, null, startVnDate));

            return new AdminStats(
                    statusCounts, totalCampaigns, totalVolunteers, totalOrganizations,
                    totalApproved, totalAttended, totalConfirmed, totalExpenses, totalBalance,
                    monthly, rows);
        });
    }

    public OrgStats getOrgStats(SessionUser actor) {
        requireOrg(actor);
        return tx.run(c -> {
            Long orgUserId = actor.getId();
            List<CampaignStatRow> rows = statsDAO.campaignStats(c, orgUserId);
            long totalApproved = 0;
            long totalAttended = 0;
            for (CampaignStatRow r : rows) {
                totalApproved += r.getApprovedVolunteers();
                totalAttended += r.getAttendedVolunteers();
            }
            BigDecimal totalConfirmed = statsDAO.sumConfirmedDonations(c, orgUserId);
            BigDecimal totalExpenses = statsDAO.sumExpenses(c, orgUserId);
            BigDecimal totalBalance = FinanceService.calculateBalance(totalConfirmed, totalExpenses);

            YearMonth nowYm = YearMonth.now(VN_ZONE);
            LocalDate startVnDate = nowYm.minusMonths(CHART_MONTHS - 1L).atDay(1);
            Timestamp sinceUtc = Timestamp.from(startVnDate.atStartOfDay(VN_ZONE).toInstant());
            List<MonthlyFinanceStat> monthly = buildMonthlySeries(
                    nowYm, CHART_MONTHS,
                    statsDAO.monthlyConfirmedDonations(c, orgUserId, sinceUtc),
                    statsDAO.monthlyExpenses(c, orgUserId, startVnDate));

            return new OrgStats(
                    rows.size(), totalApproved, totalAttended,
                    calculateAttendanceRate(totalAttended, totalApproved),
                    totalConfirmed, totalExpenses, totalBalance, monthly, rows);
        });
    }

    public String exportRegistrationsCsv(SessionUser actor, long campaignId) {
        FinanceService.requireManager(actor);
        if (campaignId <= 0) {
            throw new BusinessException("Mã chiến dịch không hợp lệ.");
        }
        FinanceCampaign camp = tx.run(c -> {
            FinanceCampaign fc = campaignDAO.find(c, campaignId);
            if (fc == null) throw new BusinessException("Không tìm thấy chiến dịch.");
            FinanceService.requireOwner(actor, fc);
            return fc;
        });
        List<RegistrationView> rows = registrationDAO.findByCampaign(camp.getId());
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("STT,Chiến dịch,Họ tên,Email,Số điện thoại,Trạng thái,Điểm danh,Ngày đăng ký\n");
        int idx = 1;
        for (RegistrationView r : rows) {
            String created = r.getCreatedAt() == null ? ""
                    : r.getCreatedAt().toInstant().atZone(VN_ZONE).toLocalDateTime().format(DT_FMT);
            sb.append(idx++).append(',')
                    .append(csvCell(r.getCampaignTitle())).append(',')
                    .append(csvCell(r.getFullName())).append(',')
                    .append(csvCell(r.getEmail())).append(',')
                    .append(csvCell(r.getPhone())).append(',')
                    .append(csvCell(Labels.REGISTRATION.getOrDefault(r.getStatus(), r.getStatus()))).append(',')
                    .append(csvCell(r.isAttended() ? "Có mặt" : "Chưa điểm danh")).append(',')
                    .append(csvCell(created)).append('\n');
        }
        return sb.toString();
    }

    public String exportCampaignsCsv(SessionUser actor) {
        FinanceService.requireManager(actor);
        Long orgFilter = "ADMIN".equals(actor.getRole()) ? null : actor.getId();
        List<CampaignStatRow> rows = tx.run(c -> statsDAO.campaignStats(c, orgFilter));
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("ID,Tên chiến dịch,Tổ chức,Trạng thái,TNV đã duyệt,Chỉ tiêu TNV,Đã điểm danh,Tỷ lệ điểm danh (%),Mục tiêu (VNĐ),Tổng thu (VNĐ),Tổng chi (VNĐ),Số dư (VNĐ)\n");
        for (CampaignStatRow r : rows) {
            sb.append(r.getCampaignId()).append(',')
                    .append(csvCell(r.getTitle())).append(',')
                    .append(csvCell(r.getOrgName())).append(',')
                    .append(csvCell(Labels.CAMPAIGN.getOrDefault(r.getStatus(), r.getStatus()))).append(',')
                    .append(r.getApprovedVolunteers()).append(',')
                    .append(r.getQuota()).append(',')
                    .append(r.getAttendedVolunteers()).append(',')
                    .append(r.getAttendanceRatePercent()).append(',')
                    .append(csvCell(r.getGoalAmount().toPlainString())).append(',')
                    .append(csvCell(r.getTotalConfirmed().toPlainString())).append(',')
                    .append(csvCell(r.getTotalExpense().toPlainString())).append(',')
                    .append(csvCell(r.getBalance().toPlainString())).append('\n');
        }
        return sb.toString();
    }

    public String exportFinanceCsv(SessionUser actor, long campaignId) {
        FinanceService.requireManager(actor);
        Long orgFilter = "ADMIN".equals(actor.getRole()) ? null : actor.getId();
        List<FinanceExportRow> rows = tx.run(c -> {
            if (campaignId > 0) {
                FinanceCampaign fc = campaignDAO.find(c, campaignId);
                if (fc == null) throw new BusinessException("Không tìm thấy chiến dịch.");
                FinanceService.requireOwner(actor, fc);
            }
            return statsDAO.findFinanceExportRows(c, orgFilter, campaignId);
        });
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Loại,Mã,Chiến dịch,Người quyên góp / Nội dung chi,Số tiền (VNĐ),Trạng thái,Ngày / Giờ\n");
        for (FinanceExportRow r : rows) {
            sb.append(csvCell(r.getKind())).append(',')
                    .append(r.getRecordId()).append(',')
                    .append(csvCell(r.getCampaignTitle())).append(',')
                    .append(csvCell(r.getDescription())).append(',')
                    .append(csvCell(r.getAmount().toPlainString())).append(',')
                    .append(csvCell(r.getStatus())).append(',')
                    .append(csvCell(r.getDateText())).append('\n');
        }
        return sb.toString();
    }

    private static void requireAdmin(SessionUser actor) {
        if (actor == null || !"ADMIN".equals(actor.getRole())) {
            throw new SecurityException("Bạn không có quyền xem thống kê quản trị.");
        }
    }

    private static void requireOrg(SessionUser actor) {
        if (actor == null || !"ORG".equals(actor.getRole())) {
            throw new SecurityException("Bạn không có quyền xem thống kê tổ chức.");
        }
    }
}
