package com.volunteerhub.util;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;
class ProofStorageTest {
    @TempDir Path temp;
    @Test void storesRealImageWithGeneratedPrivateNameAndDeletesIt() throws Exception {
        ProofStorage storage = new ProofStorage(temp);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3,3,BufferedImage.TYPE_INT_RGB),"png",bytes);
        String name = storage.save(new ByteArrayInputStream(bytes.toByteArray()));
        assertTrue(name.startsWith("finance-proofs/"));
        assertNotNull(ImageIO.read(storage.resolve(name).toFile()));
        storage.delete(name); assertFalse(Files.exists(storage.resolve(name)));
    }
    @Test void rejectsFakeImageAndOversizedFileWithoutLeavingFiles() throws Exception {
        ProofStorage storage = new ProofStorage(temp);
        assertThrows(BusinessException.class,()->storage.save(new ByteArrayInputStream(new byte[]{(byte)137,80,78,71,0,0})));
        assertThrows(BusinessException.class,()->storage.save(new ByteArrayInputStream("<script>alert(1)</script>".getBytes())));
        assertThrows(BusinessException.class,()->storage.save(new ByteArrayInputStream(new byte[ProofStorage.MAX_BYTES+1])));
        try (var files=Files.list(temp)) { assertEquals(0,files.count()); }
    }
    @Test void rejectsPathTraversalAndPublicFilePaths() {
        ProofStorage storage = new ProofStorage(temp);
        assertNull(storage.resolve("../../volunteerhub.properties"));
        assertNull(storage.resolve("avatars/123.jpg"));
        assertNull(storage.resolve("finance-proofs/../../file.png"));
    }
}
