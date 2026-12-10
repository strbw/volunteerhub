# Bảng Test Case & Kết quả Kiểm thử Tuần 8 — Module M2 & M4 (Bạn 2)

- **Nhánh làm việc:** `feature/week8-test-m2-m4`
- **Phạm vi test chéo (Bạn 2):**
  - **M2:** Tạo/sửa/duyệt/từ chối/hủy chiến dịch, tìm kiếm/lọc/phân trang công khai, đăng ký TNV, duyệt/từ chối đăng ký, điểm danh, vòng đời chiến dịch (`APPROVED → ONGOING → COMPLETED`).
  - **M4 & Thông báo:** `/account/notifications` (danh sách, badge chưa đọc, đánh dấu đọc, đọc tất cả, sanitize link), `/admin/stats`, `/org/stats`, xuất CSV TNV / chiến dịch / thu-chi.
- **Tài khoản dữ liệu mẫu (`database/seed.sql`, mật khẩu chung `Vh@12345`):**
  - `admin@vh.com` (`ADMIN`, id=1)
  - `org@vh.com` (`ORG`, id=2, sở hữu chiến dịch `#1 APPROVED`, `#2 ONGOING`, `#5 DRAFT`)
  - `org2@vh.com` (`ORG`, id=3, sở hữu chiến dịch `#3 COMPLETED`, `#4 PENDING`)
  - `vol@vh.com` (`VOLUNTEER`, id=4), `vol2@vh.com` (`VOLUNTEER`, id=5), `vol3@vh.com` (`VOLUNTEER`, id=6)
- **Lưu ý tích hợp với Bạn 1 (`feature/week8-test-m1-m3`):** File này trình bày đầy đủ phần **M2 & M4** theo phân công Tuần 8; khi gộp PR có thể ghép phần M1 & M3 của Bạn 1 vào cùng tài liệu.

---

## 1. Bảng Test Case — Module M2: Quản lý & Tìm kiếm Chiến dịch

| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả kiểm chứng |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-M2-01** | Tạo chiến dịch (`/org/campaigns/create`) | Đúng | `org@vh.com` (`verified=1`) nhập đầy đủ: tên `"Trồng cây xanh 2026"`, danh mục `2`, địa điểm `"Quy Nhơn"`, bắt đầu `2026-12-20T08:00`, kết thúc `2026-12-21T17:00`, quota `30`, mục tiêu `10000000` | Tạo thành công trạng thái `DRAFT`, ghi `audit_logs` (`CAMPAIGN_CREATE`), chuyển về `/org/campaigns` kèm flash | **Pass** (`CampaignServiceTest.create_verifiedOrgCreatesDraftAndLogsAudit`) |
| **TC-M2-02** | Tạo chiến dịch | Dữ liệu rỗng | Bỏ trống `title`, `location`, `categoryId`, `startDate`, `endDate`, `quota` rồi bấm Lưu | Báo lỗi tiếng Việt rõ ràng, giữ lại giá trị form đã nhập, không tạo bản ghi, không lỗi 500 | **Pass** (`CampaignServiceTest.validateCampaignInput_rejectsBlankTitleAndInvalidDatesAndLengthBounds`) |
| **TC-M2-03** | Tạo chiến dịch | Sai dữ liệu | Nhập `endDate < startDate`, `quota = -5` hoặc `"abc"`, `goalAmount = -1000` hoặc `100.5` hoặc `categoryId = 999` | Từ chối bằng `BusinessException` tiếng Việt, không lưu DB | **Pass** (`CampaignServiceTest.parseQuota_*`, `parseGoalAmount_*`, `create_rejectsWrongRoleUnverifiedOrgAndUnknownCategory`) |
| **TC-M2-04** | Tạo chiến dịch | Giá trị biên | `endDate == startDate`, `quota = 1`, `goalAmount = 0` và `goalAmount = 999999999999999`; thử vượt biên `goalAmount = 1000000000000000`, `title` 201 ký tự, `location` 256 ký tự, `description` 5001 ký tự | Các giá trị đúng biên hợp lệ được chấp nhận; vượt biên bị từ chối với thông báo rõ | **Pass** (`CampaignServiceTest.validateCampaignInput_*`, `parseGoalAmount_*`) |
| **TC-M2-05** | Tạo chiến dịch | Sai quyền | Dùng `vol@vh.com` hoặc `admin@vh.com` truy cập `GET/POST /org/campaigns/create`; hoặc ORG có `verified = 0` gọi tạo | `vol`/`admin` bị chặn ngay **HTTP 403** (`AuthFilter` & `SecurityException`); ORG chưa duyệt báo lỗi nghiệp vụ | **Pass** (`CampaignServiceTest.create_rejectsWrongRoleUnverifiedOrgAndUnknownCategory`) |
| **TC-M2-06** | Sửa chiến dịch (`/org/campaigns/edit`) | Đúng | `org@vh.com` mở `/org/campaigns/edit?id=5` (trạng thái `DRAFT`) hoặc chiến dịch `REJECTED`, sửa tiêu đề và lưu | Cập nhật DB, ghi `audit_logs` (`CAMPAIGN_UPDATE`), chuyển về `/org/campaigns` | **Pass** (`CampaignServiceTest.editAndUpdate_enforceOwnershipAndEditableStatuses`) |
| **TC-M2-07** | Sửa chiến dịch | Sai quyền (IDOR) | `org2@vh.com` mở `GET /org/campaigns/edit?id=5` hoặc `POST /org/campaigns/edit` với `id=5` (chiến dịch của `org@vh.com`) | Chặn ngay bằng **HTTP 403 Forbidden** (`SecurityException`), không đổi dữ liệu | **Pass** (`CampaignServiceTest.editAndUpdate_*` + `OrgCampaignServlet` catch 403) |
| **TC-M2-08** | Sửa chiến dịch | Sai dữ liệu / Trạng thái | `org@vh.com` mở `/org/campaigns/edit?id=1` (`APPROVED`), `id=abc`, `id=0`, hoặc `id=999` | Chặn sửa khi khác `DRAFT`/`REJECTED`, báo lỗi tiếng Việt, không văng 500 | **Pass** (`CampaignServiceTest.editAndUpdate_*`) |
| **TC-M2-09** | Gửi duyệt & Hủy (`/org/campaigns/submit`, `/cancel`) | Đúng / Biên | `org@vh.com` gửi duyệt chiến dịch `DRAFT` hoặc `REJECTED` → `PENDING` (xóa `reject_reason`); hủy chiến dịch `APPROVED` → `CANCELLED`; thử hủy `COMPLETED` hoặc `CANCELLED` | Gửi duyệt/hủy hợp lệ chuyển trạng thái + ghi audit; hủy `COMPLETED`/`CANCELLED` bị từ chối | **Pass** (`CampaignServiceTest.submitAndCancel_transitionStatusesAndBlockInvalidStates`) |
| **TC-M2-10** | Gửi duyệt & Hủy | Sai quyền (IDOR) | `org2@vh.com` gửi `POST /org/campaigns/submit` hoặc `/cancel` với `id=5` của `org@vh.com` | Trả về **HTTP 403 Forbidden** | **Pass** (`CampaignServiceTest.submitAndCancel_*`) |
| **TC-M2-11** | Admin duyệt / từ chối (`/admin/campaigns/*`) | Đúng | `admin@vh.com` duyệt chiến dịch `#4` (`PENDING`) → `APPROVED`; hoặc từ chối kèm lý do `"Thiếu kế hoạch chi tiết"` → `REJECTED` | Đổi trạng thái, ghi `audit_logs`, gửi thông báo mới cho chủ tổ chức (`notifications`) | **Pass** (`CampaignServiceTest.adminApproveAndReject_updateStatusAuditAndNotifyOwner`) |
| **TC-M2-12** | Admin từ chối chiến dịch | Dữ liệu rỗng / Biên | `admin@vh.com` bấm Từ chối với `reason=""` / `"   "` hoặc `reason` dài 501 ký tự; hoặc duyệt chiến dịch `DRAFT`/`id=999` | Từ chối với `BusinessException` tiếng Việt, giữ nguyên trạng thái | **Pass** (`CampaignServiceTest.adminApproveAndReject_*`) |
| **TC-M2-13** | Admin duyệt / từ chối | Sai quyền | `org@vh.com` hoặc `vol@vh.com` gọi `GET /admin/campaigns` hoặc `POST /admin/campaigns/approve` | Chặn ngay **HTTP 403 Forbidden** | **Pass** (`CampaignServiceTest.adminApproveAndReject_*`, `AuthFilter`) |
| **TC-M2-14** | Tìm kiếm, lọc, phân trang (`/campaigns`) | Đúng / Dữ liệu rỗng | Mở `/campaigns`, tìm từ khóa tiếng Việt có dấu `?q=sách`, lọc `categoryId=1`, `location=Gia Lai`, `status=ONGOING`; thử từ khóa không khớp `?q=khongtontai123` | Chỉ hiển thị `APPROVED`/`ONGOING`/`COMPLETED` (không lộ `DRAFT`/`PENDING`/`REJECTED`/`CANCELLED`); không có kết quả hiển thị thông báo rỗng đẹp | **Pass** (`CampaignServiceTest.listByOrg_listForAdmin_searchPublic_andGetPublicDetail`) |
| **TC-M2-15** | Phân trang & Chi tiết (`/campaigns`, `/campaigns/detail`) | Giá trị biên / Sai dữ liệu | Mở `/campaigns?page=0`, `?page=-1`, `?page=9999`, `?page=abc`, `?status=DRAFT`; mở `/campaigns/detail?id=5` (`DRAFT`), `id=4` (`PENDING`), `id=9999`, `id=abc`, thiếu `id` | Phân trang tự kẹp về `[1..totalPages]`, bỏ qua `status=DRAFT`; chi tiết chiến dịch chưa công khai hoặc `id` sai trả **HTTP 404** đẹp, không lỗi 500 | **Pass** (`CampaignServiceTest.normalizePage_*`, `getPublicDetail`) |

