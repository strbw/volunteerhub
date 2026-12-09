# Bảng Endpoint Hệ thống VolunteerHub (M1 – M4)

Tài liệu tổng hợp toàn bộ endpoint đã kiểm chứng trực tiếp từ các Servlet (`@WebServlet`) và cấu hình Filter (`web.xml`), phục vụ kiểm thử chức năng bằng trình duyệt và Postman (`docs/VolunteerHub.postman_collection.json`).

- **Base URL mặc định (Tomcat 9 local):** `http://localhost:8080/volunteerhub`
- **Tài khoản mẫu (`database/seed.sql`, mật khẩu chung `Vh@12345`):**
  - `admin@vh.com` (`ADMIN`)
  - `org@vh.com` (`ORG` — sở hữu chiến dịch `#1`, `#2`, `#5`)
  - `org2@vh.com` (`ORG` — sở hữu chiến dịch `#3`, `#4`)
  - `vol@vh.com`, `vol2@vh.com`, `vol3@vh.com` (`VOLUNTEER`)
- **Thứ tự Filter (`WEB-INF/web.xml`):** `EncodingFilter (/*)` → `CsrfFilter (/*)` → `AuthFilter (/admin/*, /org/*, /volunteer/*, /account/*, /report/*)` → `NotificationFilter (/*)`.

---

## 1. Hạ tầng & Trang chung

| Endpoint | Method | Tham số | Quyền & Lưu ý |
| :--- | :--- | :--- | :--- |
| `/` hoặc `/home` | `GET` | — | Công khai; hiển thị danh mục & chiến dịch công khai mới nhất |
| `/health` | `GET` | `db` (tùy chọn, VD `?db=1`) | Công khai; trả `text/plain` (`VolunteerHub OK`, kèm `DB OK` hoặc `503` nếu DB lỗi) |
| `/files/*` | `GET` | Đường dẫn `avatars/<uuid>.(jpg\|png)` hoặc `proofs/<uuid>.(jpg\|png)` | Công khai cho ảnh hợp lệ; sai định dạng hoặc path traversal (`..`) trả **404**; `CsrfFilter` bỏ qua |
| `/admin/home` | `GET` | — | Chỉ `ADMIN` (sai vai trò **403**) |
| `/org/home` | `GET` | — | Chỉ `ORG` (sai vai trò **403**) |
| `/volunteer/home` | `GET` | — | Chỉ `VOLUNTEER` (sai vai trò **403**) |

---

## 2. Module M1 — Tài khoản, Xác thực & Phân quyền

| Endpoint | Method | Tham số (Query / Body) | Quyền & Lưu ý test |
| :--- | :--- | :--- | :--- |
| `/auth/register` | `GET` | — | Công khai; lấy cookie `JSESSIONID` + `_csrf` |
| `/auth/register` | `POST` | `_csrf`, `email`, `password`, `confirm`, `fullName`, `phone`, `role` (`VOLUNTEER`\|`ORG`), `orgName` (khi `ORG`) | Công khai + bắt buộc `_csrf`; đăng ký `ORG` ở trạng thái chờ duyệt |
| `/auth/login` | `GET` | — | Công khai; nếu đã đăng nhập sẽ redirect về home theo vai trò |
| `/auth/login` | `POST` | `_csrf`, `email`, `password` | Công khai + bắt buộc `_csrf`; thành công đổi `JSESSIONID` (chống session fixation) + cấp `_csrf` mới; sai 5 lần khóa tài khoản |
| `/auth/logout` | `POST` | `_csrf` | Cần `_csrf` hợp lệ; hủy session và redirect về `/` (`GET /auth/logout` chỉ redirect `/` không đăng xuất) |
| `/auth/forgot` | `GET` / `POST` | POST: `_csrf`, `email` | Công khai; POST cần `_csrf`, luôn báo chung chung tránh dò email |
| `/auth/reset` | `GET` / `POST` | GET: `token`; POST: `_csrf`, `token`, `password`, `confirm` | Công khai; kiểm tra token hợp lệ & chưa hết hạn |
| `/account/profile` | `GET` / `POST` | POST: `_csrf`, `fullName`, `phone` | Mọi vai trò đã đăng nhập (`/account/*`); POST cần `_csrf` |
| `/account/password` | `GET` / `POST` | POST: `_csrf`, `current`, `password`, `confirm` | Mọi vai trò đã đăng nhập; POST cần `_csrf` |
| `/account/avatar` | `POST` | `multipart/form-data`: `_csrf`, `avatar` (JPG/PNG ≤ 2MB) | Mọi vai trò đã đăng nhập; vượt 2MB hoặc sai định dạng báo lỗi (không lưu ổ đĩa) |
| `/admin/users` | `GET` / `POST` | POST: `_csrf`, `id`, `action` (khóa/mở khóa/duyệt ORG) | Chỉ `ADMIN`; sai vai trò **403**; POST cần `_csrf` |

