package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    @Test
    void sanitizeLink_allowsOnlySafeRelativePaths() {
        assertEquals("/org/campaigns", NotificationService.sanitizeLink("/org/campaigns"));
        assertEquals("/campaigns/detail?id=1", NotificationService.sanitizeLink("  /campaigns/detail?id=1  "));
        assertNull(NotificationService.sanitizeLink(null));
        assertNull(NotificationService.sanitizeLink("   "));
        assertNull(NotificationService.sanitizeLink("https://evil.example/phish"));
        assertNull(NotificationService.sanitizeLink("//evil.example/phish"));
        assertNull(NotificationService.sanitizeLink("org/campaigns"));
    }

    @Test
    void listAndMarkRequireLogin() {
        NotificationService service = new NotificationService();
        assertEquals(0, service.countUnread(null));
        assertThrows(SecurityException.class, () -> service.list(null));
        assertThrows(SecurityException.class, () -> service.markReadAndGetLink(null, 1L));
        assertThrows(SecurityException.class, () -> service.markAllRead(null));
    }
}