---

## 2. Bảng Test Case — Module M2: Đăng ký TNV, Duyệt, Điểm danh & Vòng đời

| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả kiểm chứng |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-03** | Đăng ký TNV (`/volunteer/register`, `/org/registrations/approve`) | Giá trị biên (Hết quota) | Chiến dịch còn 0 chỗ (`approved == quota`), TNV bấm đăng ký hoặc ORG bấm duyệt đăng ký `PENDING` | Hệ thống khóa dòng `FOR UPDATE`, chặn thao tác và báo chiến dịch đã đủ số lượng | **Pass** (`RegistrationServiceTest.register_rejectsFullQuota*`, `approveAndReject_enforceQuota*`) |
| **TC-M2-16** | Đăng ký TNV (`/volunteer/register`) | Đúng | `vol3@vh.com` đăng ký chiến dịch `#1` (`APPROVED`, còn chỗ); hoặc đăng ký lại chiến dịch từng tự hủy (`CANCELLED`) | Tạo đăng ký `PENDING` (hoặc kích hoạt lại dòng `CANCELLED` về `PENDING`, `attended=0`), ghi `audit_logs`, gửi thông báo cho chủ ORG | **Pass** (`RegistrationServiceTest.register_validInsertAndReactivateAfterCancelled`) |
| **TC-M2-17** | Đăng ký TNV | Sai dữ liệu / Trùng | TNV đăng ký trùng chiến dịch đang `PENDING`/`APPROVED`; đăng ký lại sau khi bị `REJECTED`; đăng ký chiến dịch `COMPLETED` hoặc quá `end_date`; gửi `campaignId=abc` hoặc rỗng | Bị chặn với thông báo tiếng Việt hợp lệ, không tạo trùng bản ghi, không lỗi 500 | **Pass** (`RegistrationServiceTest.register_rejectsFullQuotaClosedExpiredRejectedAndWrongRole`) |
| **TC-M2-18** | Đăng ký TNV | Sai quyền | `org@vh.com` hoặc `admin@vh.com` gửi `POST /volunteer/register`; khách chưa đăng nhập truy cập `/volunteer/registrations` | `org`/`admin` bị chặn **HTTP 403**; khách chưa đăng nhập bị chuyển về `/auth/login` | **Pass** (`RegistrationServiceTest.register_*`, `AuthFilter`) |
| **TC-M2-19** | Hủy đăng ký (`/volunteer/cancel`) | Đúng / Biên | `vol@vh.com` hủy đăng ký `PENDING` hoặc `APPROVED` chưa điểm danh trên chiến dịch `APPROVED`/`ONGOING`; thử hủy đăng ký đã điểm danh (`attended=1`, VD chiến dịch `#2`) hoặc chiến dịch `COMPLETED` | Chưa điểm danh hủy thành công (`CANCELLED`); **đã điểm danh hoặc chiến dịch `COMPLETED` không được hủy** | **Pass** (`RegistrationServiceTest.cancel_allowsUnattendedOpen_blocksAttendedCompletedAndForeignIdor`) |
| **TC-M2-20** | Hủy đăng ký | Sai quyền (IDOR) | `vol2@vh.com` gửi `POST /volunteer/cancel` với `id` đăng ký của `vol@vh.com` | Chặn ngay **HTTP 403 Forbidden**, không đổi trạng thái | **Fail lúc đầu → Đã sửa (BUG-02)**, xác nhận **Pass** bằng `RegistrationServletSecurityTest` |
| **TC-M2-21** | ORG duyệt / từ chối TNV (`/org/registrations/*`) | Đúng / Sai trạng thái | `org@vh.com` duyệt hoặc từ chối đăng ký `PENDING` của chiến dịch `#1`; thử duyệt lại đăng ký đã xử lý hoặc chiến dịch `COMPLETED` | Duyệt/từ chối thành công + ghi audit + thông báo TNV; đăng ký đã xử lý hoặc chiến dịch đóng bị từ chối | **Pass** (`RegistrationServiceTest.approveAndReject_*`) |
| **TC-M2-22** | ORG xem / duyệt / điểm danh / đổi vòng đời | Sai quyền (IDOR) | `org2@vh.com` gọi `GET /org/registrations?campaignId=1`, `POST /org/registrations/approve`, `/reject`, `/org/attendance`, `/org/campaigns/start`, `/complete` trên chiến dịch của `org@vh.com` | Tất cả đều chặn ngay **HTTP 403 Forbidden** | **Fail lúc đầu → Đã sửa (BUG-02)**, xác nhận **Pass** bằng `RegistrationServletSecurityTest`, `RegistrationServiceTest`, `CampaignLifecycleServiceTest` |
| **TC-M2-23** | Điểm danh TNV (`/org/attendance`) | Đúng / Biên | `org@vh.com` đánh dấu `attended=1` và bỏ điểm danh `attended=0` cho TNV `APPROVED` của chiến dịch `#2` (`ONGOING`); thử điểm danh TNV `PENDING` hoặc chiến dịch `APPROVED`/`COMPLETED` | Chỉ cho phép khi TNV `APPROVED` và chiến dịch `ONGOING`; ghi audit + thông báo TNV; trạng thái khác bị chặn | **Pass** (`RegistrationServiceTest.markAttendance_onlyApprovedOnOngoingAndOwnerOrg`) |
| **TC-M2-24** | Vòng đời chiến dịch (`/org/campaigns/start`, `/complete`) | Đúng / Biên / Sai quyền | `org@vh.com` bấm Bắt đầu (`APPROVED → ONGOING`) và Hoàn thành (`ONGOING → COMPLETED`); thử Bắt đầu chiến dịch đang `ONGOING` hoặc Hoàn thành chiến dịch `APPROVED`; `vol`/`admin`/`org2` gọi thử | Chuyển đúng trình tự + ghi audit; sai trạng thái báo lỗi tiếng Việt; sai vai trò / không phải chủ trả **403** | **Pass** (`CampaignLifecycleServiceTest`) |
| **TC-M2-25** | Kiểm tra luật trạng thái (`RegistrationRules.isOpen`) | Dữ liệu rỗng (`null`) | Gọi `RegistrationRules.isOpen(null)` hoặc `canCancel("APPROVED", null, false)` | Trả về `false`, không ném `NullPointerException` | **Fail lúc đầu (BUG-01) → Đã sửa**, xác nhận **Pass** bằng `RegistrationRulesTest` |

