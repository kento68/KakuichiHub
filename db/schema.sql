-- WorkHub専用DBを新規構築する。既存DBを削除しない。MySQL 8.0.16以降。
CREATE DATABASE IF NOT EXISTS kakuichi_hub CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE kakuichi_hub;
CREATE TABLE categories (
 id INT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(50) NOT NULL UNIQUE,
 display_order INT NOT NULL DEFAULT 0 CHECK(display_order>=0)
) ENGINE=InnoDB;
CREATE TABLE applications (
 id INT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(100) NOT NULL,
 description VARCHAR(2000) NOT NULL, category_id INT NOT NULL,
 launch_url VARCHAR(2000) NOT NULL, version VARCHAR(30) NOT NULL,
 department VARCHAR(100) NOT NULL DEFAULT '', developer VARCHAR(100) NOT NULL DEFAULT '',
 usage_text VARCHAR(2000) NOT NULL DEFAULT '', color VARCHAR(10) NOT NULL DEFAULT 'blue',
 published BOOLEAN NOT NULL DEFAULT FALSE, display_order INT NOT NULL DEFAULT 0 CHECK(display_order>=0),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE RESTRICT,
 INDEX idx_app_public_order(published,display_order,id), INDEX idx_app_category(category_id,published)
) ENGINE=InnoDB;
CREATE TABLE administrators (
 id INT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(50) CHARACTER SET ascii COLLATE ascii_bin NOT NULL UNIQUE,
 display_name VARCHAR(100) NOT NULL, password_hash VARCHAR(255) NOT NULL,
 failed_attempts INT NOT NULL DEFAULT 0, locked_until DATETIME NULL
) ENGINE=InnoDB;
CREATE TABLE app_versions (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, application_id INT NOT NULL, version VARCHAR(30) NOT NULL,
 changes VARCHAR(2000) NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(application_id) REFERENCES applications(id) ON DELETE CASCADE,
 INDEX idx_version_app(application_id,id)
) ENGINE=InnoDB;
CREATE TABLE announcements (
 id INT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(150) NOT NULL, body VARCHAR(3000) NOT NULL,
 publish_date DATE NOT NULL, published BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_announcement_public(published,publish_date)
) ENGINE=InnoDB;
-- 画像は検証後のPNGだけを格納する。ユーザー指定ファイル名や保存パスを使用しない。
CREATE TABLE application_images (
 id INT PRIMARY KEY AUTO_INCREMENT, application_id INT NOT NULL, kind ENUM('icon','screenshot') NOT NULL,
 content MEDIUMBLOB NOT NULL,
 FOREIGN KEY(application_id) REFERENCES applications(id) ON DELETE CASCADE,
 INDEX idx_image_app(application_id,kind)
) ENGINE=InnoDB;
CREATE TABLE launch_logs (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, application_id INT NOT NULL,
 launched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(application_id) REFERENCES applications(id) ON DELETE CASCADE,
 INDEX idx_launch_app_time(application_id,launched_at)
) ENGINE=InnoDB;
