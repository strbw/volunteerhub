# VolunteerHub — Hệ thống Quản lý Hoạt động Thiện nguyện & Quyên góp Minh bạch

Website quản lý chiến dịch thiện nguyện, tuyển tình nguyện viên, tiếp nhận quyên góp công khai và minh bạch thu – chi, xây dựng bằng **Java 21 · JSP / JSTL · Servlet 4.0 (`javax.*`)** trên **Apache Tomcat 9** theo kiến trúc **Client/Server – Mô hình 3 (Remote Data Management)**.

---

## 0. Kiến trúc “Mô hình 3: Remote Data Management”

Ở mô hình này, **Data Server** chỉ quản lý và lưu trữ dữ liệu; toàn bộ logic nghiệp vụ và giao diện người dùng chạy trên tầng ứng dụng **Tomcat (Workstation)**.

| Thành phần trong mô hình | Áp dụng vào VolunteerHub |
| :--- | :--- |
| **Data Management (Host / Server)** | Database Server đặt từ xa (**MySQL 8 / TiDB Cloud**). Chỉ lưu trữ, truy vấn và ràng buộc toàn vẹn (`PK`, `FK`, `UNIQUE`, `CHECK`, `INDEX`). **Không** đặt logic nghiệp vụ trong DB (không stored procedure nghiệp vụ, không trigger tính toán). |
| **Application Logic (Workstation)** | Tầng **Servlet (Controller) + Service + DAO** chạy trên Apache Tomcat 9. Toàn bộ kiểm tra quyền, khóa dòng (`FOR UPDATE`), tính toán số dư, quản lý transaction (`Tx.run`) nằm tại đây. |
| **Presentation (Workstation)** | **JSP 2.3 + JSTL 1.2 + Bootstrap 5 + Chart.js** hiển thị giao diện. Toàn bộ file JSP đặt trong `WEB-INF/views/` để không truy cập trực tiếp qua URL. |
| **NETWORK** | Kết nối **JDBC qua mạng (TCP + TLS/SSL)** thông qua `DBConnectionPool` (HikariCP) từ Tomcat tới Data Server. |

```text
┌─────────────────── WORKSTATION (Client - Tomcat App) ───────────────────┐      ┌──── HOST (Data Server) ────┐
│  Presentation : JSP / JSTL / Bootstrap 5 / Chart.js                     │      │                            │
│  Application  : Filter -> Servlet -> Service -> DAO (JDBC)              │<────>│  MySQL 8 / TiDB Cloud      │
│  Business Rule: Phân quyền, quota, thu-chi, audit, thông báo            │ JDBC │  Chỉ lưu trữ + ràng buộc   │
└─────────────────────────────────────────────────────────────────────────┘ +SSL └────────────────────────────┘
        ^
        |  HTTP(S)
  Trình duyệt người dùng
```

> **Lưu ý khi bảo vệ đồ án:** Với ứng dụng web, trình duyệt là thiết bị hiển thị cho người dùng, còn tầng ứng dụng **Tomcat** chính là **Workstation (client của Data Server)**.

---

## 1. Nghiệp vụ và phạm vi

- **Mục tiêu:** Tổ chức tạo và quản lý chiến dịch thiện nguyện; tình nguyện viên đăng ký tham gia và theo dõi lịch sử; khách hoặc người dùng có tài khoản gửi quyên góp; toàn bộ khoản thu – chi được đối soát và công khai minh bạch.
- **4 Tác nhân (Actor):**
  - **Admin:** Quản trị hệ thống, duyệt tổ chức, khóa/mở khóa tài khoản, duyệt/từ chối chiến dịch, quản lý thu – chi và xem thống kê toàn hệ thống.
  - **Tổ chức (`ORG`):** Tạo/sửa/gửi duyệt/hủy chiến dịch, duyệt tình nguyện viên, điểm danh, vận hành vòng đời chiến dịch, xác nhận/từ chối quyên góp, ghi khoản chi, xem thống kê & xuất báo cáo.
  - **Tình nguyện viên (`VOLUNTEER`):** Đăng ký tham gia chiến dịch, hủy đăng ký, theo dõi trạng thái & lịch sử tham gia, quyên góp và nhận thông báo.
  - **Khách (`Guest`):** Xem danh sách & chi tiết chiến dịch công khai, xem sao kê công khai tài chính, gửi quyên góp không cần đăng nhập.