---

## 3. Bảng Test Case — Module M4: Thông báo, Thống kê & Xuất CSV

| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả kiểm chứng |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-05** | Thống kê & CSV | Sai quyền | Dùng `vol@vh.com` truy cập `/admin/stats`, `/org/stats`, `/org/reports/export?type=campaigns`, `/admin/reports/export?type=campaigns`, `/report/export?type=campaigns` | Chặn ngay với **HTTP 403 Forbidden** | **Pass** (`StatsServiceTest`, `AuthFilter`) |
| **TC-06** | Xuất CSV (`/org/reports/export`, `/admin/reports/export`) | Đúng | `org@vh.com` tải CSV danh sách TNV (`?type=registrations&campaignId=1`), CSV chiến dịch (`?type=campaigns`), CSV thu-chi (`?type=finance&campaignId=2`) rồi mở bằng Excel | Tải file `.csv` thành công (`text/csv; charset=UTF-8`), có UTF-8 BOM `\uFEFF` nên tiếng Việt hiển thị đúng trong Excel | **Pass** (`StatsServiceTest.exportRegistrationsCsv_*`, `exportCampaignsAndFinanceCsv_*`) |
| **TC-M4-01** | Xuất CSV — chống CSV Formula Injection & RFC 4180 | Giá trị biên / Sai dữ liệu | Dữ liệu có dấu phẩy `,`, dấu nháy kép `"`, xuống dòng `\n`, ký tự công thức đầu ô `=SUM(A1:A2)`, `+123`, `-cmd`, `@hack`, `\t`, `\r` | Các ô chứa `,`/`"`/`\n` được bọc `"..."` và escape `""`; các ô bắt đầu bằng `= + - @ \t \r` được chèn tiền tố `'` để Excel không thực thi công thức | **Pass** (`StatsServiceTest.csvCell_*`, `exportRegistrationsCsv_*`) |
| **TC-M4-02** | Xuất CSV | Sai dữ liệu / Dữ liệu rỗng | Gọi `?type=invalid`, `?type=registrations` thiếu `campaignId`, `?type=registrations&campaignId=0`, `campaignId=abc`, `campaignId=999` | Trả về **HTTP 400 Bad Request** kèm thông báo hợp lệ, không văng 500; thiếu `type` mặc định xuất `campaigns` | **Pass** (`StatsServiceTest`, `ReportExportServlet`) |
| **TC-M4-03** | Xuất CSV | Sai quyền (IDOR) | `org2@vh.com` gọi `/org/reports/export?type=registrations&campaignId=1` hoặc `?type=finance&campaignId=2` (chiến dịch của `org@vh.com`) | Chặn ngay **HTTP 403 Forbidden** (`SecurityException`) | **Pass** (`StatsServiceTest.exportRegistrationsCsv_*`, `exportCampaignsAndFinanceCsv_*`) |
| **TC-M4-04** | Dashboard Thống kê (`/admin/stats`, `/org/stats`) | Đúng / Dữ liệu rỗng | `admin@vh.com` mở `/admin/stats`; `org@vh.com` mở `/org/stats`; trường hợp tổ chức chưa có chiến dịch hoặc tháng không có giao dịch | Hiển thị đúng KPI, 7 trạng thái chiến dịch, chuỗi 6 tháng gần nhất (tháng rỗng điền `0`), tỷ lệ điểm danh `0%` khi mẫu bằng 0 (không chia cho 0), Chart.js vẽ đủ 2 biểu đồ | **Pass** (`StatsServiceTest.getAdminStats_*`, `getOrgStats_*`, `buildMonthlySeries_*`, `calculateAttendanceRate_*`) |
| **TC-M4-05** | Dashboard Thống kê | Sai quyền | `org@vh.com` mở `/admin/stats`; `admin@vh.com` mở `/org/stats`; khách chưa đăng nhập mở `/admin/stats` | `org` vào `/admin/stats` → **403**; `admin` vào `/org/stats` → **403**; khách chưa đăng nhập → chuyển `/auth/login` | **Pass** (`StatsServiceTest`, `AuthFilter`) |
| **TC-M4-06** | Thông báo (`/account/notifications`) | Đúng | Đăng nhập `org@vh.com` hoặc `vol@vh.com`, mở `/account/notifications`, kiểm tra badge chưa đọc trên navbar, bấm **Đã đọc**, **Xem** (`go=1`), **Đánh dấu tất cả đã đọc** | Liệt kê tối đa 50 thông báo mới nhất; bấm đọc cập nhật `is_read=1`, giảm badge; `go=1` chuyển đúng link nội bộ | **Pass** (`NotificationServiceTest.listCountUnreadMarkReadAndMarkAllRead_*`) |
| **TC-M4-07** | Thông báo — Sanitize Link & Cắt độ dài | Giá trị biên / Bảo mật (Open Redirect) | Thử tạo/đọc thông báo có link `https://evil.example/phish`, `//evil.example`, `javascript:alert(1)`, `org/campaigns`, link dài 301 ký tự, nội dung dài 550 ký tự | Link ngoài/không bắt đầu bằng `/` hoặc bắt đầu bằng `//` bị loại về `null`; link nội bộ tối đa 255 ký tự; nội dung tối đa 500 ký tự | **Pass** (`NotificationServiceTest.sanitizeLink_*`, `notify_*`) |
| **TC-M4-08** | Thông báo | Dữ liệu rỗng / Sai dữ liệu | Tài khoản chưa có thông báo mở `/account/notifications`; gửi `POST /account/notifications/read` với `id=abc` hoặc thiếu `id`; `notify` với `userId<=0` hoặc `content=""` | Trang hiển thị hộp thông báo rỗng thân thiện; `id` sai đặt `flashError` và quay lại trang thông báo (không 500); `notify` bỏ qua an toàn | **Pass** (`NotificationServiceTest`, `NotificationServlet`) |
| **TC-M4-09** | Thông báo | Sai quyền (IDOR & Chưa đăng nhập) | Khách chưa đăng nhập gọi `/account/notifications`; `vol2@vh.com` gửi `POST /account/notifications/read` với `id` thông báo thuộc về `vol@vh.com` | Khách chưa đăng nhập bị chuyển về `/auth/login` (`NotificationService` ném `SecurityException` nếu `actor=null`); `vol2` đọc thông báo của `vol` trả về `null`, **không** đánh dấu đã đọc và **không** lộ link | **Pass** (`NotificationServiceTest.listAndMarkRequireLogin`, `listCountUnreadMarkReadAndMarkAllRead_*`) |

