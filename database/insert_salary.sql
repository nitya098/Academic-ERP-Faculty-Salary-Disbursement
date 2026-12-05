-- =============================================================================
-- ESD Mini Project - Problem Statement 6.4: Faculty Disburse Salary
-- File: insert_salary.sql
-- Purpose: Seed realistic sample data for Departments, Employees (Accounts
--          Admin + Faculty Normal Users), and historical salary disbursements.
--
-- Note: Update the ADMIN and USER emails below (or set APP_ADMIN_EMAIL and
--       APP_NORMAL_USER_EMAIL environment variables) to match the two separate
--       Google accounts used during OAuth login and demo.
-- =============================================================================

USE academic_erp_salary;

-- Clear existing data in reverse FK order for idempotent re-seeding
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE employee_salary;
TRUNCATE TABLE employees;
TRUNCATE TABLE departments;
SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- 1. Seed Departments
-- -----------------------------------------------------------------------------
INSERT INTO departments (department_id, name, capacity) VALUES
    (1, 'Accounts', 15),
    (2, 'Computer Science', 40),
    (3, 'Electronics & Communication', 35),
    (4, 'Data Science', 25);

-- -----------------------------------------------------------------------------
-- 2. Seed Employees
--    - Employee 1: Accounts Department ADMIN (logs in with Admin Google account)
--    - Employee 2: Faculty USER (logs in with Normal User Google account)
--    - Employees 3..7: Additional Faculty & Accounts Staff for batch disbursement
-- -----------------------------------------------------------------------------
INSERT INTO employees (employee_id, first_name, last_name, email, title, photograph_path, base_salary, role, is_active, department_id) VALUES
    (1, 'Nitya', 'Shree', 'nityashree.rns@gmail.com', 'Accounts Officer', '/avatars/accounts-admin.png', 95000.00, 'ADMIN', TRUE, 1),
    (2, 'Asha', 'Rao', 'nityashree2243@gmail.com', 'Associate Professor', '/avatars/asha-rao.png', 135000.00, 'USER', TRUE, 2),
    (3, 'Vikram', 'Deshmukh', 'vikram.deshmukh@iiitb.ac.in', 'Professor', '/avatars/vikram.png', 175000.00, 'USER', TRUE, 2),
    (4, 'Meera', 'Nair', 'meera.nair@iiitb.ac.in', 'Assistant Professor', '/avatars/meera.png', 110000.00, 'USER', TRUE, 3),
    (5, 'Rohan', 'Kulkarni', 'rohan.kulkarni@iiitb.ac.in', 'Professor', '/avatars/rohan.png', 168000.00, 'USER', TRUE, 4),
    (6, 'Priya', 'Menon', 'priya.menon@iiitb.ac.in', 'Assistant Professor', '/avatars/priya.png', 108000.00, 'USER', TRUE, 4),
    (7, 'Siddharth', 'Iyer', 'siddharth.iyer@iiitb.ac.in', 'Visiting Professor', '/avatars/siddharth.png', 90000.00, 'USER', FALSE, 3);

-- -----------------------------------------------------------------------------
-- 3. Seed Historical Salary Disbursements (Oct & Nov 2026)
--    Note: Nov 2026 has one faculty (Meera Nair) NOT yet paid, and Dec 2026
--    is open for single/batch disbursement demos.
-- -----------------------------------------------------------------------------
INSERT INTO employee_salary (employee_id, disbursed_by, payment_date, pay_month, amount, description) VALUES
    (2, 1, '2026-10-31', '2026-10', 135000.00, 'Monthly Salary - October 2026'),
    (3, 1, '2026-10-31', '2026-10', 175000.00, 'Monthly Salary - October 2026'),
    (4, 1, '2026-10-31', '2026-10', 110000.00, 'Monthly Salary - October 2026'),
    (5, 1, '2026-10-31', '2026-10', 168000.00, 'Monthly Salary - October 2026'),
    (6, 1, '2026-10-31', '2026-10', 108000.00, 'Monthly Salary - October 2026'),
    (2, 1, '2026-11-30', '2026-11', 135000.00, 'Monthly Salary - November 2026'),
    (3, 1, '2026-11-30', '2026-11', 175000.00, 'Monthly Salary - November 2026'),
    (5, 1, '2026-11-30', '2026-11', 173000.00, 'Monthly Salary - November 2026 (incl. research allowance)');
