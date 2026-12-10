package com.volunteerhub.util;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileUtilAndValidationEdgeTest {

    @TempDir
    Path tempDir;
    private String previousUploadDir;

    @BeforeEach
    void setUp() {
        previousUploadDir = System.getProperty("UPLOAD_DIR");
        System.setProperty("UPLOAD_DIR", tempDir.toAbsolutePath().toString());
    }

    @AfterEach
    void tearDown() {
        if (previousUploadDir == null) {
            System.clearProperty("UPLOAD_DIR");
        } else {
            System.setProperty("UPLOAD_DIR", previousUploadDir);
        }
    }

    @Test
    void saveImage_acceptsValidJpgAndPngMagicBytesAndDeletesCleanly() throws Exception {
        byte[] jpg = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16};
        String jpgRel = FileUtil.saveImage(new ByteArrayInputStream(jpg), "avatars", 2 * 1024 * 1024);
        assertTrue(jpgRel.matches("^avatars/[a-f0-9\\-]{36}\\.jpg$"));
        Path jpgPath = FileUtil.resolve(jpgRel);
        assertNotNull(jpgPath);
        assertTrue(Files.isRegularFile(jpgPath));

        byte[] png = new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
        String pngRel = FileUtil.saveImage(new ByteArrayInputStream(png), "proofs", 2 * 1024 * 1024);
        assertTrue(pngRel.matches("^proofs/[a-f0-9\\-]{36}\\.png$"));
        assertTrue(Files.isRegularFile(FileUtil.resolve(pngRel)));

        FileUtil.delete(jpgRel);
        FileUtil.delete(pngRel);
        assertFalse(Files.exists(jpgPath));
    }

    @Test
    void saveImage_rejectsEmptyOversizedFakeContentAndInvalidSubdir() {
        assertThrows(BusinessException.class, () ->
                FileUtil.saveImage(new ByteArrayInputStream(new byte[0]), "avatars", 2 * 1024 * 1024));
        assertThrows(BusinessException.class, () ->
                FileUtil.saveImage(new ByteArrayInputStream(new byte[2 * 1024 * 1024 + 1]), "avatars", 2 * 1024 * 1024));
        assertThrows(BusinessException.class, () ->
                FileUtil.saveImage(new ByteArrayInputStream("plain text renamed to jpg".getBytes(StandardCharsets.UTF_8)),
                        "avatars", 2 * 1024 * 1024));
        assertThrows(BusinessException.class, () ->
                FileUtil.saveImage(new ByteArrayInputStream("<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)),
                        "avatars", 2 * 1024 * 1024));
        assertThrows(IllegalArgumentException.class, () ->
                FileUtil.saveImage(new ByteArrayInputStream(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}),
                        "../etc", 2 * 1024 * 1024));
    }

    @Test
    void resolve_blocksPathTraversalAndPrivateDirectories() {
        assertNull(FileUtil.resolve(null));
        assertNull(FileUtil.resolve("../../volunteerhub.properties"));
        assertNull(FileUtil.resolve("avatars/../../volunteerhub.properties"));
        assertNull(FileUtil.resolve("avatars/not-a-uuid.jpg"));
        assertNull(FileUtil.resolve("finance-proofs/12345678-1234-1234-1234-1234567890ab.jpg"));
    }

    @Test
    void validationUtil_boundariesAndSqlInjectionPayloads() {
        assertFalse(ValidationUtil.isEmail("' OR '1'='1"));
        assertFalse(ValidationUtil.isEmail("a".repeat(145) + "@vh.com"));
        assertEquals("", ValidationUtil.normalizeEmail(null));

        assertFalse(ValidationUtil.isStrongPassword(null));
        assertFalse(ValidationUtil.isStrongPassword("Abcdef1"));
        assertTrue(ValidationUtil.isStrongPassword("Abcdef12"));
        assertTrue(ValidationUtil.isStrongPassword("a".repeat(71) + "1"));
        assertFalse(ValidationUtil.isStrongPassword("a".repeat(72) + "1"));

        assertTrue(ValidationUtil.isValidPhone(null));
        assertTrue(ValidationUtil.isValidPhone("091 234 5678"));
        assertFalse(ValidationUtil.isValidPhone("09123456789"));
        assertTrue(ValidationUtil.isBlank(" \t\r\n "));
        assertFalse(ValidationUtil.isBlank("x"));
    }
}