---

## 4. Checklist Rà soát Phân quyền & Bảo mật (Phạm vi M2 & M4)

| Hạng mục | Nội dung kiểm tra (Code Review + Unit Test + Postman) | Kết quả |
| :--- | :--- | :--- |
| **1. Phân quyền & IDOR** | `AuthFilter` chặn đúng URL (`/admin/*`, `/org/*`, `/volunteer/*`, `/account/*`, `/report/*`) và kiểm tra lại trạng thái `ACTIVE` + `role` từ DB mỗi request. `CampaignService`, `CampaignLifecycleService`, `RegistrationService`, `StatsService`, `NotificationService` đều kiểm tra chủ sở hữu (`org_id` / `ownerUserId` / `user_id`). Đã phát hiện và sửa **BUG-02** để `OrgRegistrationServlet` & `RegistrationServlet` trả đúng HTTP **403** thay vì 500 khi xảy ra `SecurityException`. | **Đạt (sau khi sửa BUG-02)** |
| **2. CSRF** | `CsrfFilter` chạy trên mọi `POST`/`PUT`/`DELETE` (trừ `/assets/*`, `/files/*`), so sánh constant-time (`MessageDigest.isEqual`) với `_csrf` hoặc header `X-CSRF-Token`. Rà soát toàn bộ JSP M2 & M4 (`org/campaigns.jsp`, `org/campaign-form.jsp`, `org/registrations.jsp`, `admin/campaigns.jsp`, `volunteer/registrations.jsp`, `fragments/register-box.jsp`, `account/notifications.jsp`, `layout.tag`): 100% `<form method="post">` đều có `<input type="hidden" name="_csrf" ...>`. Thiếu/sai `_csrf` trả **403 CSRF**. | **Đạt** |
| **3. XSS** | Rà soát toàn bộ 10 JSP M2 & M4: mọi dữ liệu người dùng nhập (`title`, `description`, `location`, `rejectReason`, `fullName`, `email`, `phone`, `content`, `q`, `chart*`) đều xuất qua `<c:out value="..." />`, không dùng scriptlet, không có `escapeXml="false"`. | **Đạt** |
| **4. SQL Injection** | Rà soát `CampaignDAO`, `CampaignLockDAO`, `RegistrationDAO`, `StatsDAO`, `NotificationDAO`: 100% dùng `PreparedStatement` có `?` bind tham số; bộ lọc `status` được whitelist bằng `PUBLIC_STATUSES` / `ALL_STATUSES` trước khi truy vấn; `q=' OR '1'='1` chỉ là chuỗi tìm kiếm `LIKE ?`. | **Đạt** |
| **5. CSV Injection & Open Redirect** | `StatsService.csvCell()` chèn tiền tố `'` cho `= + - @ \t \r` và bọc `"..."` theo RFC 4180; mọi file CSV có UTF-8 BOM + `X-Content-Type-Options: nosniff` + `Cache-Control: private, no-store`. `NotificationService.sanitizeLink()` chỉ cho phép đường dẫn nội bộ bắt đầu bằng `/` (không `//`). | **Đạt** |
| **6. Trang lỗi** | `web.xml` map `403`, `404`, `413`, `500`, `Throwable` sang các trang `/WEB-INF/views/error/*.jsp` thân thiện, không lộ stack trace. `/campaigns/detail?id=9999` và `id=abc` trả đúng 404. | **Đạt** |
| **7. Bảo mật Git** | Kiểm tra `git status` trên nhánh `feature/week8-test-m2-m4`: không có `volunteerhub.properties`, `.env`, mật khẩu DB hay thư mục `target/`. | **Đạt** |

---

## 5. Nhật ký Bug phát hiện & đã sửa trong Tuần 8

