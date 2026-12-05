# Academic ERP — Faculty Disburse Salary (Problem Statement 6.4)

A full-stack Enterprise Software Development (CSE 513-B) mini project implementing **Slice 6.4: Faculty Disburse Salary** from the Academic ERP specification, with **Google OAuth 2.0 / OIDC authentication**, **Role-Based Access Control (`ADMIN` vs `USER`)**, complete **input validation & centralized exception handling**, and **Database Design deliverables**.

---

## Problem Statement (6.4)

> **Faculty Disburse Salary**  
> Allow an employee of accounts department to login and modify salary details, also allow them to disburse the salary of a single faculty or a selection of faculties.

### Key Capabilities Implemented
- **Google OAuth + RBAC (`ADMIN` & `USER`)**:
  - **Accounts Admin (`ROLE_ADMIN`, `Accounts` department):** Views all faculty/employees, filters by department/search/pay month, modifies faculty salary details (`base_salary`, `title`, active status), disburses salary for a **single faculty** or a **selection of faculties** (with optional per-faculty amount overrides), and edits or voids disbursement records in the ledger.
  - **Normal User (`ROLE_USER`, Faculty):** Signs in with a separate Google account and views their own configured salary profile and personal disbursement history. Any attempt to access Accounts Admin endpoints returns **HTTP 403 Forbidden**.
- **Edge-Case & Exception Safety (No HTTP 500s on expected errors):**
  - Duplicate disbursement protection per `(employee_id, pay_month)` → **409 Conflict** with atomic rollback across batch selections.
  - Inactive faculty or self-disbursement attempt → **400 Bad Request** (`BUSINESS_RULE_VIOLATION`).
  - Field validation errors, malformed JSON, invalid path parameter types → **400 Bad Request** with structured `ApiError`.
  - Unregistered or deactivated Google account → **403 Forbidden**.
  - Invalid/expired/revoked JWT or invalid Google ID token → **401 Unauthorized**.
  - Unknown employee or disbursement ID → **404 Not Found**.

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Backend** | Java 17, Spring Boot 3.5.16, Spring Web, Spring Data JPA / Hibernate, Spring Security 6, Spring OAuth2 Resource Server (`NimbusJwtDecoder`), JJWT 0.12.6, Bean Validation, springdoc-openapi |
| **Database** | MySQL 8.0 (`academic_erp_salary` in runtime), H2 in MySQL mode (automated integration tests) |
| **Frontend** | React 19, Vite 6, React Router 7, Lucide React, Google Identity Services (`gsi/client`) |

---

## Project Structure

```text
Anti ESD/
├── database/
│   ├── create_salary.sql                   # Tables, PKs, NOT NULL, UNIQUE, CHECK constraints
│   ├── alter_salary.sql                    # Foreign keys, composite unique guard, indexes
│   └── insert_salary.sql                   # Sample departments, employees, historical disbursements
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/esd/salary/
│       │   ├── config/                     # SecurityConfig, OpenApiConfig, GoogleAccountSeeder
│       │   ├── controller/                 # AuthController, AdminFacultySalaryController, MySalaryController
│       │   ├── dto/                        # Request/Response Java records with Bean Validation
│       │   ├── entity/                     # Department, Employee, EmployeeSalary, Role
│       │   ├── exception/                  # ApiError, GlobalExceptionHandler, domain exceptions
│       │   ├── repository/                 # Spring Data JPA repositories with JOIN FETCH queries
│       │   ├── security/                   # GoogleTokenVerifier, JwtService, TokenDenylist, filters
│       │   └── service/                    # AuthService, FacultySalaryService, CurrentEmployeeResolver
│       └── test/                           # Integration & unit tests (H2 + MockMvc)
├── frontend/
│   ├── vite.config.js                      # Proxies /api -> http://localhost:8080
│   └── src/
│       ├── api/client.js                   # Typed fetch wrapper + ApiClientError
│       ├── auth/                           # AuthContext, GoogleSignInButton, ProtectedRoute
│       ├── components/                     # Layout, ErrorBanner, EditSalaryModal, EditDisbursementModal
│       └── pages/                          # LoginPage, AdminDashboardPage, MySalaryPage
├── docs/
│   ├── Deliverable2_Database_Design.html   # Source HTML for Deliverable #2
│   └── Deliverable2_Database_Design.pdf    # Single PDF deliverable (UML, OR-Mapping, SQL scripts)
├── NOTES.md                                # Detailed viva preparation & change-impact guide (Deliverable 3d)
└── README.md
```

