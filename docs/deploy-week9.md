# Hướng dẫn Triển khai Tuần 9 – Docker, Cloud, CI/CD & Vận hành (Mô hình 3)

Tài liệu này hướng dẫn chi tiết cách chạy Docker cục bộ (dự phòng khi demo), deploy **Tomcat Docker** lên nền tảng cloud nối tới **MySQL/TiDB Cloud** (hai máy khác nhau theo đúng Mô hình 3: *Remote Data Management*), thiết lập CI/CD trên GitHub Actions, kiểm thử trên môi trường thật và xử lý sự cố.

---

## 1. Kiến trúc triển khai Mô hình 3 trên môi trường thật

```text
[Trình duyệt người dùng]
        |  HTTPS
        v
[Workstation / Application Server: Docker Tomcat 9 + JDK 21]  (Render / Railway / VPS)
        |  JDBC + TLS/SSL (Internet)
        v
[Data Server: MySQL 8 / TiDB Cloud]                           (Nhà cung cấp DB riêng)
```

- **Máy chủ dữ liệu (Data Server):** Chỉ lưu trữ dữ liệu & ràng buộc toàn vẹn (`PK`, `FK`, `UNIQUE`, `CHECK`, `INDEX`), **không** đặt stored procedure/trigger nghiệp vụ.
- **Máy trạm ứng dụng (Workstation):** Container Docker `tomcat:9.0-jdk21-temurin` chạy `ROOT.war`, toàn bộ nghiệp vụ + giao diện JSP nằm tại đây.
- **Biến môi trường:** Không hardcode mật khẩu trong code hay Docker image; toàn bộ cấu hình truyền qua biến môi trường (`AppConfig` đọc `System.getenv(...)` trước tiên).

---

## 2. Chạy thử Docker cục bộ (Kèm MySQL 8 dự phòng cho buổi demo)

Yêu cầu: Máy cài **Docker Desktop** (đang bật).

1. Mở **Open in Terminal** tại thư mục `volunteerhub`:
   ```powershell
   # (Tùy chọn) copy mẫu biến môi trường nếu muốn tùy biến mật khẩu local
   Copy-Item .env.example .env

   # Build image (tự chạy mvn test + mvn package) và khởi động 2 container: app + db
   docker compose up --build -d
   ```
2. Theo dõi log khởi động:
   ```powershell
   docker compose logs -f app
   ```
3. Kiểm tra hoạt động:
   - Mở `http://localhost:8080/health` → phải trả `VolunteerHub OK`
   - Mở `http://localhost:8080/health?db=1` → phải trả `VolunteerHub OK` và `DB OK (... ms)`
   - Mở `http://localhost:8080/` → trang chủ hiển thị dữ liệu mẫu từ `database/schema.sql` & `database/seed.sql` (mật khẩu chung `Vh@12345`).
4. Dừng container sau khi test:
   ```powershell
   docker compose down
   # Nếu muốn xóa luôn volume DB local để nạp lại seed từ đầu:
   # docker compose down -v
   ```

> **Lưu ý khi demo bảo vệ đồ án:** Nếu mạng phòng thi mất hoặc DB Cloud quá chậm, có thể chạy ngay `docker compose up -d` để có bản Tomcat + MySQL 8 local dự phòng.

---

## 3. Chuẩn bị Data Server trên Cloud (TiDB Cloud / Aiven / Railway MySQL)

1. Đảm bảo DB Cloud đã chạy `database/schema.sql` và `database/seed.sql`.
2. Tạo tài khoản ứng dụng quyền tối thiểu (không có `DROP`/`ALTER`) theo `database/optional_app_user.sql`:
   ```sql
   CREATE USER 'PREFIX.app'@'%' IDENTIFIED BY 'MatKhauManh!';
   GRANT SELECT, INSERT, UPDATE, DELETE ON volunteerhub.* TO 'PREFIX.app'@'%';
   ```
3. Ghi lại các thông số kết nối: `DB_HOST`, `DB_PORT` (VD `4000` với TiDB Cloud, `3306` với MySQL), `DB_NAME=volunteerhub`, `DB_USER`, `DB_PASSWORD`, và bật `DB_USE_SSL=true`.

---

## 4. Deploy Container Tomcat lên Cloud (Render hoặc Railway)

