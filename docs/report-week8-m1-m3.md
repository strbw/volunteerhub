# Báo cáo hoàn thành Tuần 8 – Test chéo Module M1 & M3 (Bạn 1)

- **Nhánh Git:** `feature/week8-test-m1-m3` (tách từ `develop` mới nhất `375c6a6`, chờ Team Lead review trước khi gộp vào `develop`)
- **Phạm vi phụ trách:** **Bạn 1 – Test chéo M1 (Tài khoản & Phân quyền) & M3 (Quyên góp & Tài chính công khai)** theo hướng dẫn Tuần 8.
- **Tác động lên code production / cấu hình / DB:** **0 thay đổi** (`pom.xml`, `database/`, toàn bộ `src/main/*` được giữ nguyên 100%, không thêm dependency mới, không thay đổi dữ liệu mẫu trên TiDB Cloud).

---

## 1. Danh sách sản phẩm nộp trong nhánh `feature/week8-test-m1-m3`

### A. 4 bộ Unit Test JUnit 5 mới bổ sung cho M1 & M3 (18 test method mới)
Không cần thêm Mockito vào `pom.xml`; sử dụng fake DAO in-memory và `java.lang.reflect.Proxy` (theo đúng gợi ý trong tài liệu Tuần 8):

1. **`src/test/java/com/volunteerhub/service/AuthServiceTest.java`** *(4 test)*
   - Validate đầy đủ đăng ký (email, họ tên 2–100, SĐT, mật khẩu mạnh, khớp xác nhận, chặn tự đăng ký `ADMIN`, tên tổ chức `ORG`, trùng email).
   - **Khóa tạm 15 phút khi đăng nhập sai 5 lần liên tiếp** và chặn đăng nhập kể cả khi nhập đúng mật khẩu trong thời gian khóa.
   - Tự mở khóa và reset bộ đếm sau khi hết hạn `locked_until`.
   - Chặn tài khoản `LOCKED`, `PENDING`, email không tồn tại và `password == null`.
2. **`src/test/java/com/volunteerhub/service/AccountAndAdminUserServiceTest.java`** *(5 test)*
   - `AccountService.updateProfile`: trim họ tên, SĐT rỗng → `null`, chặn tên quá ngắn/dài và SĐT sai.
   - `AccountService.changePassword`: chặn sai MK cũ, MK mới yếu, không khớp xác nhận, trùng MK cũ.
   - `AccountService.validateResetToken`: xác minh token hợp lệ, rỗng, sai, đã hết hạn.
   - `AccountService.requestPasswordReset`: chống dò email (im lặng với email không tồn tại / `LOCKED` / `PENDING`).
   - `AdminUserService`: kiểm tra `SecurityException` với vai trò không phải `ADMIN`, chặn tự khóa mình, chặn tác động Admin khác, chặn sai chuyển trạng thái và `action` lạ.
3. **`src/test/java/com/volunteerhub/util/FileUtilAndValidationEdgeTest.java`** *(4 test)*
   - `FileUtil.saveImage` (test trên `@TempDir`): lưu đúng JPG/PNG theo magic bytes, xóa sạch sau test; chặn file rỗng, vượt 2MB, file text/HTML giả ảnh, thư mục lạ.
   - `FileUtil.resolve`: chặn path traversal (`../../volunteerhub.properties`), chặn truy cập thư mục riêng tư `finance-proofs/`.
   - `ValidationUtil`: biên mật khẩu 7/8/72/73 ký tự, email > 150 ký tự, payload SQLi `' OR '1'='1`, SĐT có khoảng trắng.
4. **`src/test/java/com/volunteerhub/service/FinanceServiceAndRulesTest.java`** *(5 test)*
   - `FinanceRules.assertNotLocked` (dùng `Proxy` JDBC `Connection`): chặn chiến dịch `COMPLETED` và không tồn tại, cho phép `ONGOING`.
   - `FinanceRules.assertCanSpend` (dùng `Proxy` JDBC `Connection`): cho phép chi bằng đúng tổng thu `5.000.000đ`, **chặn chi vượt 1 đồng (`5.000.001đ`)**, chặn chi trên chiến dịch `COMPLETED`.
   - `FinanceService`: kiểm tra đầy đủ guard phân quyền (`SecurityException`) cho `requireManager`, `donations`, `decide`, `expenses`, `deleteExpense`, `proof` và validate đầu vào `donate` / `saveExpense` (tên khách rỗng/>100, số tiền ≤0, lời nhắn >500, ngày chi tương lai, chứng từ giả ảnh).
   - `ProofStorage`: chặn PDF/file rỗng/subdir sai (`avatars`), xử lý `null` an toàn.

