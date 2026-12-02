-- TÙY CHỌN: tạo tài khoản riêng cho ứng dụng với quyền tối thiểu (không DROP/ALTER).
-- Chỉ chạy nếu nhà cung cấp cho phép CREATE USER. Với TiDB Cloud, tên user có tiền tố,
-- ví dụ 'abc123.app' (thay abc123 bằng prefix trong tên user root của bạn).
-- Sau đó đổi DB_USER / DB_PASSWORD trong volunteerhub.properties.
CREATE USER 'PREFIX.app'@'%' IDENTIFIED BY 'DoiMatKhauManhOday!';
GRANT SELECT, INSERT, UPDATE, DELETE ON volunteerhub.* TO 'PREFIX.app'@'%';
