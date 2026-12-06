# Báo cáo tiến độ Module M2 – Chiến dịch (Tuần 4 – Thành viên B)

- **Nhánh:** `feature/m2-campaign` (tách từ `develop`, chờ Team Lead review trước khi gộp vào `develop`)
- **Phạm vi:** Trọn bộ chức năng **Tuần 4 – Module M2: Chiến dịch (B1–B7)** (chưa làm phần Tuần 5: đăng ký tham gia, duyệt đăng ký, điểm danh, xuất CSV)
- **Database:** Sử dụng nguyên cấu trúc 9 bảng hiện có trên TiDB Cloud; **không** sửa hay chạy lại `schema.sql`/`seed.sql`, **không** thêm migration, **không** ảnh hưởng dữ liệu mẫu (chiến dịch 1–5).

---

## 1. Các chức năng đã hoàn thành (B1–B7)

| Mã | Chức năng | Endpoint | Phân quyền & Luật nghiệp vụ |
| :--- | :--- | :--- | :--- |
| **B1** | Tổ chức tạo chiến dịch | `GET/POST /org/campaigns/create` | Chỉ `ORG` đã duyệt (`verified = 1`); tạo trạng thái `DRAFT`; `end_date >= start_date`; `quota > 0`; `0 <= goal_amount <= 999999999999999`; ghi `audit_logs` trong `Tx.run`. |
| **B2** | Tổ chức sửa chiến dịch | `GET/POST /org/campaigns/edit?id=` | Chỉ `ORG` chủ sở hữu (`org_id` khớp, khác tổ chức trả HTTP `403`); chỉ sửa khi `DRAFT` hoặc `REJECTED`; báo lỗi tiếng Việt và giữ lại dữ liệu đã nhập khi sai. |
| **B3** | Danh sách chiến dịch của tôi | `GET /org/campaigns` | Chỉ `ORG`; hiển thị mọi trạng thái chiến dịch thuộc tổ chức mình kèm lý do từ chối nếu `REJECTED`. |
| **B4** | Gửi duyệt / Hủy chiến dịch | `POST /org/campaigns/submit`, `/org/campaigns/cancel` | `DRAFT` hoặc `REJECTED` → `PENDING` (xóa `reject_reason`); hủy → `CANCELLED` (chặn hủy khi đã `COMPLETED`/`CANCELLED`); ghi `audit_logs` trong `Tx.run`. |
| **B5** | Admin duyệt / từ chối | `GET /admin/campaigns`, `POST /admin/campaigns/approve`, `/reject` | Chỉ `ADMIN`; chỉ xử lý chiến dịch `PENDING`; duyệt → `APPROVED`; từ chối → `REJECTED` (**bắt buộc nhập `reject_reason`**); ghi `audit_logs` trong `Tx.run`. |
| **B6** | Danh sách chiến dịch công khai | `GET /campaigns` | Công khai; **chỉ** hiển thị `APPROVED`/`ONGOING`/`COMPLETED`; tìm từ khóa có dấu (`title`/`description`), lọc danh mục/địa điểm/trạng thái; phân trang an toàn (`?page=0/-1/9999/abc` không lỗi 500). |
| **B7** | Chi tiết chiến dịch | `GET /campaigns/detail?id=` | Công khai; chiến dịch `DRAFT`/`PENDING`/`REJECTED`/`CANCELLED` hoặc `id` sai/không tồn tại đều trả **404**; truyền attribute `campaign` và tự động `<jsp:include page="/WEB-INF/views/fragments/donate-form.jsp"/>` ngay khi nhánh M3 của C được merge (không lỗi 500 khi chạy độc lập). |

---

## 2. Danh sách file tạo mới & chỉnh sửa

### Tạo mới (12 file code/test + 1 file báo cáo)
- `src/main/java/com/volunteerhub/model/Organization.java`
- `src/main/java/com/volunteerhub/dto/PageResult.java`
- `src/main/java/com/volunteerhub/service/CampaignService.java`
- `src/main/java/com/volunteerhub/controller/OrgCampaignServlet.java`
- `src/main/java/com/volunteerhub/controller/AdminCampaignServlet.java`
- `src/main/java/com/volunteerhub/controller/CampaignPublicServlet.java`
- `src/main/webapp/WEB-INF/views/org/campaigns.jsp`
- `src/main/webapp/WEB-INF/views/org/campaign-form.jsp`
- `src/main/webapp/WEB-INF/views/admin/campaigns.jsp`
- `src/main/webapp/WEB-INF/views/public/campaigns.jsp`
- `src/main/webapp/WEB-INF/views/public/campaign-detail.jsp`
- `src/test/java/com/volunteerhub/service/CampaignServiceTest.java`
- `docs/report-m2-week4.md`

