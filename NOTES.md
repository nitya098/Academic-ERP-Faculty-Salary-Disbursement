# Project Implementation Notes & Viva Guide (Problem Statement 6.4)

This document summarizes everything implemented for **CSE 513-B ESD Mini Project — Problem Statement 6.4 (Faculty Disburse Salary)** and serves as your complete guide for **Deliverable #3 (Individual Demo & Viva Voce)**.

---

## 1. What Was Built & Design Decisions

### 1.1 Scope & Slice Alignment (Academic ERP 6.4)
From the overall **Academic-ERP** schema, Problem Statement **6.4** touches exactly three domain entities:
1. **`Departments`** (`department_id`, `name`, `capacity`)
2. **`Employees`** (`employee_id`, `first_name`, `last_name`, `email`, `title`, `photograph_path`, `department_id`, plus `base_salary`, `role`, `is_active` for 6.4 + RBAC)
3. **`Employee_Salary`** (`id`, `employee_id`, `disbursed_by`, `payment_date`, `pay_month`, `amount`, `description`, `created_at`, `updated_at`)

Why these exact additions?
- `base_salary`: Required by 6.4 (*"modify salary details"*) so Accounts can update a faculty member's monthly base salary independently of historical disbursement snapshots.
- `role` (`ADMIN` / `USER`) & `is_active`: Required by Deliverable 1c/1d (*Google OAuth with RBAC*) and edge-case validation (preventing inactive/deactivated accounts from logging in or receiving disbursements).
- `pay_month` + `UNIQUE(employee_id, pay_month)`: Prevents accidental double-disbursement for the same faculty in the same month (Deliverable 1e/1f).
- `disbursed_by`: Audit trail linking each disbursement to the Accounts officer who processed it.

### 1.2 Authentication & RBAC Architecture
1. **Frontend (Google Identity Services):** Loads `https://accounts.google.com/gsi/client`, displays the Google Sign-In button, and obtains a signed **Google ID token (JWT)** via popup (`postMessage`, no client secret in the browser).
2. **Backend (`GoogleTokenVerifier`):** Uses Spring Security's `NimbusJwtDecoder` against Google's JWK Set (`https://www.googleapis.com/oauth2/v3/certs`) to verify:
   - RS256 cryptographic signature
   - Token expiration (`exp`)
   - Issuer (`https://accounts.google.com` or `accounts.google.com`)
   - Audience (`aud` matches `app.google.client-id`)
   - `email_verified == true`
3. **Authorization (`AuthService` + `SecurityConfig` + `CurrentEmployeeResolver`):**
   - Looks up the verified email in `employees`. Unregistered or inactive accounts receive **403 Forbidden** (not auto-created as arbitrary admins).
   - Issues an HS256 application JWT (`JwtService`) containing `sub` (email), `role` (`ADMIN` or `USER`), `department`, `employeeId`, and a random UUID `jti` (revoked on logout via `TokenDenylist`).
   - **Defense in depth:** `/api/admin/**` requires BOTH Spring Security `ROLE_ADMIN` (in `SecurityConfig`) AND `department.name == "Accounts"` (verified in `CurrentEmployeeResolver.requireAccountsAdmin()`).

### 1.3 Centralized Error Handling (`GlobalExceptionHandler`)
Every expected error returns a consistent `ApiError` JSON payload (`timestamp`, `status`, `error`, `code`, `message`, `path`, `fieldErrors`) and never leaks a 500 stack trace:
- `MethodArgumentNotValidException` → `400 VALIDATION_FAILED` (with `fieldErrors`)
- `HttpMessageNotReadableException` → `400 MALFORMED_REQUEST`
- `MethodArgumentTypeMismatchException` → `400 TYPE_MISMATCH`
- `BusinessValidationException` → `400 BUSINESS_RULE_VIOLATION`
- `InvalidGoogleTokenException` → `401 INVALID_GOOGLE_TOKEN`
- `ForbiddenAccessException` / `AccessDeniedException` → `403 FORBIDDEN`
- `ResourceNotFoundException` → `404 RESOURCE_NOT_FOUND`
- `DuplicateDisbursementException` / `DataIntegrityViolationException` → `409 DUPLICATE_DISBURSEMENT` / `DATA_CONFLICT`

---

## 2. Deliverable #3: Individual Demo Script

### 3a. Normal Flow (Happy Path)
1. Sign in on `http://localhost:5173` using the **Accounts Admin Google account** (`ADMIN`, `Accounts` department).
2. Lands on `/admin` (**Accounts Console**):
   - Filter or search faculty, select target `Pay Month` (e.g., `2026-12`).
   - Click **Modify Salary** on a faculty row (e.g., Dr. Asha Rao), update `Base Salary` and `Title`, save → table updates immediately (`PUT /api/admin/faculty/{id}/salary`).
   - Click **Disburse** on a single faculty row → `201 Created`, status badge changes from `Pending` to `Paid`.
   - Select multiple unpaid faculty rows via checkboxes, optionally enter a custom override amount (e.g. research bonus), verify live **Selected Batch Total**, and click **Disburse Selected** → `201 Created` batch transaction.
   - Switch to **Disbursement Ledger** tab, click **Edit** on a record to modify its amount/date/description (`PUT /api/admin/disbursements/{id}`).

