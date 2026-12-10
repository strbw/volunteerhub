package com.volunteerhub.util;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dto.OwnCampaign;
import com.volunteerhub.dto.PageResult;
import com.volunteerhub.dto.RegistrationView;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegistrationRulesTest {
    @Test void openStatuses() {
        assertTrue(RegistrationRules.isOpen("APPROVED"));
        assertTrue(RegistrationRules.isOpen("ONGOING"));
        assertFalse(RegistrationRules.isOpen("DRAFT"));
        assertFalse(RegistrationRules.isOpen("PENDING"));
        assertFalse(RegistrationRules.isOpen("REJECTED"));
        assertFalse(RegistrationRules.isOpen("CANCELLED"));
        assertFalse(RegistrationRules.isOpen("COMPLETED"));
        assertFalse(RegistrationRules.isOpen(""));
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
        assertFalse(RegistrationRules.isFull(0, 1));
        assertFalse(RegistrationRules.isFull(49, 50));
        assertTrue(RegistrationRules.isFull(50, 50));
        assertTrue(RegistrationRules.isFull(51, 50));
    }

    @Test void cancelRules() {
        assertTrue(RegistrationRules.canCancel("PENDING", "APPROVED", false));
        assertTrue(RegistrationRules.canCancel("APPROVED", "ONGOING", false));
        assertFalse(RegistrationRules.canCancel("APPROVED", "ONGOING", true));      // đã điểm danh
        assertFalse(RegistrationRules.canCancel("APPROVED", "COMPLETED", false));
        assertFalse(RegistrationRules.canCancel("APPROVED", "CANCELLED", false));
        assertFalse(RegistrationRules.canCancel("APPROVED", null, false));
        assertFalse(RegistrationRules.canCancel("CANCELLED", "APPROVED", false));
        assertFalse(RegistrationRules.canCancel("REJECTED", "APPROVED", false));
        assertFalse(RegistrationRules.canCancel(null, "APPROVED", false));
    }

    @Test void attendanceAndLifecycle() {
        assertTrue(RegistrationRules.canMarkAttendance("APPROVED", "ONGOING"));
        assertFalse(RegistrationRules.canMarkAttendance("PENDING", "ONGOING"));
        assertFalse(RegistrationRules.canMarkAttendance("APPROVED", "APPROVED"));
        assertFalse(RegistrationRules.canMarkAttendance("APPROVED", "COMPLETED"));
        assertFalse(RegistrationRules.canMarkAttendance(null, "ONGOING"));

        assertTrue(RegistrationRules.canStart("APPROVED"));
        assertFalse(RegistrationRules.canStart("ONGOING"));
        assertFalse(RegistrationRules.canStart("DRAFT"));
        assertFalse(RegistrationRules.canStart(null));

        assertTrue(RegistrationRules.canComplete("ONGOING"));
        assertFalse(RegistrationRules.canComplete("APPROVED"));
        assertFalse(RegistrationRules.canComplete("COMPLETED"));
        assertFalse(RegistrationRules.canComplete(null));
    }

    @Test void dtoHelperFlagsAndPagination() {
        RegistrationView rv = new RegistrationView();
        rv.setStatus("APPROVED");
        rv.setCampaignStatus("ONGOING");
        rv.setAttended(false);
        assertTrue(rv.isCancellable());
        assertTrue(rv.isAttendanceOpen());

        rv.setAttended(true);
        assertFalse(rv.isCancellable());

        OwnCampaign own = new OwnCampaign();
        own.setStatus("APPROVED");
        assertTrue(own.isStartable());
        assertFalse(own.isCompletable());
        own.setStatus("ONGOING");
        assertFalse(own.isStartable());
        assertTrue(own.isCompletable());

        PageResult<String> p1 = new PageResult<>(List.of("a", "b"), 1, 2, 5);
        assertEquals(3, p1.getTotalPages());
        assertFalse(p1.isHasPrevious());
        assertTrue(p1.isHasNext());

        PageResult<String> empty = new PageResult<>(null, 1, 6, 0);
        assertTrue(empty.getItems().isEmpty());
        assertEquals(1, empty.getTotalPages());
        assertFalse(empty.isHasPrevious());
        assertFalse(empty.isHasNext());
    }
}