---

## Setup & Running Locally

### 1. Database Setup (MySQL 8)
Run the three SQL scripts in order:
```powershell
Get-Content .\database\create_salary.sql | mysql -u root -p
Get-Content .\database\alter_salary.sql  | mysql -u root -p
Get-Content .\database\insert_salary.sql | mysql -u root -p
```

### 2. Google OAuth 2.0 Setup
1. In [Google Cloud Console](https://console.cloud.google.com/apis/credentials), create or select a project and configure the **OAuth consent screen** (External, Testing mode; add your two Gmail addresses as Test Users).
2. Create an **OAuth Client ID** of type **Web application**:
   - **Authorized JavaScript origins:** `http://localhost:5173`
   - (No client secret or redirect URI is needed for Google Identity Services ID-token popup sign-in.)
3. Copy the Client ID into:
   - `GOOGLE_CLIENT_ID` (backend environment variable)
   - `frontend/.env` as `VITE_GOOGLE_CLIENT_ID=<your-client-id>`
4. Set your two separate Google email addresses:
   - `APP_ADMIN_EMAIL=<your-accounts-admin-gmail>`
   - `APP_NORMAL_USER_EMAIL=<your-faculty-user-gmail>`

### 3. Run the Backend
```powershell
cd backend
$env:DB_PASSWORD="your_mysql_password"
$env:GOOGLE_CLIENT_ID="your-client-id.apps.googleusercontent.com"
$env:APP_ADMIN_EMAIL="admin.gmail@gmail.com"
$env:APP_NORMAL_USER_EMAIL="faculty.gmail@gmail.com"
.\mvnw.cmd spring-boot:run
```
- Backend runs on `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 4. Run the Frontend
```powershell
cd frontend
npm install
npm run dev
```
- Open **exactly** `http://localhost:5173` (required by Google OAuth Authorized JavaScript origins).

### 5. Run Automated Tests
```powershell
# Backend (H2 + MockMvc integration & unit tests)
cd backend
.\mvnw.cmd test

# Frontend (Vitest + React Testing Library)
cd frontend
npm test
```

---

## REST API Summary

| Method & Endpoint | Role | Purpose |
|---|---|---|
| `GET /api/auth/config` | Public | Returns public `googleClientId` configuration |
| `POST /api/auth/google` | Public | Verifies Google ID token, returns app JWT + user profile |
| `POST /api/auth/logout` | Any Authenticated | Revokes JWT `jti` server-side (`204 No Content`) |
| `GET /api/auth/me` | Any Authenticated | Returns current logged-in employee profile |
| `GET /api/my-salary/disbursements` | Any Authenticated | Lists only the logged-in employee's disbursements |
| `GET /api/my-salary/disbursements/{id}` | Any Authenticated | Gets one personal disbursement (`403` if owned by another user) |
| `GET /api/admin/departments` | `ADMIN` (Accounts) | Lists departments |
| `GET /api/admin/faculty` | `ADMIN` (Accounts) | Lists faculty/employees with payment status for `payMonth` |
| `PUT /api/admin/faculty/{employeeId}/salary` | `ADMIN` (Accounts) | Modifies faculty `baseSalary`, `title`, and `active` status |
| `POST /api/admin/disbursements` | `ADMIN` (Accounts) | Disburses salary for a single faculty or batch of faculties |
| `GET /api/admin/disbursements` | `ADMIN` (Accounts) | Lists all salary disbursements with filters |
| `PUT /api/admin/disbursements/{id}` | `ADMIN` (Accounts) | Modifies an existing disbursement (`amount`, `paymentDate`, `description`) |
| `DELETE /api/admin/disbursements/{id}` | `ADMIN` (Accounts) | Voids/deletes a disbursement record |
