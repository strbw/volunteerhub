package com.volunteerhub.service;

import com.volunteerhub.dto.DonationSummary;
import com.volunteerhub.model.Donation;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DonationSummaryTest {

    @Test
    void calculatesProgressPercentSafely() {
        assertEquals(0, FinanceService.calculateProgressPercent(BigDecimal.ZERO, new BigDecimal("1000000")));
        assertEquals(0, FinanceService.calculateProgressPercent(new BigDecimal("500000"), BigDecimal.ZERO));
        assertEquals(0, FinanceService.calculateProgressPercent(null, new BigDecimal("1000000")));
        assertEquals(0, FinanceService.calculateProgressPercent(new BigDecimal("500000"), null));
        assertEquals(25, FinanceService.calculateProgressPercent(new BigDecimal("250000"), new BigDecimal("1000000")));
        assertEquals(150, FinanceService.calculateProgressPercent(new BigDecimal("1500000"), new BigDecimal("1000000")));

        DonationSummary overGoal = new DonationSummary(1L, new BigDecimal("1500000"), new BigDecimal("1000000"), 150, 3L);
        assertEquals(150, overGoal.getProgressPercent());
        assertEquals(100, overGoal.getProgressBarPercent());
    }

    @Test
    void masksAnonymousDonorNameOnPublicList() {
        Donation anon = new Donation();
        anon.setDonorName("Nguyen Van A");
        anon.setAnonymous(true);
        assertEquals("Nhà hảo tâm ẩn danh", FinanceService.publicDonorName(anon));

        Donation named = new Donation();
        named.setDonorName("Khách A");
        named.setAnonymous(false);
        assertEquals("Khách A", FinanceService.publicDonorName(named));

        Donation blank = new Donation();
        blank.setDonorName("   ");
        blank.setAnonymous(false);
        assertEquals("Nhà hảo tâm ẩn danh", FinanceService.publicDonorName(blank));
    }

    @Test
    void calculatesBalanceSafely() {
        assertEquals(new BigDecimal("6000000"),
                FinanceService.calculateBalance(new BigDecimal("10000000"), new BigDecimal("4000000")));
        assertEquals(new BigDecimal("10000000"),
                FinanceService.calculateBalance(new BigDecimal("10000000"), null));
        assertEquals(BigDecimal.ZERO, FinanceService.calculateBalance(null, null));
    }
}
