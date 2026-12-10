package com.volunteerhub.service;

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
import com.volunteerhub.util.Tx;
import com.volunteerhub.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

/**
 * Nghiệp vụ quản lý chiến dịch: kiểm tra quyền, quyền sở hữu, validate dữ liệu,
 * chuyển trạng thái và điều khiển transaction.
 */
public class CampaignService {

    public static final List<String> PUBLIC_STATUSES = List.of("APPROVED", "ONGOING", "COMPLETED");
    public static final Set<String> ALL_STATUSES = Set.of(
            "DRAFT", "PENDING", "APPROVED", "ONGOING", "COMPLETED", "REJECTED", "CANCELLED");
    public static final int DEFAULT_PAGE_SIZE = 6;
    public static final BigDecimal MAX_GOAL_AMOUNT = new BigDecimal("999999999999999");
    public static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter HTML_DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final CampaignDAO campaignDAO;
    private final OrganizationDAO orgDAO;
    private final CategoryDAO categoryDAO;
    private final AuditDAO auditDAO;
    private final NotificationService notificationService;
    private final TxRunner tx;

    public CampaignService() {
        this(new CampaignDAO(), new OrganizationDAO(), new CategoryDAO(),
                new AuditDAO(), new NotificationService(), Tx::run);
    }

    CampaignService(CampaignDAO campaignDAO, OrganizationDAO orgDAO, CategoryDAO categoryDAO,
                    AuditDAO auditDAO, NotificationService notificationService, TxRunner tx) {
        this.campaignDAO = campaignDAO;
        this.orgDAO = orgDAO;
        this.categoryDAO = categoryDAO;
        this.auditDAO = auditDAO;
        this.notificationService = notificationService;
        this.tx = tx;
    }

    public static boolean canEdit(String status) {
        return "DRAFT".equals(status) || "REJECTED".equals(status);
    }

    public static boolean canSubmit(String status) {
        return "DRAFT".equals(status) || "REJECTED".equals(status);
    }

    public static boolean canCancel(String status) {
        return status != null && !"COMPLETED".equals(status) && !"CANCELLED".equals(status);
    }

    public static boolean isPubliclyVisible(String status) {
        return status != null && PUBLIC_STATUSES.contains(status);
    }

    /** Chuẩn hóa trang yêu cầu về [1..totalPages], không bao giờ ném lỗi. */
    public static int normalizePage(int requestedPage, long totalItems, int pageSize) {
        int safeSize = pageSize > 0 ? pageSize : DEFAULT_PAGE_SIZE;
        int totalPages = totalItems <= 0 ? 1 : (int) ((totalItems + safeSize - 1) / safeSize);
        if (requestedPage < 1) return 1;
        return Math.min(requestedPage, totalPages);
    }

    /** Chuyển chuỗi từ input datetime-local (giờ Việt Nam) sang Timestamp (UTC instant). */
    public static Timestamp parseVietnamDateTime(String raw, String fieldLabel) {
        if (ValidationUtil.isBlank(raw)) {
            throw new BusinessException("Vui lòng nhập " + fieldLabel + ".");
        }
        String s = raw.trim();
        try {
            LocalDateTime ldt;
            if (s.length() == 10) {
                ldt = LocalDate.parse(s).atStartOfDay();
            } else {
                ldt = LocalDateTime.parse(s);
            }
            Instant instant = ldt.atZone(VN_ZONE).toInstant();
            return Timestamp.from(instant);
        } catch (DateTimeParseException e) {
            throw new BusinessException(fieldLabel + " không đúng định dạng ngày giờ.");
        }
    }

    /** Format Timestamp thành chuỗi cho ô input datetime-local theo giờ Việt Nam. */
    public static String formatVietnamDateTime(Timestamp ts) {
        if (ts == null) return "";
        return ts.toInstant().atZone(VN_ZONE).toLocalDateTime().format(HTML_DT_FMT);
    }

    public static int parseQuota(String raw) {
        if (ValidationUtil.isBlank(raw)) {
            throw new BusinessException("Vui lòng nhập số lượng tình nguyện viên cần tuyển.");
        }
        try {
            int q = Integer.parseInt(raw.trim());
            if (q <= 0) {
                throw new BusinessException("Số lượng tình nguyện viên phải lớn hơn 0.");
            }
            return q;
        } catch (NumberFormatException e) {
            throw new BusinessException("Số lượng tình nguyện viên phải là số nguyên hợp lệ.");
        }
    }

