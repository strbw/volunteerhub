package com.volunteerhub.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Đọc cấu hình theo thứ tự ưu tiên:
 *   1. Biến môi trường (Docker / cloud dùng cách này)
 *   2. System property (-DDB_HOST=...)
 *   3. File volunteerhub.properties ở thư mục home của người dùng
 *      (dev trên Eclipse dùng cách này) hoặc đường dẫn trong biến VH_CONFIG
 *   4. Giá trị mặc định
 * File cấu hình KHÔNG được commit lên Git (chứa mật khẩu).
 */
public final class AppConfig {

    private static final Properties FILE_PROPS = new Properties();
    private static String loadedFrom = "(không có file cấu hình)";

    static {
        String custom = System.getenv("VH_CONFIG");
        Path path = (custom != null && !custom.isBlank())
                ? Paths.get(custom)
                : Paths.get(System.getProperty("user.home"), "volunteerhub.properties");
        if (Files.isReadable(path)) {
            try (InputStream in = Files.newInputStream(path);
                 Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                FILE_PROPS.load(reader);
                loadedFrom = path.toAbsolutePath().toString();
            } catch (IOException e) {
                throw new IllegalStateException("Không đọc được file cấu hình: " + path, e);
            }
        } else {
            loadedFrom = "(không tìm thấy " + path.toAbsolutePath() + ")";
        }
    }

    private AppConfig() { }

    public static String get(String key, String defaultValue) {
        String v = System.getenv(key);
        if (v == null || v.isBlank()) v = System.getProperty(key);
        if (v == null || v.isBlank()) v = FILE_PROPS.getProperty(key);
        return (v == null || v.isBlank()) ? defaultValue : v.trim();
    }

    public static int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static boolean getBool(String key, boolean defaultValue) {
        return Boolean.parseBoolean(get(key, String.valueOf(defaultValue)));
    }

    /** In ra log cho dễ debug: file cấu hình nào đang được dùng. */
    public static String loadedFrom() {
        return loadedFrom;
    }
}
