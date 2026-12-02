package com.volunteerhub.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TokenUtilTest {
    @Test void sha256KnownVector() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", TokenUtil.sha256Hex("abc"));
    }
    @Test void tokensAreUniqueAndUrlSafe() {
        String a = TokenUtil.newToken(), b = TokenUtil.newToken();
        assertNotEquals(a, b);
        assertTrue(a.matches("[A-Za-z0-9_-]{43}"));
    }
}
