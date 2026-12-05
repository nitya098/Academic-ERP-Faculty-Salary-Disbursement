-- =============================================================================
-- ESD Mini Project - Problem Statement 6.4: Faculty Disburse Salary
-- File: create_salary.sql
-- Purpose: Create database and base tables with primary keys, NOT NULL,
--          UNIQUE, and CHECK constraints. Foreign key constraints are defined
--          separately in alter_salary.sql as per class DB design best practices.
-- =============================================================================

CREATE DATABASE IF NOT EXISTS academic_erp_salary
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE academic_erp_salary;

-- -----------------------------------------------------------------------------
-- 1. Departments Table (from Academic-ERP: Departments)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS departments (
    department_id BIGINT AUTO_INCREMENT,
    name          VARCHAR(100) NOT NULL,
    capacity      INT NOT NULL,

    CONSTRAINT pk_departments PRIMARY KEY (department_id),
    CONSTRAINT uk_departments_name UNIQUE (name),
    CONSTRAINT chk_departments_capacity CHECK (capacity > 0)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 2. Employees Table (from Academic-ERP: Employees + RBAC role & base_salary)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS employees (
    employee_id     BIGINT AUTO_INCREMENT,
    first_name      VARCHAR(100) NOT NULL,
    last_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL,
    title           VARCHAR(100) NOT NULL,
    photograph_path VARCHAR(255) NULL,
    base_salary     DECIMAL(12, 2) NOT NULL,
    role            VARCHAR(20) NOT NULL,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    department_id   BIGINT NOT NULL,

    CONSTRAINT pk_employees PRIMARY KEY (employee_id),
    CONSTRAINT uk_employees_email UNIQUE (email),
    CONSTRAINT chk_employees_base_salary CHECK (base_salary > 0),
    CONSTRAINT chk_employees_role CHECK (role IN ('ADMIN', 'USER'))
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 3. Employee Salary Disbursements Table (from Academic-ERP: Employee_Salary)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS employee_salary (
    id            BIGINT AUTO_INCREMENT,
    employee_id   BIGINT NOT NULL,
    disbursed_by  BIGINT NULL,
    payment_date  DATE NOT NULL,
    pay_month     VARCHAR(7) NOT NULL,
    amount        DECIMAL(12, 2) NOT NULL,
    description   VARCHAR(255) NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_employee_salary PRIMARY KEY (id),
    CONSTRAINT chk_employee_salary_amount CHECK (amount > 0)
) ENGINE=InnoDB;