    public static BigDecimal parseGoalAmount(String raw) {
        if (ValidationUtil.isBlank(raw)) {
            return BigDecimal.ZERO;
        }
        try {
            BigDecimal amount = new BigDecimal(raw.trim());
            if (amount.scale() > 0 && amount.stripTrailingZeros().scale() > 0) {
                throw new BusinessException("Mục tiêu quyên góp phải là số nguyên (đồng).");
            }
            BigDecimal normalized = amount.setScale(0);
            if (normalized.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("Mục tiêu quyên góp không được âm.");
            }
            if (normalized.compareTo(MAX_GOAL_AMOUNT) > 0) {
                throw new BusinessException("Mục tiêu quyên góp vượt quá giới hạn cho phép.");
            }
            return normalized;
        } catch (NumberFormatException | ArithmeticException e) {
            throw new BusinessException("Mục tiêu quyên góp phải là số nguyên hợp lệ.");
        }
    }

    public static void validateCampaignInput(String title, String location, String description,
                                             Timestamp startDate, Timestamp endDate,
                                             int quota, BigDecimal goalAmount) {
        if (ValidationUtil.isBlank(title)) {
            throw new BusinessException("Vui lòng nhập tên chiến dịch.");
        }
        if (title.trim().length() > 200) {
            throw new BusinessException("Tên chiến dịch tối đa 200 ký tự.");
        }
        if (ValidationUtil.isBlank(location)) {
            throw new BusinessException("Vui lòng nhập địa điểm tổ chức.");
        }
        if (location.trim().length() > 255) {
            throw new BusinessException("Địa điểm tối đa 255 ký tự.");
        }
        if (description != null && description.trim().length() > 5000) {
            throw new BusinessException("Mô tả chiến dịch quá dài (tối đa 5000 ký tự).");
        }
        if (startDate == null || endDate == null) {
            throw new BusinessException("Vui lòng nhập đầy đủ ngày bắt đầu và ngày kết thúc.");
        }
        if (endDate.before(startDate)) {
            throw new BusinessException("Ngày kết thúc phải sau hoặc bằng ngày bắt đầu.");
        }
        if (quota <= 0) {
            throw new BusinessException("Số lượng tình nguyện viên phải lớn hơn 0.");
        }
        if (goalAmount == null || goalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Mục tiêu quyên góp phải lớn hơn hoặc bằng 0.");
        }
        if (goalAmount.compareTo(MAX_GOAL_AMOUNT) > 0) {
            throw new BusinessException("Mục tiêu quyên góp vượt quá giới hạn cho phép.");
        }
    }

    public List<Category> listCategories() {
        return categoryDAO.findAll();
    }

    /** Danh sách chiến dịch của tổ chức đang đăng nhập (mọi trạng thái). */
    public List<Campaign> listByOrg(SessionUser actor) {
        Organization org = requireOrg(actor);
        return campaignDAO.findByOrgId(org.getId());
    }

    /** Tổ chức đã duyệt tạo chiến dịch mới ở trạng thái DRAFT. */
    public long create(SessionUser actor, Campaign in) {
        Organization org = requireVerifiedOrg(actor);
        prepareAndValidate(in);
        in.setOrgId(org.getId());
        in.setStatus("DRAFT");
        in.setBanner(null);

        return tx.run(c -> {
            long id = campaignDAO.insert(c, in);
            auditDAO.insert(c, actor.getId(), "CAMPAIGN_CREATE", "CAMPAIGN", id, truncate(in.getTitle(), 500));
            return id;
        });
    }

    /** Lấy chiến dịch để mở form sửa; kiểm tra quyền sở hữu và trạng thái hợp lệ. */
    public Campaign getForOrgEdit(SessionUser actor, long campaignId) {
        Organization org = requireVerifiedOrg(actor);
        Campaign existing = requireOwnedCampaign(org, campaignId);
        if (!canEdit(existing.getStatus())) {
            throw new BusinessException("Chỉ được sửa chiến dịch ở trạng thái DRAFT hoặc REJECTED.");
        }
        return existing;
    }