---

## 3. Module M2 — Chiến dịch, Đăng ký TNV, Điểm danh & Vòng đời

| Endpoint | Method | Tham số (Query / Body) | Quyền & Lưu ý test |
| :--- | :--- | :--- | :--- |
| `/campaigns` | `GET` | `q`, `categoryId`, `location`, `status` (`APPROVED`\|`ONGOING`\|`COMPLETED`), `page` | Công khai; chỉ trả chiến dịch công khai; `page=0/-1/9999/abc` tự kẹp an toàn |
| `/campaigns/detail` | `GET` | `id` (bắt buộc, số nguyên dương) | Công khai; chiến dịch `DRAFT`/`PENDING`/`REJECTED`/`CANCELLED` hoặc `id` sai trả **404** |
| `/org/campaigns` | `GET` | — | Chỉ `ORG`; danh sách mọi chiến dịch của tổ chức mình |
| `/org/campaigns/create` | `GET` / `POST` | POST: `_csrf`, `title`, `categoryId`, `location`, `startDate`, `endDate`, `quota`, `goalAmount`, `description` | Chỉ `ORG` đã duyệt (`verified=1`); tạo trạng thái `DRAFT` |
| `/org/campaigns/edit` | `GET` / `POST` | GET: `id`; POST: `_csrf`, `id` + các trường giống create | Chỉ `ORG` chủ sở hữu + chỉ khi `DRAFT`/`REJECTED`; ORG khác trả **403** |
| `/org/campaigns/submit` | `POST` | `_csrf`, `id` | Chỉ `ORG` chủ sở hữu; chuyển `DRAFT`/`REJECTED` → `PENDING`; ORG khác trả **403** |
| `/org/campaigns/cancel` | `POST` | `_csrf`, `id` | Chỉ `ORG` chủ sở hữu; chuyển → `CANCELLED` (chặn khi `COMPLETED`/`CANCELLED`); ORG khác trả **403** |
| `/admin/campaigns` | `GET` | `status` (tùy chọn: `DRAFT`, `PENDING`, `APPROVED`, `ONGOING`, `COMPLETED`, `REJECTED`, `CANCELLED`) | Chỉ `ADMIN`; sai vai trò **403** |
| `/admin/campaigns/approve` | `POST` | `_csrf`, `id` | Chỉ `ADMIN`; `PENDING` → `APPROVED` + gửi thông báo ORG |
| `/admin/campaigns/reject` | `POST` | `_csrf`, `id`, `reason` (bắt buộc, ≤ 500 ký tự) | Chỉ `ADMIN`; `PENDING` → `REJECTED` + gửi thông báo ORG |
| `/volunteer/registrations` | `GET` | — | Chỉ `VOLUNTEER`; danh sách hoạt động đã đăng ký |
| `/volunteer/register` | `POST` | `_csrf`, `campaignId` | Chỉ `VOLUNTEER`; kiểm tra trạng thái mở, hạn, trùng, `REJECTED`, quota (`FOR UPDATE`); gửi thông báo ORG |
| `/volunteer/cancel` | `POST` | `_csrf`, `id` | Chỉ `VOLUNTEER` chính chủ; chặn hủy nếu đã điểm danh (`attended=1`) hoặc chiến dịch đã đóng; hủy hộ người khác trả **403** |
| `/org/registrations` | `GET` | `campaignId` (tùy chọn) | Chỉ `ORG` chủ chiến dịch; xem chiến dịch của ORG khác trả **403** |
| `/org/registrations/approve` | `POST` | `_csrf`, `id`, `campaignId` (tùy chọn redirect) | Chỉ `ORG` chủ chiến dịch; kiểm tra quota `FOR UPDATE`; ORG khác trả **403** |
| `/org/registrations/reject` | `POST` | `_csrf`, `id`, `campaignId` (tùy chọn redirect) | Chỉ `ORG` chủ chiến dịch; ORG khác trả **403** |
| `/org/attendance` | `POST` | `_csrf`, `id`, `attended` (`1`\|`0`), `campaignId` (tùy chọn) | Chỉ `ORG` chủ chiến dịch; chỉ khi TNV `APPROVED` và chiến dịch `ONGOING`; ORG khác trả **403** |
| `/org/campaigns/start` | `POST` | `_csrf`, `campaignId` | Chỉ `ORG` chủ chiến dịch; `APPROVED` → `ONGOING`; ORG khác trả **403** |
| `/org/campaigns/complete` | `POST` | `_csrf`, `campaignId` | Chỉ `ORG` chủ chiến dịch; `ONGOING` → `COMPLETED`; ORG khác trả **403** |