### Cách A: Deploy bằng Render (Khuyến nghị — Hỗ trợ Docker & Free Tier)
1. Đưa code Tuần 9 đã gộp lên nhánh `main` (hoặc `develop`) trên GitHub.
2. Đăng nhập [Render](https://render.com) → **New +** → **Web Service** → chọn repo `strbw/volunteerhub`.
3. Cấu hình dịch vụ:
   - **Branch:** `main`
   - **Language / Runtime:** **Docker** (tự động đọc `Dockerfile` ở gốc repo)
   - **Health Check Path:** `/health` (nên dùng `/health` để tránh sleep/restart oan khi DB cloud cold-start; kiểm tra DB thủ công bằng `/health?db=1`).
4. Vào mục **Environment** → thêm đầy đủ biến môi trường (Environment Variables):
   - `DB_HOST` = `<host DB cloud>`
   - `DB_PORT` = `<port DB cloud, vd 4000 hoặc 3306>`
   - `DB_NAME` = `volunteerhub`
   - `DB_USER` = `<user quyền tối thiểu>`
   - `DB_PASSWORD` = `<mật khẩu DB>`
   - `DB_USE_SSL` = `true`
   - `DB_SSL_MODE` = `REQUIRED`
   - `DB_POOL_SIZE` = `5`
   - `UPLOAD_DIR` = `/var/lib/volunteerhub/uploads`
   - `APP_BASE_URL` = `https://<ten-service>.onrender.com` *(không có dấu `/` ở cuối)*
   - `SESSION_TIMEOUT_MIN` = `30`
   - `COOKIE_SECURE` = `true`
   - *(Tùy chọn)* `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, `SMTP_FROM`
5. *(Tùy chọn nếu có gói Disk trả phí trên Render / Railway Volume)* Mount persistent disk vào `/var/lib/volunteerhub/uploads` để giữ ảnh avatar/chứng từ sau mỗi lần redeploy.
6. Bấm **Create Web Service** → chờ build Docker xong (~3–5 phút) → mở `https://<ten-service>.onrender.com/health?db=1`.

### Cách B: Deploy bằng Railway
1. Vào [Railway](https://railway.app) → **New Project** → **Deploy from GitHub repo** → chọn `volunteerhub`.
2. Railway tự nhận `Dockerfile`. Thêm cùng bộ **Variables** như trên (`APP_BASE_URL=https://<domain>.up.railway.app`, `COOKIE_SECURE=true`, `PORT=8080`).
3. Trong **Settings → Networking**, bấm **Generate Domain** (port `8080`).

---

## 5. Thiết lập CI/CD với GitHub Actions

File `.github/workflows/ci.yml` đã cấu hình sẵn 2 job:
1. **`test-and-package`:** Chạy khi push/PR vào `develop` hoặc `main` → cài JDK 21, chạy toàn bộ Unit Test (`mvn -B test`), đóng gói `target/volunteerhub.war` và lưu artifact 7 ngày.
2. **`docker-build-and-deploy`:** Chạy sau khi test xanh → kiểm tra build thành công `Dockerfile` bằng Docker Buildx. Nếu là push/merge vào nhánh `main` và đã khai báo secret `RENDER_DEPLOY_HOOK_URL`, workflow tự động gọi webhook kích hoạt deploy lên cloud.

**Cách bật tự động Deploy khi merge vào `main`:**
1. Trên Render → **Settings → Deploy Hook** → copy URL Deploy Hook.
2. Trên GitHub repo → **Settings → Secrets and variables → Actions → New repository secret**:
   - Name: `RENDER_DEPLOY_HOOK_URL`
   - Value: dán URL Deploy Hook từ Render.
3. *(Khuyến nghị)* Vào **Settings → Branches → Add branch protection rule** cho `develop` và `main`: bật *Require a pull request before merging* và *Require status checks to pass before merging* (`Build & Unit Tests`, `Docker Build & Deploy`).

---

## 6. Kiểm thử trên môi trường thật & Tối ưu đã áp dụng

### Các tối ưu kỹ thuật đã tích hợp vào code Tuần 9
- **Multi-stage Docker build + JVM container memory:** `Dockerfile` tách riêng stage build Maven và runtime Tomcat 9 (`CATALINA_OPTS` dùng `-XX:MaxRAMPercentage=70.0` tránh tràn RAM 512MB trên cloud miễn phí); xóa webapps mẫu mặc định; bật nén **GZIP** (`compression="on"`) trên Tomcat HTTP Connector và tự nhận biến `PORT` động của Render/Railway.
- **Tối ưu kết nối DB từ xa (`DBConnectionPool`):** Kẹp `DB_POOL_SIZE` trong `[1..20]`, đặt `validationTimeout=5s`, `connectionTimeout=10s`, `keepaliveTime=120s`, `maxLifetime=25m`, bật `cachePrepStmts=true` (`prepStmtCacheSize=100`, `prepStmtCacheSqlLimit=2048`).
- **Cấu hình động phiên & cookie (`AppContextListener`):** Hỗ trợ biến `SESSION_TIMEOUT_MIN` và cờ `COOKIE_SECURE=true` cho HTTPS trên cloud; tự tạo sẵn thư mục `UPLOAD_DIR` lúc khởi động.

### Checklist kiểm thử môi trường thật (Sau khi deploy xong URL cloud)
1. `GET <CLOUD_URL>/health` → `200 VolunteerHub OK`.
2. `GET <CLOUD_URL>/health?db=1` → `200 DB OK (... ms)` (kiểm tra độ trễ DB cloud, thường 50–300 ms).
3. Chạy Postman Collection (`docs/VolunteerHub.postman_collection.json`) với biến `baseUrl = <CLOUD_URL>` (chú ý test lại luồng: đăng nhập 3 vai trò, tìm kiếm `/campaigns`, **quyên góp bằng khách** ở `/donate`, ORG xác nhận/chi tiền, công khai tài chính `/campaigns/finance`, thông báo, thống kê Chart.js, xuất CSV, kiểm tra 403/404).
4. Kiểm tra trong DevTools trình duyệt (tab Network/Application): cookie `JSESSIONID` phải có cả **`HttpOnly`** và **`Secure`** (khi đặt `COOKIE_SECURE=true` trên HTTPS).

---

## 7. Sao lưu CSDL & Hướng dẫn xử lý sự cố (Vận hành)

### Sao lưu & Phục hồi DB
- **Linux / macOS / Git Bash:**
  ```bash
  DB_HOST=<host> DB_PORT=4000 DB_NAME=volunteerhub DB_USER=<user> DB_PASSWORD=<pass> DB_USE_SSL=true ./database/backup.sh
  # Phục hồi:
  DB_HOST=<host> DB_PORT=4000 DB_NAME=volunteerhub DB_USER=<user> DB_PASSWORD=<pass> DB_USE_SSL=true ./database/restore.sh database/backups/volunteerhub-YYYYMMDD-HHMMSS.sql.gz
  ```
- **Windows PowerShell:**
  ```powershell
  $env:DB_HOST="<host>"; $env:DB_PORT="4000"; $env:DB_NAME="volunteerhub"; $env:DB_USER="<user>"; $env:DB_PASSWORD="<pass>"; $env:DB_USE_SSL="true"
  .\database\backup.ps1
  ```

### Xử lý sự cố thường gặp
| Sự cố | Dấu hiệu | Cách xử lý |
| :--- | :--- | :--- |
| **Mất kết nối DB Cloud** | `/health?db=1` trả `503 DB LOI`, log báo timeout hoặc SSL error | Kiểm tra `DB_HOST`, `DB_PORT`, whitelist IP (`0.0.0.0/0` trên DB cloud nếu cloud Tomcat dùng IP động), kiểm tra `DB_USE_SSL=true`. |
| **Cạn connection pool** | Request treo ~10s rồi báo `HikariPool - Connection is not available` | Kiểm tra xem có DAO mới nào không đóng `Connection` bằng `try-with-resources`; bật `DB_LEAK_DETECTION_MS=5000` để tìm chỗ rò rỉ; điều chỉnh `DB_POOL_SIZE` phù hợp giới hạn DB cloud. |
| **Hết dung lượng / Mất ảnh upload** | Lỗi lưu ảnh chứng từ hoặc ảnh mất sau redeploy | Kiểm tra dung lượng ổ đĩa/volume tại `UPLOAD_DIR`; gắn Persistent Disk/Volume trên Render/Railway vào đúng đường dẫn `UPLOAD_DIR`. |
| **Cold start trên Cloud miễn phí** | Lần truy cập đầu tiên sau 15 phút chờ 20–40 giây | Do gói Free của Render đưa container vào chế độ ngủ khi rỗi; mở sẵn `/health?db=1` trước buổi demo 2–3 phút hoặc dùng bản `docker compose` dự phòng. |