    /** Cập nhật chiến dịch của tổ chức khi ở trạng thái DRAFT hoặc REJECTED. */
    public void update(SessionUser actor, long campaignId, Campaign in) {
        Organization org = requireVerifiedOrg(actor);
        Campaign existing = requireOwnedCampaign(org, campaignId);
        if (!canEdit(existing.getStatus())) {
            throw new BusinessException("Chỉ được sửa chiến dịch ở trạng thái DRAFT hoặc REJECTED.");
        }
        prepareAndValidate(in);
        in.setId(existing.getId());
        in.setOrgId(org.getId());

        tx.run(c -> {
            campaignDAO.update(c, in);
            auditDAO.insert(c, actor.getId(), "CAMPAIGN_UPDATE", "CAMPAIGN", existing.getId(),
                    truncate(in.getTitle(), 500));
            return null;
        });
    }

    /** Gửi duyệt chiến dịch (DRAFT hoặc REJECTED -> PENDING). */
    public void submitForApproval(SessionUser actor, long campaignId) {
        Organization org = requireVerifiedOrg(actor);
        Campaign existing = requireOwnedCampaign(org, campaignId);
        if (!canSubmit(existing.getStatus())) {
            throw new BusinessException("Chỉ gửi duyệt được chiến dịch ở trạng thái DRAFT hoặc REJECTED.");
        }
        tx.run(c -> {
            campaignDAO.updateStatus(c, existing.getId(), "PENDING", null);
            auditDAO.insert(c, actor.getId(), "CAMPAIGN_SUBMIT", "CAMPAIGN", existing.getId(),
                    existing.getStatus() + " -> PENDING");
            return null;
        });
    }

    /** Hủy chiến dịch của tổ chức (-> CANCELLED). */
    public void cancel(SessionUser actor, long campaignId) {
        Organization org = requireVerifiedOrg(actor);
        Campaign existing = requireOwnedCampaign(org, campaignId);
        if (!canCancel(existing.getStatus())) {
            throw new BusinessException("Không thể hủy chiến dịch đã hoàn thành hoặc đã hủy.");
        }
        tx.run(c -> {
            campaignDAO.updateStatus(c, existing.getId(), "CANCELLED", existing.getRejectReason());
            auditDAO.insert(c, actor.getId(), "CAMPAIGN_CANCEL", "CAMPAIGN", existing.getId(),
                    existing.getStatus() + " -> CANCELLED");
            return null;
        });
    }

    public List<Campaign> listForAdmin(SessionUser actor, String statusFilter) {
        requireAdmin(actor);
        String validFilter = (statusFilter != null && ALL_STATUSES.contains(statusFilter.trim()))
                ? statusFilter.trim()
                : null;
        return campaignDAO.findAllForAdmin(validFilter);
    }

    /** Duyệt chiến dịch (PENDING -> APPROVED). */
    public void approve(SessionUser actor, long campaignId) {
        requireAdmin(actor);
        Campaign existing = campaignDAO.findById(campaignId);
        if (existing == null) {
            throw new BusinessException("Không tìm thấy chiến dịch.");
        }
        if (!"PENDING".equals(existing.getStatus())) {
            throw new BusinessException("Chỉ có thể duyệt chiến dịch đang ở trạng thái chờ duyệt (PENDING).");
        }
        tx.run(c -> {
            campaignDAO.updateStatus(c, existing.getId(), "APPROVED", null);
            auditDAO.insert(c, actor.getId(), "CAMPAIGN_APPROVE", "CAMPAIGN", existing.getId(),
                    truncate(existing.getTitle(), 500));
            Long ownerUserId = orgDAO.findUserIdByOrgId(c, existing.getOrgId());
            if (ownerUserId != null) {
                notificationService.notify(c, ownerUserId,
                        "Chiến dịch \"" + existing.getTitle() + "\" đã được duyệt.",
                        "/org/campaigns");
            }
            return null;
        });
    }

    /** Từ chối chiến dịch (PENDING -> REJECTED, bắt buộc có lý do). */
    public void reject(SessionUser actor, long campaignId, String reason) {
        requireAdmin(actor);
        if (ValidationUtil.isBlank(reason)) {
            throw new BusinessException("Vui lòng nhập lý do từ chối chiến dịch.");
        }
        String trimmedReason = reason.trim();
        if (trimmedReason.length() > 500) {
            throw new BusinessException("Lý do từ chối tối đa 500 ký tự.");
        }
        Campaign existing = campaignDAO.findById(campaignId);
        if (existing == null) {
            throw new BusinessException("Không tìm thấy chiến dịch.");
        }
        if (!"PENDING".equals(existing.getStatus())) {
            throw new BusinessException("Chỉ có thể từ chối chiến dịch đang ở trạng thái chờ duyệt (PENDING).");
        }
        tx.run(c -> {
            campaignDAO.updateStatus(c, existing.getId(), "REJECTED", trimmedReason);
            auditDAO.insert(c, actor.getId(), "CAMPAIGN_REJECT", "CAMPAIGN", existing.getId(), trimmedReason);
            Long ownerUserId = orgDAO.findUserIdByOrgId(c, existing.getOrgId());
            if (ownerUserId != null) {
                notificationService.notify(c, ownerUserId,
                        "Chiến dịch \"" + existing.getTitle() + "\" bị từ chối: " + trimmedReason,
                        "/org/campaigns/edit?id=" + existing.getId());
            }
            return null;
        });
    }