- **4 Module chính:**
  - **M1 — Tài khoản & Phân quyền:** Đăng ký, đăng nhập, quên/đổi mật khẩu, hồ sơ cá nhân, ảnh đại diện, quản trị user, phân quyền URL & Service.
  - **M2 — Chiến dịch & Tình nguyện viên:** CRUD chiến dịch, duyệt chiến dịch, tìm kiếm/lọc/phân trang, đăng ký TNV, duyệt/từ chối, điểm danh, vòng đời chiến dịch.
  - **M3 — Quyên góp & Tài chính công khai:** Quyên góp (khách & thành viên), đính kèm ảnh biên lai, xác nhận/từ chối, ghi khoản chi + chứng từ riêng tư, trang công khai tài chính.
  - **M4 — Thống kê, Báo cáo & Thông báo:** Dashboard Admin & Tổ chức kèm biểu đồ Chart.js, thông báo trong hệ thống, xuất báo cáo CSV (hỗ trợ in/lưu PDF qua trình duyệt).
- **Ngoài phạm vi:** Cổng thanh toán trực tuyến thật (hệ thống ghi nhận chuyển khoản kèm biên lai và xác nhận thủ công), ứng dụng mobile, chat realtime, đa ngôn ngữ.

### Quy tắc nghiệp vụ cốt lõi
- Tổ chức đăng ký xong ở trạng thái `PENDING`, phải được Admin duyệt (`ACTIVE` / `verified = 1`) mới tạo được chiến dịch.
- Vòng đời chiến dịch: `DRAFT` → `PENDING` → `APPROVED` → `ONGOING` → `COMPLETED` (hoặc `REJECTED` / `CANCELLED`).
- Chiến dịch đủ `quota` tình nguyện viên `APPROVED` thì chặn đăng ký/duyệt thêm (khóa dòng `SELECT ... FOR UPDATE`). Mỗi người không đăng ký trùng cùng một chiến dịch (`UNIQUE(campaign_id, user_id)`).
- Quyên góp: `PENDING` → `CONFIRMED` / `REJECTED`. Chỉ khoản `CONFIRMED` được tính vào tổng thu công khai và số dư chi tiêu.
- Khoản chi bắt buộc có mô tả và ảnh chứng từ; tổng chi không được vượt tổng thu `CONFIRMED` (khóa dòng chiến dịch `FOR UPDATE`).
- Chiến dịch đã `COMPLETED` thì khóa mọi thao tác xác nhận/từ chối quyên góp và thêm/sửa/xóa khoản chi.

---

## 2. Tính năng chính đã triển khai

### M1. Tài khoản & Phân quyền
- Đăng ký (`VOLUNTEER` hoặc `ORG`), đăng nhập (tự khóa tạm 15 phút nếu sai mật khẩu 5 lần liên tiếp, đổi session ID chống session fixation), đăng xuất (`POST` kèm CSRF).
- Quên mật khẩu (token băm SHA-256 hiệu lực 30 phút, gửi qua SMTP hoặc in console ở chế độ dev), đổi mật khẩu, cập nhật hồ sơ, upload avatar (JPG/PNG tối đa 2MB).
- Admin xem danh sách user, duyệt tài khoản tổ chức `PENDING`, khóa/mở khóa tài khoản (chặn tự khóa mình và chặn thao tác lên tài khoản `ADMIN`).
- Phân quyền ở cả `AuthFilter` (`/admin/*`, `/org/*`, `/volunteer/*`, `/account/*`, `/report/*`) và từng Service.

