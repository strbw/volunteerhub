package com.volunteerhub.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RegistrationRulesTest {
    @Test void openStatuses() {
        assertTrue(RegistrationRules.isOpen("APPROVED"));
        assertTrue(RegistrationRules.isOpen("ONGOING"));
        assertFalse(RegistrationRules.isOpen("DRAFT"));
        assertFalse(RegistrationRules.isOpen("COMPLETED"));
        assertFalse(RegistrationRules.isOpen(null));
    }
    @Test void registerActions() {
        assertEquals("INSERT", RegistrationRules.registerAction(null));
        assertEquals("REACTIVATE", RegistrationRules.registerAction("CANCELLED"));
        assertEquals("REJECTED", RegistrationRules.registerAction("REJECTED"));
        assertEquals("DUPLICATE", RegistrationRules.registerAction("PENDING"));
        assertEquals("DUPLICATE", RegistrationRules.registerAction("APPROVED"));
    }
    @Test void quotaBoundary() {
        assertFalse(RegistrationRules.isFull(49, 50));
        assertTrue(RegistrationRules.isFull(50, 50));
        assertTrue(RegistrationRules.isFull(51, 50));
    }
    @Test void cancelRules() {
        assertTrue(RegistrationRules.canCancel("PENDING", "APPROVED", false));
        assertTrue(RegistrationRules.canCancel("APPROVED", "ONGOING", false));
        assertFalse(RegistrationRules.canCancel("APPROVED", "ONGOING", true));      // đã điểm danh
        assertFalse(RegistrationRules.canCancel("APPROVED", "COMPLETED", false));
        assertFalse(RegistrationRules.canCancel("CANCELLED", "APPROVED", false));
        assertFalse(RegistrationRules.canCancel("REJECTED", "APPROVED", false));
    }
    @Test void attendanceAndLifecycle() {
        assertTrue(RegistrationRules.canMarkAttendance("APPROVED", "ONGOING"));
        assertFalse(RegistrationRules.canMarkAttendance("PENDING", "ONGOING"));
        assertFalse(RegistrationRules.canMarkAttendance("APPROVED", "APPROVED"));
        assertTrue(RegistrationRules.canStart("APPROVED"));
        assertFalse(RegistrationRules.canStart("ONGOING"));
        assertTrue(RegistrationRules.canComplete("ONGOING"));
        assertFalse(RegistrationRules.canComplete("APPROVED"));
    }
}
