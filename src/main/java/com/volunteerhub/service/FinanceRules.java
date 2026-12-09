package com.volunteerhub.service;

import com.volunteerhub.dao.CampaignLockDAO;
import com.volunteerhub.dto.CampaignRef;
import com.volunteerhub.util.BusinessException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Hai luật tài chính theo kế hoạch, dùng bên trong Tx.run của FinanceService (dùng chung Connection c):
 *   1. Chiến dịch COMPLETED -> khóa mọi thay đổi thu/chi.
 *   2. Tổng chi không được vượt tổng thu đã xác nhận (CONFIRMED).
 * Cả hai khóa dòng chiến dịch (FOR UPDATE) nên hai yêu cầu chi đồng thời không cùng lọt qua kiểm tra.
 */
public final class FinanceRules {
    private static final CampaignLockDAO LOCKS = new CampaignLockDAO();

    private FinanceRules() { }

    /** Gọi trước khi XÓA khoản chi, hoặc trước khi xác nhận/từ chối quyên góp. */
    public static void assertNotLocked(Connection c, long campaignId) throws SQLException {
        CampaignRef ref = LOCKS.lock(c, campaignId);
        if (ref == null) throw new BusinessException("Không tìm thấy chiến dịch.");
        if ("COMPLETED".equals(ref.getStatus()))
            throw new BusinessException("Chiến dịch đã hoàn thành, không thể thay đổi thu chi.");
    }

    /** Gọi trước khi THÊM hoặc SỬA khoản chi. excludeExpenseId = id khoản đang sửa (0 nếu thêm mới). */
    public static void assertCanSpend(Connection c, long campaignId, BigDecimal amount, long excludeExpenseId)
            throws SQLException {
        assertNotLocked(c, campaignId);
        BigDecimal income = sum(c, "SELECT COALESCE(SUM(amount), 0) FROM donations WHERE campaign_id = ? AND status = 'CONFIRMED'",
                campaignId, null);
        BigDecimal spent = sum(c, "SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE campaign_id = ? AND id <> ?",
                campaignId, excludeExpenseId);
        if (exceeds(income, spent, amount))
            throw new BusinessException("Tổng chi (" + spent.add(amount).toPlainString()
                    + "đ) vượt tổng thu đã xác nhận (" + income.toPlainString() + "đ).");
    }

    /** Luật thuần để test: (đã chi + khoản mới) > tổng thu ? */
    public static boolean exceeds(BigDecimal income, BigDecimal spent, BigDecimal amount) {
        return spent.add(amount).compareTo(income) > 0;
    }

    private static BigDecimal sum(Connection c, String sql, long campaignId, Long excludeId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, campaignId);
            if (excludeId != null) ps.setLong(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }
}
