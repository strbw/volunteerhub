-- =====================================================================
-- VolunteerHub - seed.sql : dữ liệu mẫu để dev/demo
-- Mật khẩu của MỌI tài khoản mẫu:  Vh@12345   (đã băm BCrypt)
-- Chạy SAU schema.sql. Giờ lưu trong DB là UTC.
-- =====================================================================
USE volunteerhub;

INSERT INTO users (id, email, password_hash, full_name, phone, role, status) VALUES
 (1,'admin@vh.com', '$2a$10$P8IXFQVTIfQWt2PORZI5heYh9GZMoKa51rpFlU1dfWsuwjow5R7vS','Quản trị viên','0900000001','ADMIN','ACTIVE'),
 (2,'org@vh.com',   '$2a$10$P8IXFQVTIfQWt2PORZI5heYh9GZMoKa51rpFlU1dfWsuwjow5R7vS','Nguyễn Văn Tâm','0900000002','ORG','ACTIVE'),
 (3,'org2@vh.com',  '$2a$10$P8IXFQVTIfQWt2PORZI5heYh9GZMoKa51rpFlU1dfWsuwjow5R7vS','Trần Thị Lan','0900000003','ORG','ACTIVE'),
 (4,'vol@vh.com',   '$2a$10$P8IXFQVTIfQWt2PORZI5heYh9GZMoKa51rpFlU1dfWsuwjow5R7vS','Lê Minh Khoa','0900000004','VOLUNTEER','ACTIVE'),
 (5,'vol2@vh.com',  '$2a$10$P8IXFQVTIfQWt2PORZI5heYh9GZMoKa51rpFlU1dfWsuwjow5R7vS','Phạm Thu Hà','0900000005','VOLUNTEER','ACTIVE'),
 (6,'vol3@vh.com',  '$2a$10$P8IXFQVTIfQWt2PORZI5heYh9GZMoKa51rpFlU1dfWsuwjow5R7vS','Võ Quốc Bảo','0900000006','VOLUNTEER','ACTIVE');

INSERT INTO organizations (id, user_id, org_name, description, address, verified) VALUES
 (1,2,'Quỹ Nụ Cười Xanh','Tổ chức hoạt động môi trường và giáo dục vùng cao.','12 Trần Hưng Đạo, Quy Nhơn, Gia Lai',1),
 (2,3,'CLB Trái Tim Hồng','Câu lạc bộ thiện nguyện hỗ trợ y tế và người cao tuổi.','45 Lê Lợi, Quy Nhơn, Gia Lai',1);

INSERT INTO categories (id, name) VALUES
 (1,'Giáo dục'),(2,'Môi trường'),(3,'Y tế'),(4,'Cứu trợ thiên tai'),(5,'Trẻ em'),(6,'Người cao tuổi');

INSERT INTO campaigns (id, org_id, category_id, title, description, location, start_date, end_date, quota, goal_amount, status) VALUES
 (1,1,2,'Dọn rác bãi biển Quy Nhơn','Cùng nhau làm sạch bãi biển và trồng cây xanh ven biển.','Bãi biển Quy Nhơn, Gia Lai',
    DATE_ADD(UTC_TIMESTAMP(), INTERVAL 10 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 10 DAY), 50, 10000000,'APPROVED'),
 (2,1,1,'Mang sách đến vùng cao','Quyên góp sách, đồ dùng học tập cho học sinh vùng cao.','Xã Vĩnh Thạnh, Gia Lai',
    DATE_ADD(UTC_TIMESTAMP(), INTERVAL -2 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 20 DAY), 30, 30000000,'ONGOING'),
 (3,2,3,'Khám bệnh miễn phí cho người cao tuổi','Khám sàng lọc và phát thuốc miễn phí.','Nhà văn hóa phường Ngô Mây',
    DATE_ADD(UTC_TIMESTAMP(), INTERVAL -40 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL -38 DAY), 20, 20000000,'COMPLETED'),
 (4,2,5,'Trung thu cho em','Tổ chức đêm Trung thu và tặng quà cho trẻ em có hoàn cảnh khó khăn.','Mái ấm Hoa Hồng',
    DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY), 25, 15000000,'PENDING'),
 (5,1,4,'Quyên góp áo ấm mùa lũ','Thu gom áo ấm, chăn màn gửi đến vùng lũ.','Quy Nhơn, Gia Lai',
    DATE_ADD(UTC_TIMESTAMP(), INTERVAL 45 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 50 DAY), 40, 5000000,'DRAFT');

INSERT INTO registrations (campaign_id, user_id, status, attended) VALUES
 (1,4,'APPROVED',0),(1,5,'PENDING',0),(2,4,'APPROVED',1),(2,6,'APPROVED',0),(3,5,'APPROVED',1),(3,6,'APPROVED',1);

INSERT INTO donations (campaign_id, user_id, donor_name, amount, message, is_anonymous, status, confirmed_at) VALUES
 (2,4,'Lê Minh Khoa',2000000,'Chúc chuyến đi thuận lợi',0,'CONFIRMED',UTC_TIMESTAMP()),
 (2,NULL,'Mạnh thường quân',5000000,'',1,'CONFIRMED',UTC_TIMESTAMP()),
 (2,5,'Phạm Thu Hà',1000000,'',0,'PENDING',NULL),
 (3,NULL,'Nhà hảo tâm A',10000000,'Ủng hộ khám bệnh',0,'CONFIRMED',UTC_TIMESTAMP()),
 (3,6,'Võ Quốc Bảo',3000000,'',0,'CONFIRMED',UTC_TIMESTAMP());

INSERT INTO expenses (campaign_id, title, amount, spent_date, proof_image, created_by) VALUES
 (3,'Mua thuốc và vật tư y tế',8000000,DATE_SUB(UTC_DATE(), INTERVAL 39 DAY),'seed/hoadon-thuoc.jpg',3),
 (3,'Thuê hội trường và âm thanh',2500000,DATE_SUB(UTC_DATE(), INTERVAL 40 DAY),'seed/hoadon-hoitruong.jpg',3);