### M2. Chiến dịch & Tình nguyện viên
- Tổ chức tạo/sửa/gửi duyệt/hủy chiến dịch; Admin duyệt hoặc từ chối kèm lý do bắt buộc.
- Trang công khai `/campaigns` hỗ trợ tìm kiếm theo từ khóa, lọc theo danh mục / địa điểm / trạng thái công khai (`APPROVED`, `ONGOING`, `COMPLETED`), phân trang an toàn; trang chi tiết `/campaigns/detail?id=...`.
- Tình nguyện viên đăng ký, hủy (khi chưa điểm danh và chiến dịch chưa kết thúc), xem `/volunteer/registrations`.
- Tổ chức duyệt/từ chối đăng ký, điểm danh khi chiến dịch `ONGOING`, chuyển trạng thái `APPROVED` → `ONGOING` → `COMPLETED`.

### M3. Quyên góp & Tài chính công khai
- Quyên góp công khai `/donate` (hỗ trợ cả khách chưa đăng nhập và user đã đăng nhập) hoặc `/account/donations`: nhập số tiền nguyên dương VNĐ, lời nhắn, tùy chọn ẩn danh, ảnh biên lai JPG/PNG tối đa 2MB.
- Tổ chức/Admin đối soát xác nhận hoặc từ chối quyên góp; quản lý khoản chi (`/org/expenses`, `/admin/expenses`) kèm chứng từ JPG/PNG tối đa 5MB.
- Chứng từ được lưu ngoài webapp và phục vụ qua `/account/finance/proof` (chỉ chủ quyên góp, tổ chức chủ chiến dịch hoặc Admin được xem).
- Trang công khai tài chính `/campaigns/finance?id=...`: tổng thu xác nhận, tổng chi, số dư, thanh tiến độ mục tiêu, biểu đồ thu-chi, sao kê khoản chi và danh sách nhà hảo tâm (ẩn tên nếu chọn ẩn danh).

### M4. Thống kê, Báo cáo & Thông báo
- Dashboard Admin (`/admin/stats`) và Dashboard Tổ chức (`/org/stats`) hiển thị KPI tổng hợp, tỷ lệ điểm danh, bảng chi tiết từng chiến dịch và biểu đồ **Chart.js** (thu – chi 6 tháng gần nhất, phân bố trạng thái chiến dịch).
- Xuất báo cáo **CSV** UTF-8 BOM (mở đúng tiếng Việt trên Excel, chống CSV formula injection) tại `/org/reports/export`, `/admin/reports/export`, `/report/export` với các loại `registrations`, `campaigns`, `finance`; hỗ trợ nút **In / Lưu PDF**.
- Hệ thống thông báo `/account/notifications` kèm badge số chưa đọc trên thanh điều hướng, tự động phát sinh thông báo khi duyệt/từ chối chiến dịch, đăng ký/duyệt/điểm danh TNV, có quyên góp mới hoặc xác nhận/từ chối quyên góp.

---

## 3. Kiến trúc kỹ thuật & Thiết kế CSDL

### Luồng xử lý 4 lớp
```text
Browser --HTTP(S)--> Filter (Encoding -> CSRF -> Auth -> Notification)
                        |
                        v
                     Servlet (Controller)  <- đọc tham số, validate cơ bản, gọi Service, forward/redirect JSP
                        |
                        v
                     Service (Business)    <- kiểm tra quyền, luật nghiệp vụ, điều khiển transaction (Tx.run)
                        |
                        v
                     DAO (JDBC)            <- 100% PreparedStatement thuần, nhận Connection từ Service khi cần Tx
                        | HikariCP (DBConnectionPool)
                        v
====== NETWORK (JDBC + SSL) ======> Data Server (MySQL 8 / TiDB Cloud)
```