---

## 4. Module M3 — Quyên góp, Khoản chi & Công khai Tài chính

| Endpoint | Method | Tham số (Query / Body) | Quyền & Lưu ý test |
| :--- | :--- | :--- | :--- |
| `/donate` | `GET` | `campaignId` (tùy chọn) | Công khai (khách & người đã đăng nhập); `campaignId` sai hoặc chưa công khai trả **404** |
| `/donate` | `POST` | `multipart/form-data` hoặc form: `_csrf`, `campaignId`, `donorName`, `amount`, `message`, `anonymous` (`on`), `proof` (JPG/PNG ≤ 5MB), `returnTo` | Công khai + bắt buộc `_csrf`; lỗi validation trả **400**; file quá 5MB trả **413** |
| `/campaigns/finance` | `GET` | `id` (tùy chọn) | Công khai; xem sao kê thu–chi chiến dịch công khai; `id` sai/chưa công khai trả **404** |
| `/account/donations` | `GET` / `POST` | GET: `campaignId`, `status`; POST: `_csrf`, `action=donate`, `campaignId`, `amount`, `message`, `anonymous`, `proof` | Mọi vai trò đã đăng nhập; xem & gửi quyên góp của bản thân |
| `/org/donations` | `GET` / `POST` | GET: `campaignId`, `status`; POST: `_csrf`, `action=decide`, `id`, `decision` (`CONFIRMED`\|`REJECTED`) | Chỉ `ORG` chủ chiến dịch; ORG khác trả **403** |
| `/org/donations/confirm` | `POST` | `_csrf`, `id`, `campaignId` (tùy chọn) | Chỉ `ORG` chủ chiến dịch; xác nhận quyên góp |
| `/org/donations/reject` | `POST` | `_csrf`, `id`, `campaignId` (tùy chọn) | Chỉ `ORG` chủ chiến dịch; từ chối quyên góp |
| `/admin/donations`, `/admin/donations/confirm`, `/admin/donations/reject` | `GET` / `POST` | Tương tự `/org/donations*` | Chỉ `ADMIN`; quản lý toàn hệ thống |
| `/org/expenses`, `/admin/expenses` | `GET` / `POST` | GET: `campaignId`, `edit`; POST (`multipart/form-data`): `_csrf`, `action` (`save`\|`delete`), `id`, `campaignId`, `title`, `amount`, `spentDate`, `proof` (≤ 5MB) | `ORG` (chỉ chiến dịch của mình) hoặc `ADMIN`; tổng chi không được vượt tổng thu `CONFIRMED`; cấm sửa khi chiến dịch `COMPLETED` |
| `/account/finance/proof` | `GET` | `type` (`donation`\|`expense`), `id` | Đã đăng nhập; chỉ chủ quyên góp, `ORG` chủ chiến dịch hoặc `ADMIN` được xem, sai quyền trả **403**, không thấy trả **404** |

