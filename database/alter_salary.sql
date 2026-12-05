-- =============================================================================
-- ESD Mini Project - Problem Statement 6.4: Faculty Disburse Salary
-- File: alter_salary.sql
-- Purpose: Add referential integrity (FOREIGN KEY) constraints, composite
--          uniqueness guards, and lookup indexes.
-- =============================================================================

USE academic_erp_salary;

-- -----------------------------------------------------------------------------
-- 1. Employees -> Departments (N:1 association: employee works in department)
-- -----------------------------------------------------------------------------
ALTER TABLE employees
    ADD CONSTRAINT fk_employees_department
        FOREIGN KEY (department_id) REFERENCES departments (department_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT;

-- -----------------------------------------------------------------------------
-- 2. Employee_Salary -> Employees (N:1 association: employee receives salary)
-- -----------------------------------------------------------------------------
ALTER TABLE employee_salary
    ADD CONSTRAINT fk_salary_employee
        FOREIGN KEY (employee_id) REFERENCES employees (employee_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT;

-- -----------------------------------------------------------------------------
-- 3. Employee_Salary -> Employees (N:0..1 association: disbursed_by accounts admin)
-- -----------------------------------------------------------------------------
ALTER TABLE employee_salary
    ADD CONSTRAINT fk_salary_disbursed_by
        FOREIGN KEY (disbursed_by) REFERENCES employees (employee_id)
        ON UPDATE CASCADE
        ON DELETE SET NULL;

-- -----------------------------------------------------------------------------
-- 4. Duplicate-Disbursement Guard: one salary disbursement per employee per month
-- -----------------------------------------------------------------------------
ALTER TABLE employee_salary
    ADD CONSTRAINT uk_salary_employee_pay_month
        UNIQUE (employee_id, pay_month);

-- -----------------------------------------------------------------------------
-- 5. Supporting Indexes for Common Queries
-- -----------------------------------------------------------------------------
CREATE INDEX idx_employees_department ON employees (department_id);
CREATE INDEX idx_salary_pay_month ON employee_salary (pay_month);
CREATE INDEX idx_salary_payment_date ON employee_salary (payment_date);
