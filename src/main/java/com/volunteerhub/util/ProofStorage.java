package com.volunteerhub.util;

import com.volunteerhub.config.AppConfig;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.Iterator;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** Chứng từ riêng tư, không phục vụ trực tiếp bằng /files/*. */
public class ProofStorage {
    public static final int MAX_BYTES = 5 * 1024 * 1024;
    public static final int DONATION_MAX_BYTES = 2 * 1024 * 1024;
    private final Path base;
    public ProofStorage() {
        this(Paths.get(AppConfig.get("UPLOAD_DIR", System.getProperty("user.home") + "/volunteerhub-uploads")));
    }
    public ProofStorage(Path base) { this.base = base.toAbsolutePath().normalize(); }
    public String save(InputStream input) {
        return save(input, "finance-proofs", MAX_BYTES);
    }
    public String save(InputStream input, String subdir, int maxBytes) {
        if (input == null) return null;
        if (!"finance-proofs".equals(subdir) && !"proofs".equals(subdir))
            throw new IllegalArgumentException("Thư mục lưu chứng từ không hợp lệ.");
        int maxMb = Math.max(1, maxBytes / (1024 * 1024));
        try {
            byte[] data = input.readNBytes(maxBytes + 1);
            if (data.length == 0 || data.length > maxBytes)
                throw new BusinessException("Chứng từ phải là ảnh JPG/PNG, dung lượng tối đa " + maxMb + " MB.");
            try (ImageInputStream stream = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
                if (!readers.hasNext()) throw new BusinessException("Chứng từ phải là ảnh JPG hoặc PNG hợp lệ.");
                ImageReader reader = readers.next();
                BufferedImage image;
                String format;
                try {
                    reader.setInput(stream);
                    format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                    if (!format.equals("jpeg") && !format.equals("png"))
                        throw new BusinessException("Chỉ nhận chứng từ JPG hoặc PNG.");
                    int width = reader.getWidth(0), height = reader.getHeight(0);
                    if (width <= 0 || height <= 0 || (long) width * height > 16_000_000)
                        throw new BusinessException("Ảnh chứng từ quá lớn, vui lòng dùng ảnh tối đa 16 triệu điểm ảnh.");
                    image = reader.read(0);
                } finally { reader.dispose(); }
                String relative = subdir + "/" + UUID.randomUUID() + (format.equals("png") ? ".png" : ".jpg");
                Path file = resolve(relative);
                Files.createDirectories(file.getParent());
                // Ghi lại ảnh đã giải mã: loại bỏ nội dung lạ và metadata của file gốc.
                try (OutputStream out = Files.newOutputStream(file, StandardOpenOption.CREATE_NEW)) {
                    if (!ImageIO.write(image, format, out)) throw new IOException("Không mã hóa được ảnh");
                } catch (IOException e) { Files.deleteIfExists(file); throw e; }
                return relative;
            }
        } catch (IOException e) {
            throw new BusinessException("Không đọc/lưu được chứng từ. Hãy kiểm tra ảnh và thử lại.");
        }
    }
    public Path resolve(String relative) {
        if (relative == null || !relative.matches("(finance-proofs|proofs)/[a-f0-9-]{36}\\.(png|jpg)")) return null;
        return base.resolve(relative);
    }
    public void delete(String relative) {
        Path file = resolve(relative);
        if (file != null) try { Files.deleteIfExists(file); }
        catch (IOException e) { java.util.logging.Logger.getLogger(getClass().getName()).warning("Chưa dọn được chứng từ cũ."); }
    }
}
