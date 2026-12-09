package com.volunteerhub.service;

import com.volunteerhub.dao.*;
import com.volunteerhub.dto.CampaignFinanceReport;
import com.volunteerhub.dto.DonationSummary;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.*;
import com.volunteerhub.util.*;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** M3: nghiệp vụ và phân quyền; DAO chỉ thực hiện SQL. */
public class FinanceService {
    public static final String ANONYMOUS_LABEL = "Nhà hảo tâm ẩn danh";
    private static final List<String> PUBLIC_CAMPAIGN_STATUSES = List.of("APPROVED", "ONGOING", "COMPLETED");
    private final DonationDAO donations = new DonationDAO();
    private final ExpenseDAO expenses = new ExpenseDAO();
    private final FinanceCampaignDAO campaigns = new FinanceCampaignDAO();
    private final AuditDAO audit = new AuditDAO();
    private final ProofStorage proofs = new ProofStorage();
    private final NotificationService notifications = new NotificationService();

    public static void requireManager(SessionUser user) {
        if (user == null || !("ADMIN".equals(user.getRole()) || "ORG".equals(user.getRole())))
            throw new SecurityException("Bạn không có quyền quản lý tài chính.");
    }
    public static void requireOwner(SessionUser user, FinanceCampaign campaign) {
        requireManager(user);
        if (!"ADMIN".equals(user.getRole()) && campaign.getOwnerId() != user.getId())
            throw new SecurityException("Chiến dịch không thuộc tổ chức của bạn.");
    }
    private FinanceCampaign campaign(Connection c, long id) throws SQLException {
        FinanceCampaign campaign = campaigns.find(c,id);
        if (campaign == null) throw new BusinessException("Không tìm thấy chiến dịch.");
        return campaign;
    }
    public List<FinanceCampaign> campaigns(SessionUser user, boolean manage) {
        requireLogin(user);
        if (manage) requireManager(user);
        return Tx.run(c -> campaigns.list(c,user,manage));
    }
    public List<Donation> donations(SessionUser user, boolean manage, long campaignId, String status) {
        requireLogin(user);
        if (manage) requireManager(user);
        if (!List.of("","PENDING","CONFIRMED","REJECTED").contains(status)) throw new BusinessException("Trạng thái không hợp lệ.");
        return Tx.run(c -> {
            if (manage && campaignId > 0) requireOwner(user,campaign(c,campaignId));
            return donations.list(c,user,manage,campaignId,status);
        });
    }
    public static int calculateProgressPercent(BigDecimal totalConfirmed, BigDecimal goalAmount) {
        if (totalConfirmed == null || totalConfirmed.signum() <= 0
                || goalAmount == null || goalAmount.signum() <= 0) {
            return 0;
        }
        return totalConfirmed.multiply(BigDecimal.valueOf(100))
                .divide(goalAmount, 0, RoundingMode.HALF_UP)
                .intValue();
    }
    public static String publicDonorName(Donation d) {
        if (d == null || d.isAnonymous()) return ANONYMOUS_LABEL;
        String name = d.getDonorName();
        return name == null || name.isBlank() ? ANONYMOUS_LABEL : name;
    }
    public FinanceCampaign publicCampaign(long campaignId) {
        return Tx.run(c -> {
            FinanceCampaign fc = campaigns.find(c, campaignId);
            if (fc == null || !PUBLIC_CAMPAIGN_STATUSES.contains(fc.getStatus())) return null;
            return fc;
        });
    }
    public List<FinanceCampaign> publicAcceptingCampaigns() {
        return Tx.run(campaigns::listPublicAccepting);
    }
    public List<FinanceCampaign> publicFinanceCampaigns() {
        return Tx.run(campaigns::listPublicAll);
    }
    public static BigDecimal calculateBalance(BigDecimal totalConfirmed, BigDecimal totalExpense) {
        BigDecimal income = totalConfirmed == null ? BigDecimal.ZERO : totalConfirmed;
        BigDecimal spent = totalExpense == null ? BigDecimal.ZERO : totalExpense;
        return income.subtract(spent);
    }
    public CampaignFinanceReport publicFinance(long campaignId) {
        return Tx.run(c -> {
            FinanceCampaign fc = campaigns.find(c, campaignId);
            if (fc == null || !PUBLIC_CAMPAIGN_STATUSES.contains(fc.getStatus())) return null;
            BigDecimal totalConfirmed = donations.sumConfirmed(c, campaignId);
            long confirmedCount = donations.countConfirmed(c, campaignId);
            int percent = calculateProgressPercent(totalConfirmed, fc.getGoalAmount());
            DonationSummary summary = new DonationSummary(campaignId, totalConfirmed, fc.getGoalAmount(), percent, confirmedCount);

            BigDecimal totalExpense = expenses.sumByCampaign(c, campaignId);
            BigDecimal balance = calculateBalance(totalConfirmed, totalExpense);

            List<Donation> donorList = donations.findConfirmedByCampaign(c, campaignId);
            for (Donation d : donorList) {
                d.setDonorName(publicDonorName(d));
                d.setUserId(null);
                d.setProofImage(null);
            }
            List<Expense> expenseList = expenses.findByCampaign(c, campaignId);
            for (Expense e : expenseList) {
                e.setProofImage(null);
                e.setCreatedBy(0);
            }
            return new CampaignFinanceReport(fc, summary, totalExpense, balance, donorList, expenseList);
        });
    }
    public DonationSummary campaignSummary(long campaignId) {
        return Tx.run(c -> {
            FinanceCampaign fc = campaign(c, campaignId);
            BigDecimal total = donations.sumConfirmed(c, campaignId);
            long count = donations.countConfirmed(c, campaignId);
            int percent = calculateProgressPercent(total, fc.getGoalAmount());
            return new DonationSummary(campaignId, total, fc.getGoalAmount(), percent, count);
        });
    }
    public List<Donation> publicDonors(long campaignId) {
        return Tx.run(c -> {
            List<Donation> list = donations.findConfirmedByCampaign(c, campaignId);
            for (Donation d : list) {
                d.setDonorName(publicDonorName(d));
                d.setUserId(null);
                d.setProofImage(null);
            }
            return list;
        });
    }
    public long donate(SessionUser user, long campaignId, String amount, String message, boolean anonymous, InputStream proof) {
        requireLogin(user);
        return donate(user, null, campaignId, amount, message, anonymous, proof);
    }
    public long donate(SessionUser user, String guestDonorName, long campaignId, String amount, String message, boolean anonymous, InputStream proof) {
        Donation d = new Donation();
        d.setCampaignId(campaignId);
        if (user != null) {
            d.setUserId(user.getId());
            d.setDonorName(FinanceValidation.text(user.getFullName(), 100, true));
        } else {
            d.setUserId(null);
            String name = guestDonorName == null ? "" : guestDonorName.trim();
            if (name.isEmpty() || name.length() > 100)
                throw new BusinessException("Vui lòng nhập tên nhà hảo tâm (tối đa 100 ký tự).");
            d.setDonorName(name);
        }
        d.setAmount(FinanceValidation.amount(amount));
        d.setMessage(FinanceValidation.text(message, 500, false));
        d.setAnonymous(anonymous);
        String stored = proofs.save(proof, "proofs", ProofStorage.DONATION_MAX_BYTES);
        d.setProofImage(stored);
        try {
            return Tx.run(c -> {
                FinanceCampaign campaign = campaign(c, campaignId);
                if (!List.of("APPROVED", "ONGOING").contains(campaign.getStatus()))
                    throw new BusinessException("Chiến dịch này hiện không nhận quyên góp.");
                long id = donations.insert(c, d);
                audit.insert(c, user == null ? null : user.getId(), "DONATION_CREATE", "DONATION", id,
                    "campaign=" + campaignId + "; amount=" + d.getAmount());
                notifications.notify(c, campaign.getOwnerId(),
                    "Có khoản quyên góp mới " + d.getAmount().toPlainString() + "đ cho chiến dịch \""
                        + campaign.getTitle() + "\" đang chờ xác nhận.",
                    "/org/donations?campaignId=" + campaignId);
                return id;
            });
        } catch (RuntimeException e) { proofs.delete(stored); throw e; }
    }
    public void decide(SessionUser user, long id, String status) {
        requireManager(user);
        if (status == null || !List.of("CONFIRMED","REJECTED").contains(status)) throw new BusinessException("Chỉ được xác nhận hoặc từ chối quyên góp.");
        Tx.run(c -> {
            Donation d = donations.find(c,id,true);
            if (d == null) throw new BusinessException("Quyên góp không còn tồn tại.");
            FinanceCampaign camp = campaign(c, d.getCampaignId());
            requireOwner(user, camp);
            FinanceRules.assertNotLocked(c, d.getCampaignId());   // chiến dịch COMPLETED: khóa thu chi
            if (!donations.decide(c,id,status)) throw new BusinessException("Quyên góp đã được xử lý. Vui lòng tải lại danh sách.");
            String auditAction = "CONFIRMED".equals(status) ? "DONATION_CONFIRM" : "DONATION_REJECT";
            audit.insert(c,user.getId(),auditAction,"DONATION",id,"campaign=" + d.getCampaignId());
            if (d.getUserId() != null) {
                notifications.notify(c, d.getUserId(),
                    "Khoản quyên góp " + d.getAmount().toPlainString() + "đ cho chiến dịch \""
                        + camp.getTitle() + "\" đã được " + ("CONFIRMED".equals(status) ? "xác nhận." : "từ chối."),
                    "/account/donations");
            }
            return null;
        });
    }
    public List<Expense> expenses(SessionUser user, long campaignId) {
        requireManager(user);
        return Tx.run(c -> {
            if (campaignId > 0) requireOwner(user,campaign(c,campaignId));
            return expenses.list(c,user,campaignId);
        });
    }
    public Expense expense(SessionUser user, long id) {
        requireManager(user);
        return Tx.run(c -> checkedExpense(c,user,id,false));
    }
    private Expense checkedExpense(Connection c, SessionUser user, long id, boolean lock) throws SQLException {
        Expense e = expenses.find(c,id,lock);
        if (e == null) throw new BusinessException("Khoản chi không còn tồn tại.");
        requireOwner(user,campaign(c,e.getCampaignId())); return e;
    }
    public long saveExpense(SessionUser user, long id, long campaignId, String title, String amount, String date, InputStream proof) {
        requireManager(user);
        Expense value = new Expense(); value.setTitle(FinanceValidation.text(title,200,true));
        value.setAmount(FinanceValidation.amount(amount)); value.setSpentDate(FinanceValidation.spentDate(date));
        String stored = proofs.save(proof);
        String[] oldProof = {null};
        try {
            long savedId = Tx.run(c -> {
                if (id > 0) {
                    Expense old = checkedExpense(c,user,id,true);
                    // Không cho đổi chiến dịch của khoản chi bằng cách sửa tham số form.
                    if (campaignId != old.getCampaignId()) throw new BusinessException("Không được chuyển khoản chi sang chiến dịch khác.");
                    oldProof[0] = old.getProofImage(); value.setId(id); value.setCampaignId(old.getCampaignId());
                } else {
                    requireOwner(user,campaign(c,campaignId)); value.setCampaignId(campaignId); value.setCreatedBy(user.getId());
                }
                // Luật tài chính: chiến dịch COMPLETED bị khóa; tổng chi không vượt tổng thu đã xác nhận.
                FinanceRules.assertCanSpend(c, value.getCampaignId(), value.getAmount(), id > 0 ? id : 0);
                value.setProofImage(stored == null ? oldProof[0] : stored);
                if (value.getProofImage() == null) throw new BusinessException("Khoản chi phải có ảnh chứng từ.");
                if (id > 0) expenses.update(c,value); else value.setId(expenses.insert(c,value));
                audit.insert(c,user.getId(),id > 0 ? "EXPENSE_UPDATE" : "EXPENSE_CREATE","EXPENSE",value.getId(),
                    "campaign=" + campaignId + "; amount=" + value.getAmount() + "; title=" + value.getTitle());
                return value.getId();
            });
            if (stored != null) proofs.delete(oldProof[0]);
            return savedId;
        } catch (RuntimeException e) { proofs.delete(stored); throw e; }
    }
    public void deleteExpense(SessionUser user, long id) {
        requireManager(user);
        String old = Tx.run(c -> {
            Expense e = checkedExpense(c,user,id,true);
            FinanceRules.assertNotLocked(c, e.getCampaignId());   // chiến dịch COMPLETED: không xóa được
            expenses.delete(c,id);
            audit.insert(c,user.getId(),"EXPENSE_DELETE","EXPENSE",id,
                "campaign=" + e.getCampaignId() + "; amount=" + e.getAmount() + "; title=" + e.getTitle());
            return e.getProofImage();
        });
        proofs.delete(old);
    }
    public Path proof(SessionUser user, String type, long id) {
        requireLogin(user);
        String relative = Tx.run(c -> {
            if ("expense".equals(type)) return checkedExpense(c,user,id,false).getProofImage();
            if (!"donation".equals(type)) throw new BusinessException("Loại chứng từ không hợp lệ.");
            Donation d = donations.find(c,id,false);
            if (d == null) throw new BusinessException("Không tìm thấy chứng từ.");
            if (d.getUserId() == null || d.getUserId() != user.getId()) requireOwner(user,campaign(c,d.getCampaignId()));
            return d.getProofImage();
        });
        return proofs.resolve(relative);
    }
    private void requireLogin(SessionUser user) {
        if (user == null) throw new SecurityException("Bạn cần đăng nhập.");
    }
}