### Quy ước giữ đúng Mô hình 3
- Servlet không chứa SQL; DAO không chứa nghiệp vụ.
- Database không có stored procedure/trigger nghiệp vụ, chỉ có ràng buộc dữ liệu.
- Mọi giao dịch đa bảng (tạo chiến dịch + audit + thông báo, duyệt TNV + kiểm quota, xác nhận thu/chi + kiểm số dư) do Service điều khiển qua `Tx.run(conn -> ...)`.

### Thiết kế CSDL (9 bảng trong `database/schema.sql`)

| Bảng | Vai trò & cột chính |
| :--- | :--- |
| `users` | `id`, `email` (`UNIQUE`), `password_hash`, `full_name`, `phone`, `role` (`ADMIN`/`ORG`/`VOLUNTEER`), `status` (`ACTIVE`/`LOCKED`/`PENDING`), `avatar`, `failed_login`, `locked_until`, `reset_token`, `reset_expires`, `created_at` |
| `organizations` | `id`, `user_id` (`FK` → `users.id`), `org_name`, `description`, `address`, `license_file`, `verified` |
| `categories` | `id`, `name` (`UNIQUE`: Giáo dục, Môi trường, Y tế, Cứu trợ thiên tai, Trẻ em, Người cao tuổi) |
| `campaigns` | `id`, `org_id` (`FK`), `category_id` (`FK`), `title`, `description`, `banner`, `location`, `start_date`, `end_date`, `quota`, `goal_amount` (`DECIMAL(15,0)`), `status`, `reject_reason`, `created_at` |
| `registrations` | `id`, `campaign_id` (`FK`), `user_id` (`FK`), `status`, `attended`, `note`, `created_at`, `UNIQUE(campaign_id, user_id)` |
| `donations` | `id`, `campaign_id` (`FK`), `user_id` (`FK`, nullable cho khách), `donor_name`, `amount` (`DECIMAL(15,0)`), `message`, `is_anonymous`, `proof_image`, `status`, `created_at`, `confirmed_at` |
| `expenses` | `id`, `campaign_id` (`FK`), `title`, `amount` (`DECIMAL(15,0)`), `spent_date`, `proof_image`, `created_by` (`FK`), `created_at` |
| `notifications` | `id`, `user_id` (`FK`), `content`, `link`, `is_read`, `created_at` |
| `audit_logs` | `id`, `user_id` (nullable), `action`, `target_type`, `target_id`, `detail`, `created_at` |

---

## 4. Công nghệ sử dụng

| Hạng mục | Công nghệ / Phiên bản |
| :--- | :--- |
| Ngôn ngữ | Java 21 (JDK 21) |
| Web | Java Servlet 4.0, JSP 2.3, JSTL 1.2 (namespace `javax.*`) |
| Application Server | Apache Tomcat 9.0.x |
| Build & Package | Maven (`volunteerhub.war`) |
| Cơ sở dữ liệu | MySQL 8 / TiDB Cloud (`utf8mb4_unicode_ci`, lưu giờ UTC, hiển thị `Asia/Ho_Chi_Minh`) |
| Kết nối JDBC | `mysql-connector-j` 8.4.0 + `HikariCP` 5.1.0 |
| Bảo mật & Tiện ích | `jBCrypt` 0.4, `javax.mail` 1.6.2, `SLF4J` 2.0.13 + `Logback` 1.5.6 |
| Giao diện | Bootstrap 5.3.3, Chart.js 4.4.7 |
| Kiểm thử | JUnit 5.10.2, Postman |
| DevOps & Deploy | Git/GitHub, GitHub Actions, Docker (multi-stage build), Render / Railway |

---

## 5. Cấu trúc dự án