    /** Tìm kiếm, lọc và phân trang danh sách chiến dịch công khai. */
    public PageResult<Campaign> searchPublic(String keyword, Long categoryId, String location,
                                             String statusFilter, int requestedPage, int pageSize) {
        int safeSize = pageSize > 0 ? pageSize : DEFAULT_PAGE_SIZE;
        List<String> statuses = (statusFilter != null && PUBLIC_STATUSES.contains(statusFilter.trim()))
                ? List.of(statusFilter.trim())
                : PUBLIC_STATUSES;

        long total = campaignDAO.countSearch(statuses, keyword, categoryId, location);
        int currentPage = normalizePage(requestedPage, total, safeSize);
        int offset = (currentPage - 1) * safeSize;
        List<Campaign> items = total > 0
                ? campaignDAO.search(statuses, keyword, categoryId, location, safeSize, offset)
                : List.of();
        return new PageResult<>(items, currentPage, safeSize, total);
    }

    /** Chi tiết chiến dịch công khai; trả null nếu không tồn tại hoặc chưa công khai. */
    public Campaign getPublicDetail(long campaignId) {
        if (campaignId <= 0) return null;
        Campaign c = campaignDAO.findById(campaignId);
        if (c == null || !isPubliclyVisible(c.getStatus())) {
            return null;
        }
        return c;
    }

    private void requireAdmin(SessionUser actor) {
        if (actor == null || !"ADMIN".equals(actor.getRole())) {
            throw new SecurityException("Không đủ quyền quản trị viên.");
        }
    }

    private Organization requireOrg(SessionUser actor) {
        if (actor == null || !"ORG".equals(actor.getRole())) {
            throw new SecurityException("Không đủ quyền tổ chức.");
        }
        Organization org = orgDAO.findByUserId(actor.getId());
        if (org == null) {
            throw new BusinessException("Không tìm thấy hồ sơ tổ chức của tài khoản này.");
        }
        return org;
    }

    private Organization requireVerifiedOrg(SessionUser actor) {
        Organization org = requireOrg(actor);
        if (!org.isVerified()) {
            throw new BusinessException("Tổ chức của bạn chưa được quản trị viên duyệt.");
        }
        return org;
    }

    private Campaign requireOwnedCampaign(Organization org, long campaignId) {
        if (campaignId <= 0) {
            throw new BusinessException("Mã chiến dịch không hợp lệ.");
        }
        Campaign existing = campaignDAO.findById(campaignId);
        if (existing == null) {
            throw new BusinessException("Không tìm thấy chiến dịch.");
        }
        if (existing.getOrgId() != org.getId()) {
            throw new SecurityException("Bạn không có quyền thao tác trên chiến dịch của tổ chức khác.");
        }
        return existing;
    }

    private void prepareAndValidate(Campaign in) {
        if (in == null) {
            throw new BusinessException("Dữ liệu chiến dịch không hợp lệ.");
        }
        validateCategoryExists(in.getCategoryId());
        validateCampaignInput(in.getTitle(), in.getLocation(), in.getDescription(),
                in.getStartDate(), in.getEndDate(), in.getQuota(), in.getGoalAmount());
        in.setTitle(in.getTitle().trim());
        in.setLocation(in.getLocation().trim());
        in.setDescription(ValidationUtil.isBlank(in.getDescription()) ? null : in.getDescription().trim());
    }

    private void validateCategoryExists(long categoryId) {
        if (categoryId <= 0) {
            throw new BusinessException("Vui lòng chọn lĩnh vực (danh mục) cho chiến dịch.");
        }
        boolean found = false;
        for (Category cat : categoryDAO.findAll()) {
            if (cat.getId() == categoryId) {
                found = true;
                break;
            }
        }
        if (!found) {
            throw new BusinessException("Danh mục đã chọn không tồn tại.");
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
