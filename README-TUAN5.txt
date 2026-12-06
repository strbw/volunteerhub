VOLUNTEERHUB - PHẦN C ĐẾN HẾT TUẦN 5
Ngày hoàn thiện: 06/12/2026

1. Chức năng
- Gửi thông tin quyên góp vào chiến dịch APPROVED/ONGOING: số tiền, lời nhắn,
  tùy chọn ẩn tên công khai và ảnh chuyển khoản không bắt buộc.
- Người dùng xem lịch sử của mình; ADMIN xem toàn bộ; ORG chỉ xem chiến dịch
  thuộc tổ chức mình. Có lọc chiến dịch và trạng thái trên trang quản lý.
- ADMIN/ORG chủ chiến dịch xác nhận hoặc từ chối quyên góp đang chờ.
  Không cho xử lý lần hai, kể cả hai yêu cầu đến đồng thời.
- Thêm, xem, sửa, xóa và lọc khoản chi theo chiến dịch. Bắt buộc có chứng từ
  khi tạo. Khi sửa, có thể giữ ảnh cũ hoặc thay ảnh mới.
- Ghi nhật ký tạo/duyệt quyên góp và tạo/sửa/xóa khoản chi trong cùng giao dịch.

2. Chạy trong Eclipse
- Chọn project volunteerhub rồi F5 để nhận các file mới.
- Dùng JDK 21 và Tomcat 9 như cấu hình hiện tại của dự án.
- Run As > Run on Server. Nếu Tomcat đang chạy, Publish hoặc khởi động lại.
- Đăng nhập, chọn menu Quyên góp hoặc Trang của tôi.
- Trong Trang của tôi, ADMIN/ORG có nút Quản lý quyên góp và Quản lý khoản chi.
- Các URL (thêm sau context /volunteerhub):
  /account/donations         gửi và xem quyên góp của mình
  /admin/donations           quản trị viên xem/duyệt quyên góp
  /org/donations             tổ chức xem/duyệt quyên góp của mình
  /admin/expenses            quản trị viên quản lý khoản chi
  /org/expenses              tổ chức quản lý khoản chi của mình

3. Database và chứng từ
- Dùng các bảng donations, expenses, campaigns, organizations, users,
  audit_logs đã có trong schema của A. Không cần migration cho phần này.
- Không chạy lại schema.sql/seed.sql trên TiDB của nhóm.
- Giữ volunteerhub.properties ở thư mục người dùng như trước; không đưa lên Git.
- UPLOAD_DIR vẫn là cấu hình chung. Chứng từ mới nằm trong thư mục con
  finance-proofs, ngoài webapp, nên Publish/triển khai WAR không làm mất ảnh.
- Nhận JPG/PNG tối đa 5 MB và 16 triệu điểm ảnh, kiểm tra ảnh thực, sinh tên mới.
- Chủ quyên góp, tổ chức chủ chiến dịch và ADMIN mới được mở chứng từ quyên góp.
  Chứng từ khoản chi chỉ dành cho ADMIN/tổ chức chủ chiến dịch trong giai đoạn này.
- Các ảnh seed/hoadon-*.jpg trong seed.sql chỉ là tên minh họa, không có file ảnh.
  Có thể sửa khoản chi mẫu và tải lên ảnh thật khi cần trình diễn.
- Với database dùng chung nhưng mỗi người chạy web trên máy riêng, ảnh upload
  hiện chỉ nằm trên máy đã nhận file. Muốn cả nhóm mở cùng một ảnh, chạy cùng
  máy chủ ứng dụng hoặc cấu hình UPLOAD_DIR tới kho dùng chung mà các máy truy cập được.
- Đây là ghi nhận và đối soát quyên góp thủ công, chưa tích hợp cổng thanh toán.

4. Kiểm thử
- mvn package: 18 kiểm thử JUnit đạt (bao gồm 8 kiểm thử mới cho M3).
- Đã thử trên Tomcat 9 + JDK 21 và database MySQL/MariaDB riêng trên máy:
  gửi/duyệt quyên góp, từ chối, khoản chi CRUD, ảnh hợp lệ/giả/quá lớn,
  CSRF, quyền giữa hai tổ chức, giữ/thay/xóa ảnh, nhập sai, rollback khi audit
  thất bại và xác nhận đồng thời. Không dùng TiDB chung để thử thay đổi dữ liệu.
- Khi kiểm thử thủ công: dùng ít nhất một ADMIN, hai ORG khác nhau và hai
  VOLUNTEER; kiểm tra cả URL trực tiếp chứ không chỉ các nút trên giao diện.

5. Phạm vi bàn giao
- Hoàn thiện M3 của thành viên C đến hết tuần 5, gồm phần quyên góp tuần 4.
- M2 đăng ký tham gia/duyệt/điểm danh và M1 quản trị người dùng thuộc B/A.
- Trang tài chính công khai, dashboard/biểu đồ và xuất CSV/PDF thuộc tuần 6-7.
- Source và WAR đã cập nhật ở máy; chưa tự commit/push lên GitHub.