```text
volunteerhub/
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── .env.example
├── volunteerhub.properties.example
├── .github/workflows/ci.yml
├── database/
│   ├── schema.sql                  # Cấu trúc 9 bảng + ràng buộc + index
│   ├── seed.sql                    # Dữ liệu mẫu (mật khẩu chung: Vh@12345)
│   ├── optional_app_user.sql       # Tạo user DB quyền tối thiểu (SELECT/INSERT/UPDATE/DELETE)
│   ├── backup.sh / backup.ps1      # Script sao lưu DB bằng mysqldump
│   └── restore.sh                  # Script phục hồi DB
├── docs/
│   ├── endpoints.md                # Bảng toàn bộ endpoint Servlet (M1–M4)
│   ├── test-cases.md               # Bảng test case & checklist bảo mật
│   ├── VolunteerHub.postman_collection.json
│   ├── deploy-week9.md             # Hướng dẫn Docker, Cloud, CI/CD & xử lý sự cố
│   ├── report-m2-week4.md
│   └── report-week8-m1-m3.md
└── src/
    ├── main/
    │   ├── java/com/volunteerhub/
    │   │   ├── config/             # AppConfig, DBConnectionPool
    │   │   ├── controller/         # 23 Servlet (Home, Auth, Account, Admin, Org, Volunteer, Public, Stats, Report, File)
    │   │   ├── dao/                # 12 DAO (JDBC PreparedStatement thuần)
    │   │   ├── dto/                # 13 DTO (SessionUser, PageResult, DonationSummary, Stats DTOs...)
    │   │   ├── filter/             # EncodingFilter, CsrfFilter, AuthFilter, NotificationFilter
    │   │   ├── listener/           # AppContextListener
    │   │   ├── model/              # 8 Model POJO
    │   │   ├── service/            # 13 Service/Rules (nghiệp vụ & transaction)
    │   │   └── util/               # Tx, PasswordUtil, TokenUtil, ValidationUtil, FileUtil, ProofStorage...
    │   ├── resources/
    │   │   └── logback.xml
    │   └── webapp/
    │       ├── WEB-INF/
    │       │   ├── web.xml
    │       │   ├── tags/layout.tag
    │       │   └── views/          # 29 file JSP (account/, admin/, auth/, error/, finance/, fragments/, org/, public/, stats/, volunteer/)
    │       └── assets/             # css/style.css, js/{interface.js, finance.js, stats.js}
    └── test/java/com/volunteerhub/   # 20 file Unit Test JUnit 5 (controller/, dao/, service/, util/)
```

---

## 6. Yêu cầu môi trường

- **Chạy từ IDE / Maven:** JDK 21, Maven 3.9+ (hoặc Eclipse tích hợp m2e), Apache Tomcat 9.0.x, MySQL 8 (hoặc TiDB Cloud).
- **Chạy bằng Docker (khuyến nghị để demo nhanh):** Docker Desktop (gồm Docker Engine + Docker Compose v2).
- **Kiểm thử API:** Postman, trình duyệt hiện đại.

---

## 7. Hướng dẫn chạy Local

### Cách 1: Chạy bằng Docker Compose (nhanh nhất, tự dựng cả Tomcat + MySQL 8)
```powershell
git clone https://github.com/strbw/volunteerhub.git
cd volunteerhub
docker compose up --build -d
```
- Mở trình duyệt: `http://localhost:8080`
- Kiểm tra sức khỏe ứng dụng & kết nối DB: `http://localhost:8080/health?db=1`
- Dừng container: `docker compose down`

### Cách 2: Chạy trên Apache Tomcat 9 + Eclipse / Maven
1. **Clone repo:**
   ```bash
   git clone https://github.com/strbw/volunteerhub.git
   ```
2. **Tạo CSDL:** Chạy lần lượt `database/schema.sql` rồi `database/seed.sql` trên MySQL 8 hoặc TiDB Cloud.
3. **Cấu hình kết nối (chọn 1 trong 2):**
   - Copy `volunteerhub.properties.example` ra `C:\Users\<TenBan>\volunteerhub.properties` (ngoài thư mục Git) và điền thông tin DB, hoặc
   - Copy `.env.example` thành `.env` / cấu hình biến môi trường hệ điều hành.
