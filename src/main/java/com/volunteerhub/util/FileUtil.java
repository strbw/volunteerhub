package com.volunteerhub.util;

import com.volunteerhub.config.AppConfig;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Lưu/đọc ảnh upload NGOÀI webapp (thư mục UPLOAD_DIR). Chỉ nhận JPG/PNG (kiểm tra byte đầu file,
 * không tin đuôi file), tên file đổi thành UUID. Dùng chung cho avatar (avatars) và chứng từ (proofs).
 */
public final class FileUtil {
    private static final Set<String> ALLOWED_DIRS = Set.of("avatars", "proofs");
    private static final Pattern REL = Pattern.compile("^(avatars|proofs)/[a-f0-9\\-]{36}\\.(jpg|png)$");

    private FileUtil() { }

    public static Path baseDir() {
        return Paths.get(AppConfig.get("UPLOAD_DIR", System.getProperty("user.home") + "/volunteerhub-uploads"));
    }

    /** @return đường dẫn tương đối để lưu vào DB, ví dụ "avatars/xxxxxxxx-....jpg" */
    public static String saveImage(InputStream in, String subdir, int maxBytes) throws IOException {
        if (!ALLOWED_DIRS.contains(subdir)) throw new IllegalArgumentException("Thư mục không hợp lệ");
        byte[] data = in.readNBytes(maxBytes + 1);
        if (data.length == 0) throw new BusinessException("Bạn chưa chọn ảnh.");
        if (data.length > maxBytes) throw new BusinessException("Ảnh quá lớn (tối đa " + (maxBytes / 1024 / 1024) + "MB).");
        String ext = detectExt(data);
        if (ext == null) throw new BusinessException("Chỉ chấp nhận ảnh JPG hoặc PNG.");
        String name = UUID.randomUUID() + "." + ext;
        Path dir = baseDir().resolve(subdir);
        Files.createDirectories(dir);
        Files.write(dir.resolve(name), data);
        return subdir + "/" + name;
    }

    /** Trả về null nếu đường dẫn không hợp lệ (chặn ../ và tên lạ). */
    public static Path resolve(String rel) {
        return (rel != null && REL.matcher(rel).matches()) ? baseDir().resolve(rel) : null;
    }

    public static void delete(String rel) {
        Path p = resolve(rel);
        if (p == null) return;
        try {
            Files.deleteIfExists(p);
        } catch (IOException ignored) {
            // xóa file cũ thất bại không ảnh hưởng nghiệp vụ
        }
    }

    private static String detectExt(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "jpg";
        if (b.length >= 4 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "png";
        return null;
    }
}
