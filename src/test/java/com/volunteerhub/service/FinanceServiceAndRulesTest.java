package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.util.BusinessException;
import com.volunteerhub.util.ProofStorage;
import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FinanceServiceAndRulesTest {

    @TempDir
    Path tempDir;

    private static Connection mockFinanceConnection(String campaignStatus, BigDecimal confirmedSum, BigDecimal expenseSum) {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class },
                (connProxy, connMethod, connArgs) -> {
                    if (!"prepareStatement".equals(connMethod.getName())) return null;
                    String sql = String.valueOf(connArgs[0]);
                    return Proxy.newProxyInstance(
                            PreparedStatement.class.getClassLoader(),
                            new Class<?>[] { PreparedStatement.class },
                            (psProxy, psMethod, psArgs) -> {
                                if (!"executeQuery".equals(psMethod.getName())) return null;
                                boolean[] nextCalled = { false };
                                return Proxy.newProxyInstance(
                                        ResultSet.class.getClassLoader(),
                                        new Class<?>[] { ResultSet.class },
                                        (rsProxy, rsMethod, rsArgs) -> {
                                            String name = rsMethod.getName();
                                            if ("next".equals(name)) {
                                                if (nextCalled[0]) return false;
                                                nextCalled[0] = true;
                                                if (sql.contains("FROM campaigns")) return campaignStatus != null;
                                                return true;
                                            }
                                            if ("getLong".equals(name)) return 2L;
                                            if ("getInt".equals(name)) return 30;
                                            if ("getString".equals(name)) return campaignStatus;
                                            if ("getBigDecimal".equals(name)) {
                                                if (sql.contains("FROM donations")) return confirmedSum;
                                                if (sql.contains("FROM expenses")) return expenseSum;
                                                return BigDecimal.ZERO;
                                            }
                                            return null;
                                        });
                            });
                });
    }

    @Test
    void financeRules_assertNotLocked_blocksCompletedAndMissingCampaigns() {
        Connection completed = mockFinanceConnection("COMPLETED", BigDecimal.ZERO, BigDecimal.ZERO);
        Connection missing = mockFinanceConnection(null, BigDecimal.ZERO, BigDecimal.ZERO);
        Connection ongoing = mockFinanceConnection("ONGOING", BigDecimal.ZERO, BigDecimal.ZERO);

        BusinessException compEx = assertThrows(BusinessException.class,
                () -> FinanceRules.assertNotLocked(completed, 3L));
        assertTrue(compEx.getMessage().contains("đã hoàn thành"));
        assertThrows(BusinessException.class, () -> FinanceRules.assertNotLocked(missing, 999L));
        assertDoesNotThrow(() -> FinanceRules.assertNotLocked(ongoing, 2L));
    }

    @Test
    void financeRules_assertCanSpend_blocksOneDongOverConfirmedIncomeAndAllowsExactMatch() {
        Connection conn = mockFinanceConnection("ONGOING", new BigDecimal("5000000"), BigDecimal.ZERO);

        assertDoesNotThrow(() -> FinanceRules.assertCanSpend(conn, 2L, new BigDecimal("5000000"), 0L));

        BusinessException overEx = assertThrows(BusinessException.class,
                () -> FinanceRules.assertCanSpend(conn, 2L, new BigDecimal("5000001"), 0L));
        assertTrue(overEx.getMessage().contains("vượt tổng thu đã xác nhận"));

        Connection completed = mockFinanceConnection("COMPLETED", new BigDecimal("5000000"), BigDecimal.ZERO);
        assertThrows(BusinessException.class,
                () -> FinanceRules.assertCanSpend(completed, 3L, new BigDecimal("1000"), 0L));
    }

    @Test
    void financeService_roleAndInputGuardsBeforeDatabaseAccess() {
        FinanceService svc = new FinanceService();
        SessionUser volunteer = new SessionUser(4L, "Khoa", "vol@vh.com", "VOLUNTEER");
        SessionUser org = new SessionUser(2L, "Tam", "org@vh.com", "ORG");

        assertThrows(SecurityException.class, () -> FinanceService.requireManager(null));
        assertThrows(SecurityException.class, () -> FinanceService.requireManager(volunteer));
        assertDoesNotThrow(() -> FinanceService.requireManager(org));

        assertThrows(SecurityException.class, () -> svc.donations(null, false, 0, ""));
        assertThrows(SecurityException.class, () -> svc.donations(volunteer, true, 0, ""));
        assertThrows(BusinessException.class, () -> svc.donations(org, true, 0, "INVALID_STATUS"));

        assertThrows(SecurityException.class, () -> svc.decide(volunteer, 1L, "CONFIRMED"));
        assertThrows(BusinessException.class, () -> svc.decide(org, 1L, "PENDING"));
        assertThrows(BusinessException.class, () -> svc.decide(org, 1L, null));

        assertThrows(SecurityException.class, () -> svc.expenses(volunteer, 0));
        assertThrows(SecurityException.class, () -> svc.deleteExpense(volunteer, 1L));
        assertThrows(SecurityException.class, () -> svc.proof(null, "donation", 1L));
    }

    @Test
    void financeService_donateAndExpenseRejectInvalidInputsAndFakeProofs() {
        FinanceService svc = new FinanceService();
        SessionUser org = new SessionUser(2L, "Tam", "org@vh.com", "ORG");
        String tomorrow = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(1).toString();
        String today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toString();

        assertThrows(BusinessException.class, () ->
                svc.donate(null, "   ", 1L, "100000", "Ung ho", false, null));
        assertThrows(BusinessException.class, () ->
                svc.donate(null, "a".repeat(101), 1L, "100000", "Ung ho", false, null));
        assertThrows(BusinessException.class, () ->
                svc.donate(null, "Khach A", 1L, "0", "Ung ho", false, null));
        assertThrows(BusinessException.class, () ->
                svc.donate(null, "Khach A", 1L, "100000", "m".repeat(501), false, null));
        assertThrows(BusinessException.class, () ->
                svc.donate(null, "Khach A", 1L, "100000", "Ung ho", false,
                        new ByteArrayInputStream("not an image".getBytes(StandardCharsets.UTF_8))));

        assertThrows(SecurityException.class, () ->
                svc.saveExpense(null, 0, 2L, "Mua sach", "100000", today, null));
        assertThrows(BusinessException.class, () ->
                svc.saveExpense(org, 0, 2L, "   ", "100000", today, null));
        assertThrows(BusinessException.class, () ->
                svc.saveExpense(org, 0, 2L, "Mua sach", "-500", today, null));
        assertThrows(BusinessException.class, () ->
                svc.saveExpense(org, 0, 2L, "Mua sach", "100000", tomorrow, null));
        assertThrows(BusinessException.class, () ->
                svc.saveExpense(org, 0, 2L, "Mua sach", "100000", today,
                        new ByteArrayInputStream("MZ fake exe".getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void proofStorage_rejectsUnsupportedFormatsSubdirsAndEmptyInput() {
        ProofStorage storage = new ProofStorage(tempDir);
        assertNull(storage.save(null));
        assertNull(storage.resolve(null));
        assertThrows(IllegalArgumentException.class, () ->
                storage.save(new ByteArrayInputStream(new byte[] { 1, 2, 3 }), "avatars", 1024));
        assertThrows(BusinessException.class, () ->
                storage.save(new ByteArrayInputStream(new byte[0]), "proofs", ProofStorage.DONATION_MAX_BYTES));
        assertThrows(BusinessException.class, () ->
                storage.save(new ByteArrayInputStream("%PDF-1.7\nfake".getBytes(StandardCharsets.US_ASCII)),
                        "proofs", ProofStorage.DONATION_MAX_BYTES));
        assertEquals(FinanceService.ANONYMOUS_LABEL, FinanceService.publicDonorName(null));
        assertEquals(new BigDecimal("-500"), FinanceService.calculateBalance(new BigDecimal("1000"), new BigDecimal("1500")));
    }
}