### BUG-01 — `RegistrationRules.isOpen(null)` ném `NullPointerException` (Module M2)
- **Mức độ:** Trung bình (lỗi nhỏ, làm `mvn test` ban đầu Fail `1/43` ở `RegistrationRulesTest.openStatuses`).
- **Tái hiện:** Chạy `mvn test` ngay khi kéo nhánh `develop` về (commit `375c6a6`) → `RegistrationRules.isOpen(null)` gọi `List.of("APPROVED", "ONGOING").contains(null)`, trong Java 21 `ImmutableCollections` ném `NullPointerException`.
- **Cách sửa:** Bổ sung kiểm tra `campaignStatus != null && OPEN.contains(campaignStatus)` trong [RegistrationRules.java](../src/main/java/com/volunteerhub/util/RegistrationRules.java).
- **Kiểm chứng:** `RegistrationRulesTest.openStatuses` và `RegistrationRulesTest.cancelRules` (với `campaignStatus = null`) đều **Pass**.
- **Commit:** `fix(m2): handle null status in RegistrationRules and return 403 on SecurityException`

### BUG-02 — `OrgRegistrationServlet` và `RegistrationServlet` trả HTTP 500 thay vì 403 khi xảy ra IDOR (`SecurityException`) (Module M2)
- **Mức độ:** Cao về bảo mật/chuẩn HTTP (lỗi nhỏ, sửa cục bộ trong 2 servlet M2).
- **Tái hiện:**
  1. Đăng nhập `org2@vh.com`, gọi `GET /org/registrations?campaignId=1` hoặc `POST /org/registrations/approve` (`id=1`, `campaignId=1`) hoặc `POST /org/campaigns/start` (`campaignId=1`) trên chiến dịch của `org@vh.com`.
  2. Hoặc đăng nhập `vol2@vh.com`, gọi `POST /volunteer/cancel` với `id` đăng ký của `vol@vh.com`.
  3. Trước khi sửa: 2 servlet không bắt `SecurityException`, để exception thoát ra `<error-page><exception-type>java.lang.SecurityException</exception-type>` trỏ tới `403.jsp` (không gọi `setStatus(403)`), nên Tomcat trả về mã HTTP **500** thay vì **403** (khác với `OrgCampaignServlet`, `AdminCampaignServlet`, `StatsServlet`, `ReportExportServlet`, `DonationServlet`, `ExpenseServlet` đều bắt `SecurityException` và gọi `resp.sendError(403)`).
- **Cách sửa:** Bắt `SecurityException` và gọi `resp.sendError(HttpServletResponse.SC_FORBIDDEN)` trong [OrgRegistrationServlet.java](../src/main/java/com/volunteerhub/controller/OrgRegistrationServlet.java) (`doGet`, `doPost`) và [RegistrationServlet.java](../src/main/java/com/volunteerhub/controller/RegistrationServlet.java) (`doGet`, `doPost`).
- **Kiểm chứng:** Thêm bộ test [RegistrationServletSecurityTest.java](../src/test/java/com/volunteerhub/controller/RegistrationServletSecurityTest.java) (3 test Pass, xác nhận gọi `sendError(403)` và không redirect).
- **Commit:** `fix(m2): handle null status in RegistrationRules and return 403 on SecurityException`
# Bảng Test Case & Rà soát Bảo mật – Tuần 8 (VolunteerHub)

> **Phạm vi hiện tại:** Phần **Bạn 1 (`feature/week8-test-m1-m3`)** – Test chéo **Module M1 (Tài khoản & Phân quyền)** và **Module M3 (Quyên góp & Tài chính công khai)**.
> *(Bạn 2 bổ sung phần M2 & M4 bên dưới hoặc gộp khi merge PR Tuần 8.)*

- **Môi trường kiểm thử:** JDK 21 (`--release 21`), Apache Tomcat 9.0.124 (`javax.*`), JUnit 5.10.2, TiDB Cloud (`volunteerhub`).
- **Phương pháp xác minh:** Kết hợp **Unit Test JUnit 5** (44/44 test M1 & M3 đạt) và **Kiểm thử Live HTTP** trên `http://localhost:8080/volunteerhub` (Console Tomcat `0 SEVERE`).

---

## Phần 1: Test Case Module M1 – Tài khoản & Phân quyền

### 1.1. Đăng ký tài khoản (`/auth/register`)
| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| M1-01 | Đăng ký TNV | Đúng | Nhập email mới hợp lệ, họ tên 2–100 ký tự, SĐT `0912345678`, MK `Vh@12345`, vai trò `VOLUNTEER` | Tạo tài khoản `ACTIVE`, chuyển về `/auth/login` kèm thông báo thành công | Đạt (xác minh logic + validation) | PASS |
| M1-02 | Đăng ký Tổ chức | Đúng | Vai trò `ORG`, nhập tên tổ chức 2–150 ký tự | Tạo `users.status = PENDING`, `organizations.verified = 0`, báo chờ Admin duyệt | Đạt (`AuthService.register`) | PASS |
| M1-03 | Đăng ký tự nâng quyền | Sai quyền | Sửa form `role=ADMIN` rồi gửi `POST /auth/register` | Từ chối: "Vai trò không hợp lệ." (không cho tự đăng ký ADMIN) | Bị chặn bằng `BusinessException` (`AuthServiceTest`) | PASS |
| M1-04 | Đăng ký dữ liệu sai | Sai | Email sai định dạng, MK yếu (`weakpass`), xác nhận MK không khớp, SĐT `12345`, email trùng `EXISTS@vh.com` | Mỗi trường hợp trả `BusinessException` tiếng Việt rõ ràng, không lỗi 500 | Bị chặn đủ 5 ca (`AuthServiceTest`, `ValidationUtilTest`) | PASS |
| M1-05 | Đăng ký rỗng / biên | Biên / Rỗng | Họ tên 1 ký tự / 101 ký tự, tên tổ chức 1 ký tự, MK 7 ký tự / 73 ký tự, email rỗng | Chặn mọi ca vượt biên; chấp nhận MK đúng 8 và 72 ký tự | Đạt (`AuthServiceTest`, `FileUtilAndValidationEdgeTest`) | PASS |

