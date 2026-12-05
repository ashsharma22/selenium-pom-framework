-- =====================================================================
-- create-user.sql
-- Run ONCE as root (MySQL Workbench, root connection).
-- Creates one schema per environment and a least-privilege user.
-- Replace CHANGE_ME in the editor before running – never commit a real password.
-- =====================================================================

-- 1. One schema per environment (same tables, different data)
CREATE DATABASE IF NOT EXISTS qa_dev  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS qa_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS qa_uat  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- 2. The framework's own user (never root)
CREATE USER IF NOT EXISTS 'qa_user'@'localhost' IDENTIFIED BY 'CHANGE_ME';

-- 3. Least privilege: read + write data on dev and test, read-only on uat
GRANT SELECT, INSERT, UPDATE, DELETE ON qa_dev.*  TO 'qa_user'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON qa_test.* TO 'qa_user'@'localhost';
GRANT SELECT                         ON qa_uat.*  TO 'qa_user'@'localhost';

-- 4. Check
SHOW GRANTS FOR 'qa_user'@'localhost';