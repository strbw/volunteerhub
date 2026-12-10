package com.volunteerhub.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PasswordUtilTest {
    @Test void hashAndVerify() {
        String h = PasswordUtil.hash("Vh@12345");
        assertNotEquals("Vh@12345", h);
        assertTrue(PasswordUtil.verify("Vh@12345", h));
        assertFalse(PasswordUtil.verify("sai-mat-khau", h));
    }
    @Test void badHashDoesNotThrow() { assertFalse(PasswordUtil.verify("x", "khong-phai-hash")); }
    @Test void seedHashMatches() {
        // hash trong seed.sql phải khớp mật khẩu mẫu Vh@12345
        assertTrue(PasswordUtil.verify("Vh@12345", "$2a$10$P8IXFQVTIfQWt2PORZI5heYh9GZMoKa51rpFlU1dfWsuwjow5R7vS"));
    }
}
