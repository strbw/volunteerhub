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