### 1.2. Đăng nhập & Khóa tạm 5 lần (`/auth/login`)
| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| M1-06 | Đăng nhập hợp lệ | Đúng | Đăng nhập `admin@vh.com`, `org@vh.com`, `org2@vh.com`, `vol2@vh.com` / `Vh@12345` | HTTP 302 chuyển về trang chủ vai trò, đổi session ID (chống session fixation) và cấp `_csrf` mới | Live HTTP 302 thành công cho cả 4 tài khoản | PASS |
| M1-07 | Khóa đăng nhập sai 5 lần | Biên | Nhập sai MK 5 lần liên tiếp trên cùng tài khoản | Lần 1–4 tăng `failed_login`; lần 5 khóa tạm 15 phút (`locked_until`) và reset `failed_login = 0`; lần 6 nhập đúng MK vẫn bị chặn báo còn bao nhiêu phút | Đạt (`AuthServiceTest.login_locksAccountFor15MinutesOnFifthConsecutiveFailure`) | PASS |
| M1-08 | Mở khóa sau hết hạn | Biên | `locked_until` đã qua thời điểm hiện tại, nhập đúng MK (email có chữ hoa/khoảng trắng) | Đăng nhập thành công, xóa `locked_until` và `failed_login = 0` | Đạt (`AuthServiceTest.login_succeedsAfterLockExpiresAndResetsFailedState`) | PASS |
| M1-09 | Tài khoản LOCKED / PENDING | Sai quyền | Đăng nhập tài khoản `status = LOCKED` hoặc ORG `status = PENDING` | Chặn đăng nhập với thông báo tương ứng ("đã bị quản trị viên khóa" / "đang chờ quản trị viên duyệt") | Đạt (`AuthServiceTest`) | PASS |
| M1-10 | Dữ liệu rỗng / SQLi | Rỗng / Sai | Gửi email không tồn tại, `password = null`, hoặc email `' OR '1'='1` | Trả thông báo chung (không lộ email tồn tại), không lỗi SQL, không lọt đăng nhập | Live HTTP 200 (giữ ở trang login, 0 `SQLException`) + `AuthServiceTest` | PASS |

### 1.3. Quên mật khẩu & Đổi mật khẩu (`/auth/forgot`, `/auth/reset`, `/account/password`)
| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| M1-11 | Yêu cầu đặt lại MK | Đúng | Gửi email tài khoản `ACTIVE` hợp lệ lên `/auth/forgot` | Sinh token URL-safe 43 ký tự, lưu SHA-256 hash vào DB (hiệu lực 30 phút) | Đạt (`TokenUtilTest`, `AccountService`) | PASS |
| M1-12 | Chống dò email (enumeration) | Sai / Rỗng | Gửi email không tồn tại, email `LOCKED`, `PENDING`, hoặc rỗng lên `/auth/forgot` | Không ném lỗi, luôn trả cùng một thông báo chung | Đạt (`AccountAndAdminUserServiceTest.requestPasswordReset_ignoresUnknownOrInactiveEmailSilently`) | PASS |
| M1-13 | Token đặt lại MK sai / hết hạn | Biên / Sai | Truy cập `/auth/reset?token=` rỗng, sai token, hoặc token quá 30 phút | Báo "Liên kết không hợp lệ hoặc đã hết hạn." | Đạt (`AccountAndAdminUserServiceTest.validateResetToken_enforcesPresenceMatchAndExpiry`) | PASS |
| M1-14 | Đổi mật khẩu sai MK cũ / trùng MK cũ | Sai | Nhập sai MK hiện tại, MK mới yếu (`short1`), xác nhận sai, hoặc MK mới trùng MK cũ | Chặn toàn bộ với thông báo tiếng Việt cụ thể | Đạt (`AccountAndAdminUserServiceTest.changePassword_validatesCurrentStrengthConfirmAndReuse`) | PASS |
| M1-15 | Chưa đăng nhập vào đổi MK | Sai quyền | Khách chưa đăng nhập mở `/account/password` | `AuthFilter` chuyển hướng về `/auth/login` (HTTP 302) | Đạt (`AuthFilter`) | PASS |

### 1.4. Hồ sơ cá nhân & Ảnh đại diện (`/account/profile`, `/account/avatar`)
| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| M1-16 | Xem & sửa hồ sơ hợp lệ | Đúng | Đăng nhập `vol2@vh.com` mở `/account/profile`; cập nhật họ tên có khoảng trắng đầu/cuối, SĐT để trống | HTTP 200; trim họ tên, lưu `phone = null` khi để trống | Live HTTP 200 + `AccountAndAdminUserServiceTest.updateProfile_*` | PASS |
| M1-17 | Sửa hồ sơ sai / rỗng | Sai / Biên | Họ tên 1 ký tự hoặc 101 ký tự, SĐT `1234` | Báo lỗi tiếng Việt, không lưu vào DB | Đạt (`AccountAndAdminUserServiceTest`) | PASS |
| M1-18 | Upload avatar JPG/PNG hợp lệ | Đúng | Upload ảnh đúng magic bytes JPG (`FF D8 FF`) / PNG (`89 50 4E 47`) ≤ 2MB | Lưu dưới `avatars/<uuid>.(jpg|png)` ngoài webapp và xóa ảnh cũ | Đạt (`FileUtilAndValidationEdgeTest`) | PASS |
| M1-19 | Upload avatar file giả / quá dung lượng | Sai / Biên | Đổi đuôi `.txt` thành `.jpg`; upload file `2.5 MB` (> 2MB); upload file 0 byte | Chặn hoàn toàn, không lưu file lên ổ đĩa; báo lỗi tiếng Việt | Live HTTP 302 kèm `flashError` trên `/account/avatar` + `FileUtilAndValidationEdgeTest` | PASS |
| M1-20 | Khách mở hồ sơ / path traversal | Sai quyền | Chưa đăng nhập mở `/account/profile`; gọi `/files/../../volunteerhub.properties` | `/account/profile` → 302 login; `/files/../../...` → HTTP 404/400, không lộ file | Live HTTP 302 và 404/400 + `FileUtilAndValidationEdgeTest.resolve_*` | PASS |

### 1.5. Quản trị người dùng (`/admin/users`)
| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| M1-21 | Admin xem danh sách user | Đúng | Đăng nhập `admin@vh.com` mở `/admin/users` | HTTP 200, hiển thị đầy đủ danh sách user | Live HTTP 200 + `AccountAndAdminUserServiceTest` | PASS |
| M1-22 | Sai vai trò truy cập `/admin/users` | Sai quyền | `vol2@vh.com` hoặc `org@vh.com` mở `/admin/users` hoặc gọi `AdminUserService` | HTTP 403 Forbidden (ở cả `AuthFilter` và `AdminUserService`) | Live HTTP 403 (`vol2@vh.com`) + `AccountAndAdminUserServiceTest` | PASS |
| M1-23 | Admin tự khóa mình hoặc khóa Admin khác | Biên / Sai | Admin gửi `action=lock` lên chính mình hoặc Admin khác | Từ chối bằng `BusinessException` | Đạt (`AccountAndAdminUserServiceTest`) | PASS |
| M1-24 | Chuyển trạng thái sai / user không tồn tại | Sai | `unlock` tài khoản `ACTIVE`, `approve` tài khoản `ACTIVE`, `lock` tài khoản `LOCKED`, `action=delete`, `id=999` | Từ chối với thông báo tiếng Việt rõ ràng | Đạt (`AccountAndAdminUserServiceTest`) | PASS |
| M1-25 | POST `/admin/users` sai CSRF | Sai quyền | Admin gửi `POST /admin/users` với `_csrf=BAD` | HTTP 403 Forbidden | Live HTTP 403 | PASS |