4. **Build gói WAR:**
   ```bash
   mvn clean package
   ```
   Lệnh sẽ chạy toàn bộ Unit Test và đóng gói `target/volunteerhub.war`.
5. **Deploy lên Tomcat:** Chép `target/volunteerhub.war` vào `<TOMCAT_HOME>/webapps/` (hoặc chạy Server Tomcat 9 trong Eclipse) và truy cập `http://localhost:8080/volunteerhub`.

### Tài khoản mẫu (`database/seed.sql`, mật khẩu chung: `Vh@12345`)
- **Admin:** `admin@vh.com`
- **Tổ chức (`ORG`):** `org@vh.com`, `org2@vh.com`
- **Tình nguyện viên (`VOLUNTEER`):** `vol@vh.com`, `vol2@vh.com`, `vol3@vh.com`

---

## 8. Cấu hình biến môi trường

Thứ tự ưu tiên đọc cấu hình trong `AppConfig`: **Biến môi trường (`ENV`)** → **System property (`-D...`)** → **File `volunteerhub.properties` (`VH_CONFIG` hoặc thư mục home)** → **Giá trị mặc định**.

| Biến | Mặc định | Ý nghĩa |
| :--- | :--- | :--- |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `3306`, `volunteerhub` | Địa chỉ Data Server từ xa |
| `DB_USER`, `DB_PASSWORD` | `root`, *(rỗng)* | Tài khoản DB (khuyến nghị dùng user quyền tối thiểu theo `optional_app_user.sql`) |
| `DB_USE_SSL`, `DB_SSL_MODE` | `false`, `DISABLED` (`REQUIRED` nếu SSL=true) | Bật `true` khi kết nối MySQL/TiDB Cloud |
| `DB_POOL_SIZE` | `5` (giới hạn `1..20`) | Kích thước pool HikariCP |
| `DB_LEAK_DETECTION_MS` | `0` | Ngưỡng cảnh báo rò rỉ connection (ms, `0` = tắt) |
| `UPLOAD_DIR` | `~/volunteerhub-uploads` | Thư mục lưu avatar và ảnh chứng từ ngoài webapp |
| `APP_BASE_URL` | *(tự suy ra từ request)* | URL gốc ứng dụng (dùng tạo link đặt lại mật khẩu) |
| `SESSION_TIMEOUT_MIN` | `30` | Thời gian hết phiên (phút) |
| `COOKIE_SECURE` | `false` | Đặt `true` khi chạy HTTPS trên Cloud |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, `SMTP_FROM` | *(rỗng)* | Cấu hình gửi email đặt lại mật khẩu (bỏ trống `SMTP_HOST` = in link ra console dev) |

> **Tuyệt đối không commit** `.env` hoặc `volunteerhub.properties` lên Git; chỉ commit `.env.example` và `volunteerhub.properties.example`.

---

## 9. Tài liệu & Kiểm thử API

- **Bảng danh sách Endpoint đầy đủ (M1–M4):** [docs/endpoints.md](docs/endpoints.md)
- **Postman Collection v2.1 (tự động lấy `JSESSIONID` và `_csrf`):** [docs/VolunteerHub.postman_collection.json](docs/VolunteerHub.postman_collection.json)
- **Bảng Test Case & Rà soát bảo mật:** [docs/test-cases.md](docs/test-cases.md)
- **Bộ Unit Test JUnit 5 (20 file test trong `src/test/java/`):** chạy bằng lệnh:
  ```bash
  mvn test
  ```
- **Các nhóm kiểm thử đã thực hiện:**
  - Unit Test cho Service, Rules, DAO, Controller Security và Util (không phụ thuộc DB thật).
  - Kiểm thử chức năng theo 5 loại case (Đúng, Sai dữ liệu, Giá trị biên, Sai quyền, Dữ liệu rỗng).
  - Kiểm thử phân quyền & IDOR (`VOLUNTEER` vào `/admin/*` hoặc `/org/*`, `ORG2` sửa chiến dịch/quyên góp của `ORG1` → HTTP `403`).

