package com.volunteerhub.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ValidationUtilTest {
    @Test void emailValid() { assertTrue(ValidationUtil.isEmail("a.b@vh.com")); }
    @Test void emailInvalid() {
        assertFalse(ValidationUtil.isEmail("abc"));
        assertFalse(ValidationUtil.isEmail("a@b"));
        assertFalse(ValidationUtil.isEmail(null));
    }
    @Test void emailNormalize() { assertEquals("a@vh.com", ValidationUtil.normalizeEmail("  A@VH.com ")); }
    @Test void passwordRules() {
        assertTrue(ValidationUtil.isStrongPassword("Vh@12345"));
        assertFalse(ValidationUtil.isStrongPassword("12345678"));   // thiếu chữ
        assertFalse(ValidationUtil.isStrongPassword("abcdefgh"));   // thiếu số
        assertFalse(ValidationUtil.isStrongPassword("a1"));         // quá ngắn
    }
    @Test void phoneRules() {
        assertTrue(ValidationUtil.isValidPhone(""));
        assertTrue(ValidationUtil.isValidPhone("0912345678"));
        assertTrue(ValidationUtil.isValidPhone("+84912345678"));
        assertFalse(ValidationUtil.isValidPhone("123"));
    }
}