---

## Phần 2: Test Case Module M3 – Quyên góp & Tài chính công khai

### 2.1. Quyên góp công khai & thành viên (`/donate`, `/account/donations`)
| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| M3-01 (TC-01) | Quyên góp khách + ảnh biên lai | Đúng | Khách chưa đăng nhập mở `/donate?campaignId=2`, nhập tên + `100000` + ảnh JPG/PNG ≤ 2MB | Lưu `PENDING`, `user_id = NULL`, tạo ảnh biên lai `proofs/<uuid>.jpg`, ghi `audit_logs` + thông báo ORG | Đạt (`AuditDAOTest`, `ProofStorageTest`, live `/donate` 200) | PASS |
| M3-02 (TC-02) | Quyên góp file giả / quá 2MB / tên rỗng | Biên / Sai | Upload file `.txt` đổi đuôi `.jpg`, file `2.5 MB` (> 2MB), file `5.5 MB` (> 5MB), hoặc để trống tên khách | Báo lỗi tiếng Việt (HTTP 400) hoặc HTTP 413, không lỗi 500, không lưu file lên ổ đĩa | Live HTTP 400 (file giả, 2.5MB) & HTTP 413 (5.5MB) + `FinanceServiceAndRulesTest` | PASS |
| M3-03 | Số tiền biên & sai định dạng | Biên / Sai | `1` đồng, `999999999999999` (đạt); `0`, `-1`, `1.5`, `1e4`, `1,000`, `1000000000000000`, `NaN`, rỗng | Chấp nhận 2 mốc biên nguyên dương; chặn tất cả ca sai/vượt `DECIMAL(15,0)` | Đạt (`FinanceValidationTest`, `FinanceServiceAndRulesTest`) | PASS |
| M3-04 | Lời nhắn vượt giới hạn / XSS | Biên / Sai | Lời nhắn 501 ký tự; tên & lời nhắn chứa `<script>alert(1)</script>` | Chặn >500 ký tự; hiển thị escape `<c:out>`, không chạy JS | Live HTTP 400 (raw `<script>` bị escape hoàn toàn) + `FinanceServiceAndRulesTest` | PASS |
| M3-05 | Quyên góp chiến dịch sai ID / chưa công khai / ẩn danh | Sai / Biên | `/donate?campaignId=abc`, `/donate?campaignId=9999`; đánh dấu ẩn danh | ID sai/không tồn tại trả HTTP 404; khoản ẩn danh hiển thị "Nhà hảo tâm ẩn danh" công khai | Live HTTP 404 (`abc`, `9999`) + `DonationSummaryTest` | PASS |

### 2.2. Xác nhận / Từ chối quyên góp (`/org/donations`, `/admin/donations`)
| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| M3-06 | ORG xem quyên góp chiến dịch mình | Đúng | `org@vh.com` mở `/org/donations?campaignId=2` | HTTP 200, hiển thị danh sách khoản quyên góp + tổng thu `CONFIRMED` và `%` mục tiêu | Live HTTP 200 | PASS |
| M3-07 | IDOR – ORG khác xem/xử lý chiến dịch | Sai quyền | `org2@vh.com` mở `/org/donations?campaignId=2` (chiến dịch của `org1`) | HTTP 403 Forbidden (ở `FinanceService.requireOwner`) | Live HTTP 403 + `FinancePermissionTest` | PASS |
| M3-08 | VOLUNTEER truy cập `/org/donations` | Sai quyền | `vol2@vh.com` truy cập `/org/donations` hoặc gọi `decide()` | HTTP 403 Forbidden / `SecurityException` | Live HTTP 403 + `FinanceServiceAndRulesTest` | PASS |
| M3-09 | Trạng thái lọc / quyết định sai | Sai / Rỗng | Lọc `status=INVALID_STATUS`; gọi `decide` với `status=PENDING` hoặc `null` | Chặn bằng `BusinessException` rõ ràng | Đạt (`FinanceServiceAndRulesTest`) | PASS |
| M3-10 | Xác nhận trên chiến dịch `COMPLETED` | Biên / Luật | Gọi `FinanceRules.assertNotLocked` trên chiến dịch `COMPLETED` | Chặn: "Chiến dịch đã hoàn thành, không thể thay đổi thu chi." | Đạt (`FinanceServiceAndRulesTest.financeRules_assertNotLocked_*`) | PASS |

### 2.3. Quản lý khoản chi & chứng từ (`/org/expenses`, `/admin/expenses`)
| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| M3-11 (TC-04) | Tổng chi vượt tổng thu 1 đồng & chiến dịch `COMPLETED` | Biên / Luật | Tổng thu `CONFIRMED` = `5.000.000đ`, chi `5.000.000đ` (được) vs `5.000.001đ` (chặn); chi trên chiến dịch `COMPLETED` (chặn) | Cho phép bằng đúng tổng thu; chặn vượt 1 đồng và chặn chiến dịch `COMPLETED`, giữ nguyên dữ liệu cũ | Đạt (`FinanceRulesTest`, `FinanceServiceAndRulesTest.financeRules_assertCanSpend_*`) | PASS |
| M3-12 | Upload chứng từ giả / quá 5MB / thiếu chứng từ | Sai / Biên | Upload `.txt`/`.exe`/`.pdf` giả ảnh, file > 5MB, hoặc nội dung rỗng | Chặn (HTTP 400 / 413), không để sót file rác trên ổ đĩa | Live HTTP 400 (`org2` gửi file giả) + `ProofStorageTest`, `FinanceServiceAndRulesTest` | PASS |
| M3-13 | Ngày chi tương lai / không tồn tại | Sai / Biên | `spentDate` = ngày mai, `2026-02-30`, `0001-01-01`, `null` | Chặn: "Ngày chi không hợp lệ hoặc nằm trong tương lai." | Đạt (`FinanceValidationTest`, `FinanceServiceAndRulesTest`) | PASS |
| M3-14 | IDOR & Sai vai trò quản lý khoản chi | Sai quyền | `org2@vh.com` mở `/org/expenses?campaignId=2`; `vol2@vh.com` mở `/org/expenses` | Cả 2 trả HTTP 403 Forbidden | Live HTTP 403 + `FinanceServiceAndRulesTest` | PASS |
| M3-15 | Nội dung rỗng / vượt 200 ký tự | Rỗng / Biên | `title = "   "` hoặc dài 201 ký tự | Chặn bằng `BusinessException` | Đạt (`FinanceValidationTest`, `FinanceServiceAndRulesTest`) | PASS |

