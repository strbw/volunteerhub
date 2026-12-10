-- =====================================================================
-- VolunteerHub - schema.sql  (MySQL 8 / TiDB tương thích)
-- Chỉ chứa CẤU TRÚC + RÀNG BUỘC dữ liệu. KHÔNG có logic nghiệp vụ
-- (không stored procedure, không trigger) -> đúng Mô hình 3.
-- CẢNH BÁO: file này DROP bảng cũ rồi tạo lại. Chỉ chạy khi dev.
-- Nếu nhà cung cấp không cho CREATE DATABASE: xóa 2 dòng đầu và
-- dùng database mặc định của họ (sửa DB_NAME cho khớp).
-- =====================================================================
CREATE DATABASE IF NOT EXISTS volunteerhub CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE volunteerhub;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS audit_logs;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS expenses;
DROP TABLE IF EXISTS donations;
DROP TABLE IF EXISTS registrations;
DROP TABLE IF EXISTS campaigns;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS organizations;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. users ------------------------------------------------------------
CREATE TABLE users (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  email          VARCHAR(150) NOT NULL,
  password_hash  VARCHAR(100) NOT NULL,
  full_name      VARCHAR(100) NOT NULL,
  phone          VARCHAR(20)  NULL,
  role           VARCHAR(20)  NOT NULL,
  status         VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
  avatar         VARCHAR(255) NULL,
  failed_login   INT          NOT NULL DEFAULT 0,
  locked_until   DATETIME     NULL,
  reset_token    VARCHAR(100) NULL,
  reset_expires  DATETIME     NULL,
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_users_email (email),
  CONSTRAINT ck_users_role   CHECK (role   IN ('ADMIN','ORG','VOLUNTEER')),
  CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE','LOCKED','PENDING'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. organizations ----------------------------------------------------
CREATE TABLE organizations (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  user_id      BIGINT       NOT NULL,
  org_name     VARCHAR(150) NOT NULL,
  description  TEXT         NULL,
  address      VARCHAR(255) NULL,
  license_file VARCHAR(255) NULL,
  verified     TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uq_org_user (user_id),
  CONSTRAINT fk_org_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. categories -------------------------------------------------------
CREATE TABLE categories (
  id   BIGINT       NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_category_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. campaigns --------------------------------------------------------
CREATE TABLE campaigns (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  org_id        BIGINT        NOT NULL,
  category_id   BIGINT        NOT NULL,
  title         VARCHAR(200)  NOT NULL,
  description   TEXT          NULL,
  banner        VARCHAR(255)  NULL,
  location      VARCHAR(255)  NOT NULL,
  start_date    DATETIME      NOT NULL,
  end_date      DATETIME      NOT NULL,
  quota         INT           NOT NULL,
  goal_amount   DECIMAL(15,0) NOT NULL DEFAULT 0,
  status        VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
  reject_reason VARCHAR(500)  NULL,
  created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_campaign_status_start (status, start_date),
  KEY idx_campaign_org (org_id),
  KEY idx_campaign_category (category_id),
  CONSTRAINT fk_campaign_org      FOREIGN KEY (org_id)      REFERENCES organizations(id),
  CONSTRAINT fk_campaign_category FOREIGN KEY (category_id) REFERENCES categories(id),
  CONSTRAINT ck_campaign_quota  CHECK (quota > 0),
  CONSTRAINT ck_campaign_goal   CHECK (goal_amount >= 0),
  CONSTRAINT ck_campaign_dates  CHECK (end_date >= start_date),
  CONSTRAINT ck_campaign_status CHECK (status IN
    ('DRAFT','PENDING','APPROVED','ONGOING','COMPLETED','REJECTED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. registrations ----------------------------------------------------
CREATE TABLE registrations (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  campaign_id BIGINT       NOT NULL,
  user_id     BIGINT       NOT NULL,
  status      VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
  attended    TINYINT(1)   NOT NULL DEFAULT 0,
  note        VARCHAR(500) NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_reg_campaign_user (campaign_id, user_id),
  KEY idx_reg_user (user_id),
  CONSTRAINT fk_reg_campaign FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE CASCADE,
  CONSTRAINT fk_reg_user     FOREIGN KEY (user_id)     REFERENCES users(id)     ON DELETE CASCADE,
  CONSTRAINT ck_reg_status CHECK (status IN ('PENDING','APPROVED','REJECTED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. donations --------------------------------------------------------
CREATE TABLE donations (
  id           BIGINT        NOT NULL AUTO_INCREMENT,
  campaign_id  BIGINT        NOT NULL,
  user_id      BIGINT        NULL,
  donor_name   VARCHAR(100)  NOT NULL,
  amount       DECIMAL(15,0) NOT NULL,
  message      VARCHAR(500)  NULL,
  is_anonymous TINYINT(1)    NOT NULL DEFAULT 0,
  proof_image  VARCHAR(255)  NULL,
  status       VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  confirmed_at DATETIME      NULL,
  PRIMARY KEY (id),
  KEY idx_donation_campaign_status (campaign_id, status),
  KEY idx_donation_user (user_id),
  CONSTRAINT fk_donation_campaign FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE CASCADE,
  CONSTRAINT fk_donation_user     FOREIGN KEY (user_id)     REFERENCES users(id)     ON DELETE SET NULL,
  CONSTRAINT ck_donation_amount CHECK (amount > 0),
  CONSTRAINT ck_donation_status CHECK (status IN ('PENDING','CONFIRMED','REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. expenses ---------------------------------------------------------
CREATE TABLE expenses (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  campaign_id BIGINT        NOT NULL,
  title       VARCHAR(200)  NOT NULL,
  amount      DECIMAL(15,0) NOT NULL,
  spent_date  DATE          NOT NULL,
  proof_image VARCHAR(255)  NOT NULL,
  created_by  BIGINT        NOT NULL,
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_expense_campaign (campaign_id),
  KEY idx_expense_creator (created_by),
  CONSTRAINT fk_expense_campaign FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE CASCADE,
  CONSTRAINT fk_expense_creator  FOREIGN KEY (created_by)  REFERENCES users(id),
  CONSTRAINT ck_expense_amount CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. notifications ----------------------------------------------------
CREATE TABLE notifications (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  user_id    BIGINT       NOT NULL,
  content    VARCHAR(500) NOT NULL,
  link       VARCHAR(255) NULL,
  is_read    TINYINT(1)   NOT NULL DEFAULT 0,
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_notification_user_read (user_id, is_read),
  CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. audit_logs (không FK để giữ log kể cả khi xóa user) ----------------
CREATE TABLE audit_logs (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  user_id     BIGINT       NULL,
  action      VARCHAR(50)  NOT NULL,
  target_type VARCHAR(50)  NULL,
  target_id   BIGINT       NULL,
  detail      VARCHAR(500) NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_audit_user (user_id),
  KEY idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
