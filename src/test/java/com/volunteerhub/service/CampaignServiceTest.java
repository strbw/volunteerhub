package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.util.BusinessException;
import java.math.BigDecimal;
import java.sql.Timestamp;
import org.junit.jupiter.api.Test;

class CampaignServiceTest {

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
    void validateCampaignInput_rejectsBlankTitleAndInvalidDates() {
        Timestamp start = CampaignService.parseVietnamDateTime("2026-12-10T08:00", "ngày bắt đầu");
        Timestamp endBefore = CampaignService.parseVietnamDateTime("2026-12-09T08:00", "ngày kết thúc");

        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "   ", "Quy Nhơn", "", start, start, 10, BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> CampaignService.validateCampaignInput(
                "Chiến dịch", "Quy Nhơn", "", start, endBefore, 10, BigDecimal.ZERO));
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
        assertEquals(new BigDecimal("5000000"), CampaignService.parseGoalAmount("5000000"));
        assertThrows(BusinessException.class, () -> CampaignService.parseGoalAmount("-1000"));
        assertThrows(BusinessException.class, () -> CampaignService.parseGoalAmount("100.5"));
        assertThrows(BusinessException.class, () -> CampaignService.parseGoalAmount("abc"));
        assertThrows(BusinessException.class, () -> CampaignService.parseGoalAmount("1000000000000000"));
    }

    @Test
    void vietnamDateTime_roundTripExact() {
        Timestamp ts = CampaignService.parseVietnamDateTime("2026-12-15T14:30", "ngày bắt đầu");
        assertEquals("2026-12-15T14:30", CampaignService.formatVietnamDateTime(ts));
        assertThrows(BusinessException.class, () -> CampaignService.parseVietnamDateTime("not-a-date", "ngày bắt đầu"));
    }

    @Test
    void normalizePage_clampsOutOfRangePages() {
        assertEquals(1, CampaignService.normalizePage(0, 20, 6));
        assertEquals(1, CampaignService.normalizePage(-1, 20, 6));
        assertEquals(2, CampaignService.normalizePage(2, 20, 6));
        assertEquals(4, CampaignService.normalizePage(9999, 20, 6));
        assertEquals(1, CampaignService.normalizePage(5, 0, 6));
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

        assertTrue(CampaignService.isPubliclyVisible("APPROVED"));
        assertTrue(CampaignService.isPubliclyVisible("ONGOING"));
        assertTrue(CampaignService.isPubliclyVisible("COMPLETED"));
        assertFalse(CampaignService.isPubliclyVisible("DRAFT"));
        assertFalse(CampaignService.isPubliclyVisible("PENDING"));
        assertFalse(CampaignService.isPubliclyVisible("REJECTED"));
        assertFalse(CampaignService.isPubliclyVisible("CANCELLED"));
    }
}
