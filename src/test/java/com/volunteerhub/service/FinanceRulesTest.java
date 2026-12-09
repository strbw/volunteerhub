package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class FinanceRulesTest {
    private static BigDecimal b(String s) { return new BigDecimal(s); }

    @Test void withinIncomeIsAllowed() {
        assertFalse(FinanceRules.exceeds(b("10000000"), b("4000000"), b("6000000")));   // bằng đúng tổng thu: được
        assertFalse(FinanceRules.exceeds(b("10000000"), b("0"), b("1")));
    }
    @Test void overIncomeIsBlocked() {
        assertTrue(FinanceRules.exceeds(b("10000000"), b("4000000"), b("6000001")));    // vượt 1 đồng
        assertTrue(FinanceRules.exceeds(b("0"), b("0"), b("1")));                       // chưa có thu thì không chi được
    }
}
