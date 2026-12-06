package com.volunteerhub.service;

import com.volunteerhub.dao.*;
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
            requireOwner(user,campaign(c,d.getCampaignId()));
            if (!donations.decide(c,id,status)) throw new BusinessException("Quyên góp đã được xử lý. Vui lòng tải lại danh sách.");
            String auditAction = "CONFIRMED".equals(status) ? "DONATION_CONFIRM" : "DONATION_REJECT";
            audit.insert(c,user.getId(),auditAction,"DONATION",id,"campaign=" + d.getCampaignId());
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