### Chỉnh sửa (4 file)
- `src/main/java/com/volunteerhub/model/Campaign.java` — bổ sung `orgName`, `banner`, `rejectReason`, `createdAt`.
- `src/main/java/com/volunteerhub/dao/CampaignDAO.java` — giữ nguyên `findByStatuses` cho `HomeService`, bổ sung `findById`, `findByOrgId`, `findAllForAdmin`, `search`, `countSearch`, `insert`, `update`, `updateStatus`.
- `src/main/java/com/volunteerhub/dao/OrganizationDAO.java` — giữ nguyên hàm hiện có, bổ sung `findByUserId`.
- `src/main/webapp/WEB-INF/views/dashboard.jsp` — thêm nút điều hướng `/org/campaigns` (ORG) và `/admin/campaigns` (ADMIN).

### Các file hạ tầng KHÔNG chỉnh sửa
`pom.xml`, `web.xml`, `layout.tag`, `style.css`, `database/schema.sql`, `database/seed.sql`, `filter/*`, `config/*`, `FileUtil.java`, `home.jsp`.

---

## 3. Lưu ý cho Team Lead khi kéo về chạy & review
1. **Kéo nhánh về kiểm tra:**
   ```bash
   git fetch origin
   git checkout feature/m2-campaign
   ```
2. **Môi trường & DB:**
   - Không cần chạy migration DB.
   - Không thêm dependency mới (`pom.xml` không đổi); trên Eclipse chỉ cần `Refresh (F5)` + `Project → Clean` rồi chạy trên Tomcat 9 (JDK 21).
3. **Điểm lưu ý khi gộp (merge) vào `develop`:**
   - File duy nhất có khả năng trùng vùng sửa với nhánh `feature/m3-donation` của C là `src/main/webapp/WEB-INF/views/dashboard.jsp` (nếu có conflict chỉ cần giữ cả nút M2 và M3).
   - Khi C merge `WEB-INF/views/fragments/donate-form.jsp`, trang `/campaigns/detail?id=...` sẽ tự động hiển thị form quyên góp mà không cần sửa lại code M2.
4. **Banner chiến dịch:** Tuần 4 chưa bật upload ảnh banner để tránh sửa `FileUtil.java` (hiện chỉ mở `avatars` và `proofs`); cột `banner` vẫn được giữ sẵn trong Model/DAO để mở rộng khi nhóm thống nhất.

---

## 4. Kết quả kiểm tra trước khi đẩy nhánh
- [x] Đúng kiến trúc Mô hình 3: Servlet không SQL, DAO 100% `PreparedStatement` không nghiệp vụ, Service kiểm tra quyền (`SecurityException`) & `Tx.run`.
- [x] Mọi `<form method="post">` đều có `_csrf`; mọi dữ liệu xuất ra JSP dùng `<c:out>`; hiển thị thời gian dùng `timeZone="Asia/Ho_Chi_Minh"`; toàn bộ file lưu UTF-8.
- [x] 100% `javax.*`, không lẫn `jakarta.*`, không có `System.out.println` debug, không có JSP scriptlet.
- [x] Biên dịch `--release 21` không lỗi; **17/17** JUnit 5 unit test đạt (7 test mới trong `CampaignServiceTest` + 10 test cũ).
- [x] Đã chạy live trên **Apache Tomcat 9.0.124** kết nối TiDB Cloud: `/health?db=1` (`DB OK`), `/campaigns` (kể cả `?q=sách`, `?page=0/9999/abc`), `/campaigns/detail?id=1` (`200`), `id=5`/`id=abc` (`404`), `org2` sửa chiến dịch `org1` (`403`), sai `_csrf` (`403`), Console Tomcat **0 `SEVERE`**.
- [x] `git status` sạch: không có `volunteerhub.properties`, không có `target/`, không có file cấu hình cục bộ.