---

## 10. Triển khai Cloud & CI/CD

Xem hướng dẫn chi tiết từng bước tại [docs/deploy-week9.md](docs/deploy-week9.md).

- **Kiến trúc triển khai thực tế:**
  - **Data Server:** MySQL 8 / TiDB Cloud riêng (bật SSL, user quyền tối thiểu).
  - **Application Server:** Docker Tomcat 9 chạy từ `Dockerfile` (multi-stage build, đóng gói `ROOT.war`, hỗ trợ biến `PORT` động và nén GZIP) triển khai trên **Render** / **Railway** / **VPS**.
- **CI/CD GitHub Actions ([.github/workflows/ci.yml](.github/workflows/ci.yml)):**
  - Mỗi lần `push` hoặc `pull_request` vào `develop` / `main`: tự động chạy `mvn -B test`, `mvn -B package -DskipTests`, lưu artifact `.war` và kiểm tra build Docker image.
  - Khi `push` / merge vào `main`: tự động gọi webhook `RENDER_DEPLOY_HOOK_URL` (lưu trong GitHub Secrets) để cập nhật bản chạy trên Render.
- **Quy trình Git:** Nhánh `main` (ổn định / deploy), `develop` (tích hợp), `feature/<module>-<tên>`. Quy ước commit: `feat:`, `fix:`, `test:`, `docs:`, `chore:`.

---

## 11. Bảo mật và Vận hành

### Bảo mật
- Mật khẩu băm bằng **BCrypt** (`PasswordUtil`), không lưu dạng rõ.
- **100% truy vấn JDBC dùng `PreparedStatement`**, chống SQL Injection.
- Escape đầu ra HTML bằng `<c:out>` (JSTL) để chống XSS.
- Chống CSRF trên mọi request `POST`/`PUT`/`DELETE` bằng `CsrfFilter` (`MessageDigest.isEqual`).
- Phân quyền kiểm tra hai lớp: `AuthFilter` (URL + kiểm tra lại `ACTIVE` và `role` từ DB mỗi request) và kiểm tra sở hữu tại tầng Service.
- Upload file ảnh kiểm tra **magic bytes** & kích thước (avatar/quyên góp ≤ 2MB, chứng từ chi ≤ 5MB), đổi tên thành UUID, giải mã & mã hóa lại ảnh chứng từ qua `ImageIO` (`ProofStorage`), chặn path traversal.
- Session cookie bật `HttpOnly`, hỗ trợ `Secure` khi chạy HTTPS (`COOKIE_SECURE=true`), tái tạo session ID khi đăng nhập (`req.changeSessionId()`), giới hạn sai mật khẩu 5 lần khóa 15 phút.
- Chống CSV Formula Injection trong `StatsService.csvCell()` và chống Open Redirect ở `PublicDonateServlet` & `NotificationService`.

### Vận hành
- Ghi log ứng dụng bằng **SLF4J + Logback** (`src/main/resources/logback.xml`) và lưu nhật ký kiểm toán thao tác nhạy cảm vào bảng `audit_logs` (`AuditDAO`).
- Trang lỗi riêng cho `403`, `404`, `413`, `500` trong `WEB-INF/views/error/` — không lộ stack trace ra trình duyệt.
- Theo dõi tình trạng hệ thống qua `/health` và `/health?db=1` (đo độ trễ kết nối tới DB Server).
- Sao lưu & phục hồi DB bằng `database/backup.sh` (Linux/macOS), `database/backup.ps1` (Windows) và `database/restore.sh`.
- Hướng dẫn xử lý sự cố (mất kết nối DB Cloud, cạn connection pool, hết dung lượng / mất file upload, cold start trên cloud miễn phí) xem chi tiết tại mục 7 của [docs/deploy-week9.md](docs/deploy-week9.md).