### 2.4. Trang công khai tài chính & Chứng từ riêng tư (`/campaigns/finance`, `/account/finance/proof`)
| Mã | Chức năng | Loại | Thao tác / Dữ liệu thử | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| M3-16 | Xem công khai tài chính chiến dịch hợp lệ | Đúng | Khách mở `/campaigns/finance` và `/campaigns/finance?id=2` | HTTP 200; hiển thị tổng thu `CONFIRMED`, tổng chi, số dư, thanh tiến độ, bảng sao kê; không lộ tên người ẩn danh và không lộ đường dẫn chứng từ | Live HTTP 200 + `DonationSummaryTest` | PASS |
| M3-17 | ID sai / không tồn tại trên `/campaigns/finance` | Sai / Biên | Mở `/campaigns/finance?id=abc` và `/campaigns/finance?id=9999` | HTTP 404 đẹp, không lộ stack trace | Live HTTP 404 (0 stack trace) | PASS |
| M3-18 | Khách truy cập chứng từ riêng tư | Sai quyền | Chưa đăng nhập mở `/account/finance/proof?type=donation&id=1` | Chuyển hướng `/auth/login` (HTTP 302) | Live HTTP 302 | PASS |
| M3-19 | IDOR truy cập chứng từ chiến dịch người khác | Sai quyền | `org2@vh.com` mở `/account/finance/proof?type=donation&id=1` (của chiến dịch `org1`) | HTTP 403 Forbidden | Live HTTP 403 | PASS |
| M3-20 | Path traversal trên `ProofStorage` | Sai quyền | Gọi `ProofStorage.resolve("../../volunteerhub.properties")`, `avatars/123.jpg`, `finance-proofs/../../file.png` | Trả `null`, không đọc được file ngoài thư mục chứng từ | Đạt (`ProofStorageTest`) | PASS |

---

## Phần 3: Checklist rà soát Phân quyền & Bảo mật (8/8 hạng mục bắt buộc)

| STT | Hạng mục | Cách kiểm tra thực tế | Kết quả đạt được | Đạt? |
| :-: | :--- | :--- | :--- | :---: |
| 1 | **Phân quyền & IDOR** | Dùng `vol2@vh.com` mở `/admin/users`, `/org/donations`, `/org/expenses`, `/admin/stats`, `/org/stats`, `/report/export?type=campaigns`; dùng `org2@vh.com` mở `/org/donations?campaignId=2`, `/org/expenses?campaignId=2`, `/account/finance/proof?type=donation&id=1` | Toàn bộ trả **HTTP 403 Forbidden** | PASS |
| 2 | **CSRF** | Gửi POST không có hoặc sai `_csrf` tới `/donate`, `/auth/register`, `/admin/users`; quét toàn bộ JSP M1 & M3 | Toàn bộ trả **HTTP 403 Forbidden**; 100% form POST M1/M3 đều có `_csrf` | PASS |
| 3 | **XSS** | Gửi `<script>alert(1)</script>` vào `donorName` và `<script>alert(2)</script>` vào `message` trên `/donate`; kiểm tra `<c:out>` toàn bộ JSP M1/M3 | Chuỗi `<script>` được escape HTML, không tồn tại thẻ script thô, không bật popup | PASS |
| 4 | **SQL Injection** | Gửi `' OR '1'='1` vào `email`/`password` của `/auth/login` và `?q=` của `/campaigns` | Không lọt đăng nhập, không báo lỗi SQL (`0 SQLException`), 100% `PreparedStatement` | PASS |
| 5 | **Upload file** | Upload file `.txt` đổi đuôi `.jpg`, file `.exe`/`.pdf` giả ảnh, ảnh `2.5 MB` (> 2MB) và `5.5 MB` (> 5MB) vào `/donate`, `/account/avatar`, `/org/expenses` | Bị chặn bằng HTTP `400` / `413` / `302` kèm thông báo tiếng Việt rõ ràng; không lưu file rác lên ổ đĩa | PASS |
| 6 | **Truy cập tệp riêng tư & Path Traversal** | Mở `/files/../../volunteerhub.properties`, `/files/..%2F..%2Fvolunteerhub.properties`; khách và `org2` mở `/account/finance/proof?type=donation&id=1` | `/files/..` trả **404/400**; khách vào proof trả **302 login**; `org2` vào proof `org1` trả **403** | PASS |
| 7 | **Trang lỗi** | Mở `/campaigns/detail?id=9999`, `/campaigns/finance?id=abc`, `/campaigns/finance?id=9999`, `/donate?campaignId=abc`, `/nonexistent-route` | Trả **404**, giao diện trang lỗi sạch, không lộ stack trace; Console Tomcat **0 `SEVERE`** | PASS |
| 8 | **Bảo mật Git** | Kiểm tra `git status` trước khi commit | Không có `volunteerhub.properties`, `.env`, `target/`, file ảnh upload hay file rác workspace | PASS |

---

## Phần 4: Nhật ký lỗi phát hiện trong quá trình kiểm thử (Bug Log)

| Mã lỗi | Module | Vị trí | Mô tả & Bước tái hiện | Đề xuất khắc phục |
| :--- | :---: | :--- | :--- | :--- |
| **BUG-W8-01** | M2 | `src/main/java/com/volunteerhub/util/RegistrationRules.java` (dòng 11) | Chạy unit test sẵn có `RegistrationRulesTest.openStatuses()` trên `develop` bị **FAIL** với `java.lang.NullPointerException` tại `RegistrationRules.isOpen(null)` vì `List.of("APPROVED", "ONGOING").contains(null)` ném NPE trong Java 21. | Đổi dòng 11 thành `return campaignStatus != null && OPEN.contains(campaignStatus);` *(ghi nhận để Bạn 2 phụ trách M2 / Team Lead xử lý, không sửa lấn phạm vi M2 trên nhánh M1–M3)*. |

### Lưu ý dữ liệu trên DB chung TiDB Cloud khi test live
- Tài khoản `vol@vh.com` trên DB chung hiện không đăng nhập được bằng `Vh@12345` (khả năng bị đổi mật khẩu hoặc khóa trong đợt test trước đó); đã dùng `vol2@vh.com` (`VOLUNTEER`) để xác minh toàn bộ ca phân quyền.
- Chiến dịch mẫu `id=5` trên DB chung hiện đang ở trạng thái công khai (đã được duyệt trong đợt test trước) nên `/campaigns/finance?id=5` trả `200`; đã xác minh bổ sung ca 404 với `id=9999` và `id=abc`.