### B. Tài liệu kiểm thử & báo cáo
5. **`docs/test-cases.md`** — Bảng 45 test case chi tiết cho M1 (`M1-01` → `M1-25`) & M3 (`M3-01` → `M3-20`) phủ đủ 5 loại (Đúng / Sai / Biên / Sai quyền / Rỗng), bảng rà soát **8/8 hạng mục bảo mật**, và nhật ký lỗi phát hiện.
6. **`docs/report-week8-m1-m3.md`** — Báo cáo tổng hợp để Team Lead & công cụ review tự động kiểm tra nhanh.

---

## 2. Kết quả chạy kiểm thử & rà soát bảo mật

| Hạng mục | Kết quả | Chi tiết |
| :--- | :---: | :--- |
| Biên dịch chuẩn Java 21 (`--release 21`) | **Đạt** | 86 file main + 17 file test (0 lỗi) |
| Unit Test M1 & M3 (10 file test) | **44 / 44 PASS** | 18 test mới + 26 test sẵn có (0 lỗi) |
| Kiểm thử live trên Apache Tomcat 9.0.124 + TiDB Cloud | **Đạt 100%** | `/health?db=1` (`DB OK`), kiểm tra trực tiếp 8/8 hạng mục bảo mật |
| Phân quyền & IDOR (`vol2`, `org2`) | **PASS** | Trả **HTTP 403** cho toàn bộ route vượt quyền & chiến dịch/chứng từ của tổ chức khác |
| CSRF / SQLi / XSS | **PASS** | Thiếu/sai `_csrf` → **403**; SQLi không lỗi SQL/không lọt đăng nhập; XSS được escape bằng `<c:out>` |
| Upload file & Path Traversal | **PASS** | File giả `.txt->.jpg` bị chặn (`400`/`302`), file >2MB/>5MB bị chặn (`400`/`413`/`302`), `/files/../../...` trả **404/400** |
| Console Tomcat | **0 `SEVERE`** | Không có exception hay stack trace bị lộ ra trình duyệt |

---

## 3. Lỗi phát hiện trên `develop` cần nhóm lưu ý (Bug Log)
- **`BUG-W8-01` (Module M2 – ngoài phạm vi sửa của nhánh M1–M3):** Khi chạy toàn bộ 13 file test sẵn có trên `develop`, **`RegistrationRulesTest.openStatuses()` bị FAIL** với `NullPointerException` tại `RegistrationRules.java:11` (`List.of("APPROVED", "ONGOING").contains(null)`).
  - **Đề xuất fix (1 dòng cho Bạn 2 / Team Lead):** Đổi `return OPEN.contains(campaignStatus);` thành `return campaignStatus != null && OPEN.contains(campaignStatus);`.
  - Nhánh `feature/week8-test-m1-m3` **cố ý không sửa** file này để giữ nguyên ranh giới phân công và tránh xung đột với nhánh `feature/week8-test-m2-m4` của Bạn 2.

---

## 4. Lưu ý cho Team Lead khi review & merge vào `develop`
1. **Không xung đột với Bạn 2 về mã nguồn:** Toàn bộ 4 file test mới đều có tên riêng cho M1 & M3; không chỉnh sửa bất kỳ file Java/JSP/XML nào sẵn có trên `develop`.
2. **Điểm cần lưu ý duy nhất khi merge cả 2 nhánh Tuần 8:** File `docs/test-cases.md` sẽ cần gộp nối thêm phần M2 & M4 của Bạn 2 vào phía dưới phần M1 & M3 hiện có.
3. **Cách chạy kiểm chứng nhanh:**
   ```bash
   git fetch origin
   git checkout feature/week8-test-m1-m3
   mvn test -Dtest=AuthServiceTest,AccountAndAdminUserServiceTest,FileUtilAndValidationEdgeTest,FinanceServiceAndRulesTest,PasswordUtilTest,TokenUtilTest,ValidationUtilTest,DonationSummaryTest,FinancePermissionTest,FinanceRulesTest,FinanceValidationTest,ProofStorageTest,AuditDAOTest
   ```
   *(Lưu ý: nếu chạy `mvn test` toàn bộ trước khi fix `BUG-W8-01`, riêng `RegistrationRulesTest.openStatuses` sẽ báo NPE từ code sẵn có của `develop`.)*