### 3b. Exception Flows (Error Handling — No 500s)
1. **Duplicate Disbursement (409 Conflict):** Try disbursing again for an already `Paid` faculty in `2026-12` (or a batch containing one `Paid` and one `Pending` faculty) → Backend rolls back atomically and UI displays `HTTP 409 (DUPLICATE_DISBURSEMENT)` naming the already-paid faculty.
2. **Inactive Faculty Disbursement (400 Bad Request):** Select the inactive faculty member (e.g., Siddharth Iyer) and click **Disburse** → Backend rejects with `HTTP 400 (BUSINESS_RULE_VIOLATION)`.
3. **Invalid Input Validation (400 Bad Request):** In **Modify Salary**, submit a negative/zero amount or blank title → Form validation / backend Bean Validation returns `400` with `fieldErrors`.
4. **Unauthorized / Unregistered Google Account (403 Forbidden):** Sign in with a Gmail address not in `employees` → Backend rejects with `HTTP 403` and displays the error banner on `/login`.
5. **RBAC Enforcement (403 Forbidden):** Sign in with the **Normal User** Gmail account → user is routed to `/my-salary`. Manually navigate to `http://localhost:5173/admin` → `403 — Access Restricted` screen; calling `/api/admin/faculty` directly with the user's JWT returns `403`.
6. **Token Revocation on Logout (401 Unauthorized):** Click **Sign Out** (`POST /api/auth/logout`) → JWT `jti` is added to `TokenDenylist`; any replay of the old JWT receives `401`.

### 3c. Google OAuth with Admin & Normal User Roles
- Demonstrate logging in with **Gmail Account #1** (`ADMIN` / Accounts) → full Accounts Console.
- Sign out, then log in with **Gmail Account #2** (`USER` / Faculty) → **My Salary & Disbursements** showing the newly disbursed salary from step 3a.

---

## 3. Deliverable 3d: Impact Map — All Places to Change to Add / Modify Features

If the viva examiner asks *"Where in the codebase do you need to make changes to introduce or modify a feature?"*, use this exact checklist:

### Example A: Add a New Field to Salary Disbursement (e.g., `tax_deducted` or `payment_mode`)
1. **Database Scripts (`database/`):**
   - `create_salary.sql` (and `alter_salary.sql` if constraint/index needed) → add column `tax_deducted DECIMAL(12,2) NOT NULL DEFAULT 0.00` + `CHECK` constraint.
   - `insert_salary.sql` → include sample values in `INSERT`.
2. **Backend JPA Entity (`backend/.../entity/EmployeeSalary.java`):**
   - Add `@Column(name = "tax_deducted", nullable = false, precision = 12, scale = 2) private BigDecimal taxDeducted;` + getter/setter.
3. **Backend DTOs (`backend/.../dto/`):**
   - `DisburseSalaryRequest.java` / `UpdateDisbursementRequest.java` (input field + `@DecimalMin` validation).
   - `DisbursementResponse.java` (output field).
4. **Backend Service (`backend/.../service/FacultySalaryService.java`):**
   - Populate `taxDeducted` inside `disburseSalaries(...)`, `updateDisbursement(...)`, and `toDisbursementResponse(...)`.
5. **Frontend (`frontend/src/`):**
   - `pages/AdminDashboardPage.jsx` (disbursement form input & ledger table column).
   - `components/EditDisbursementModal.jsx` (edit input).
   - `pages/MySalaryPage.jsx` (display column in faculty history).
6. **Tests & Docs:**
   - `SalaryDisbursementIntegrationTest.java` and `docs/Deliverable2_Database_Design.pdf`.

### Example B: Allow an Additional Department or New Role (e.g., `FINANCE_REVIEWER`)
1. **Database:** Update `chk_employees_role` in `database/create_salary.sql` and seed user in `insert_salary.sql`.
2. **Backend Enum:** `entity/Role.java` → add enum value.
3. **Backend Security & Resolver:** `config/SecurityConfig.java` (route `requestMatchers`), `service/CurrentEmployeeResolver.java` (role/department authorization rules).
4. **Frontend Routing & UI:** `auth/ProtectedRoute.jsx`, `App.jsx`, `components/Layout.jsx`, and `pages/LoginPage.jsx` post-login redirect.

### Example C: Change Business Rule (e.g., Allow Bonus Disbursements in the Same Month)
1. **Database:** Drop or modify `uk_salary_employee_pay_month` in `database/alter_salary.sql` (e.g. include `disbursement_type`).
2. **Backend Entity & Service:** Remove/update `@UniqueConstraint` in `EmployeeSalary.java` and duplicate check in `FacultySalaryService.disburseSalaries(...)`.
3. **Tests:** Update `SalaryDisbursementIntegrationTest.java` conflict test.

---

## 4. Verification Log
- **MySQL 8:** Executed `create_salary.sql`, `alter_salary.sql`, and `insert_salary.sql` cleanly against `academic_erp_salary`.
- **Backend Tests (`mvnw.cmd test`):** 7/7 tests passed (`SalaryDisbursementIntegrationTest` + `GoogleTokenVerifierTest`).
- **Frontend Tests & Build (`npm test && npm run build`):** All Vitest tests & Vite production bundle verified.