---

## 5. Module M4 — Thông báo, Thống kê & Xuất CSV

| Endpoint | Method | Tham số (Query / Body) | Quyền & Lưu ý test |
| :--- | :--- | :--- | :--- |
| `/account/notifications` | `GET` | — | Mọi vai trò đã đăng nhập; hiển thị tối đa 50 thông báo mới nhất |
| `/account/notifications/read` | `POST` | `_csrf`, `id`, `go` (tùy chọn `1` để chuyển tới link nội bộ đã sanitize) | Mọi vai trò đã đăng nhập + `_csrf`; chỉ đánh dấu thông báo thuộc chính user đó |
| `/account/notifications/read-all` | `POST` | `_csrf` | Mọi vai trò đã đăng nhập + `_csrf`; đánh dấu tất cả thông báo của mình đã đọc |
| `/admin/stats` | `GET` | — | Chỉ `ADMIN`; sai vai trò trả **403** |
| `/org/stats` | `GET` | — | Chỉ `ORG`; sai vai trò trả **403** |
| `/org/reports/export` | `GET` | `type` (`campaigns`\|`registrations`\|`finance`), `campaignId` (bắt buộc với `registrations`, tùy chọn với `finance`) | Chỉ `ORG` (và chỉ chiến dịch mình sở hữu, khác ORG trả **403**); trả `text/csv; charset=UTF-8` có BOM `\uFEFF` |
| `/admin/reports/export` | `GET` | `type` (`campaigns`\|`registrations`\|`finance`), `campaignId` | Chỉ `ADMIN`; xuất toàn hệ thống hoặc theo `campaignId` |
| `/report/export` | `GET` | `type` (`campaigns`\|`registrations`\|`finance`), `campaignId` | `ADMIN` hoặc `ORG` (`AuthFilter` chặn `VOLUNTEER` với **403**) |

---

## 6. Hướng dẫn chạy kiểm thử API với Postman (`CsrfFilter`)

1. Import file `docs/VolunteerHub.postman_collection.json` vào Postman (Collection v2.1).
2. Kiểm tra biến collection `baseUrl` (mặc định `http://localhost:8080/volunteerhub`) và đảm bảo Tomcat 9 đang chạy.
3. **Cách xử lý `JSESSIONID` & `_csrf` tự động trong Collection:**
   - Gọi request `GET /auth/login` trước: Postman tự lưu cookie `JSESSIONID` và script `Tests` sẽ đọc `<input type="hidden" name="_csrf" value="...">` gán vào biến `{{csrfToken}}`.
   - Sau đó gọi `POST /auth/login` (Admin / Org1 / Org2 / Volunteer1). **Lưu ý:** vì `LoginServlet` gọi `req.changeSessionId()` và tạo `csrfToken` mới sau khi đăng nhập thành công, hãy gọi 1 trang `GET` bất kỳ sau login (VD `GET /org/campaigns`, `GET /admin/campaigns`, `GET /volunteer/registrations` hoặc `GET /account/notifications`) để script tự cập nhật `{{csrfToken}}` mới nhất trước khi gửi các request `POST`.
   - Mọi request `POST` có thể gửi `_csrf` trong form body (`x-www-form-urlencoded` / `form-data`) hoặc qua header `X-CSRF-Token: {{csrfToken}}`.
4. Chạy thư mục `07 - Security & Negative Tests` để kiểm chứng các mã lỗi bảo mật **403** (thiếu/sai `_csrf`, sai vai trò, IDOR giữa `org2` và `org1`) và **404** (chiến dịch chưa công khai, `id` sai, path traversal `/files/..`).
