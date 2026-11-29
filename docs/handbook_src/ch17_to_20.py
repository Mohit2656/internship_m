# Chapters 17 to 20 for IMS Complete Technical Handbook

def get_ch17_apis():
    return r"""
= Chapter 17 — APIs and Backend Internals

IMS exposes a clean, predictable RESTful API surface under the `/api/v1/` prefix.

== 17.1 Core API Endpoints Reference
#table(
  columns: (1fr, 1.8fr, 0.8fr, 2.4fr),
  [Method], [Endpoint Path], [Role], [Purpose & Database Operations],
  [POST], [`/api/v1/auth/login`], [ALL], [Authenticates credentials; returns JWT token and user metadata.],
  [GET], [`/api/v1/student/attendance/today`], [STUDENT], [Queries attendance eligibility and today's status for the active internship.],
  [POST], [`/api/v1/student/attendance/today`], [STUDENT], [Submits Edge AI attendance with GPS coordinates; writes to `attendance_records`.],
  [POST], [`/api/v1/student/attendance/today/upload`], [STUDENT], [Uploads attendance photograph; validates EXIF timestamp and GPS against geofence.],
  [GET], [`/api/v1/student/attendance/history`], [STUDENT], [Returns full daily attendance history and verified summary `Totals`.],
  [GET], [`/api/v1/student/weekly-progress`], [STUDENT], [Fetches pre-calculated 7-day weekly periods and submitted diary entries.],
  [POST], [`/api/v1/student/weekly-progress/{id}`], [STUDENT], [Submits work description and optional PDF attachment for a weekly period.],
  [GET], [`/api/v1/student/monthly-progress`], [STUDENT], [Retrieves monthly milestone periods and report status.],
  [POST], [`/api/v1/student/monthly-progress/{m}`], [STUDENT], [Submits monthly progress report with workplace photo (max 20MB).],
  [GET], [`/api/v1/mentor/students`], [MENTOR], [Lists assigned students with attendance percentages and company metadata.],
  [POST], [`/api/v1/mentor/weekly-progress/{id}/approve`], [MENTOR], [Approves weekly diary entry; updates `weekly_progress_reports`.],
  [POST], [`/api/v1/mentor/weekly-progress/{id}/reject`], [MENTOR], [Rejects weekly diary with mandatory feedback reason.],
  [POST], [`/api/v1/mentor/monthly-progress/{id}/approve`], [MENTOR], [Approves monthly milestone report and verified workplace photograph.],
  [GET], [`/api/v1/mentor/late-permissions`], [MENTOR], [Lists late attendance permissions granted to students.],
  [POST], [`/api/v1/mentor/late-permissions`], [MENTOR], [Issues a single-use late attendance pass for a past date.],
  [GET], [`/api/v1/admin/dashboard/stats`], [ADMIN], [Aggregates institutional KPI counters across active academic session.],
  [GET], [`/api/v1/admin/students`], [ADMIN], [Full institutional student directory with search, filter, and pagination.],
  [GET], [`/api/v1/admin/academic-sessions`], [ADMIN], [Lists all academic cohorts and their active/closed lifecycle status.],
  [POST], [`/api/v1/admin/reports/custom/query`], [ADMIN], [Dynamic SQL generation engine for 5-stage Custom Report Builder.],
  [POST], [`/api/v1/admin/reports/custom/export/{type}`], [ADMIN], [Exports custom report to `pdf`, `xlsx` (Excel), or `csv`.]
)
"""

def get_ch18_security():
    return r"""
= Chapter 18 — Security, Validation, and Error Handling

== 18.1 Defensive Security Measures

=== 1. SQL Injection Prevention
- No user input is ever concatenated into raw SQL strings.
- Standard JPA queries utilize parameterized JPQL (e.g., `WHERE u.email = :email`).
- Dynamic queries in `CustomReportQueryBuilder` use `NamedParameterJdbcTemplate` with dynamic parameter binding via `MapSqlParameterSource` (e.g., `:val_0`, `:val_1`), preventing SQL injection attacks even in custom reports.

=== 2. Cross-Site Scripting (XSS) Sanitization
- React automatically escapes all string expressions rendered in JSX, preventing script injection.
- Backend input fields apply length and character boundary constraints.

=== 3. Concurrency Protection & Race Condition Prevention
- Critical status updates (e.g., submitting attendance, approving reports) employ pessimistic write locks:
  `SELECT ... FROM internship_details WHERE id = ? FOR UPDATE`
- Ensures that parallel requests from the same user or simultaneous mentor actions cannot corrupt database counts.

=== 4. Audit Logging
- Every administrative intervention (deactivation, early termination, late permission, exception approval) is immutably logged in dedicated audit tables:
  `internship_lifecycle_audit`, `attendance_exception_audit`, `late_attendance_permission_audit`.
"""

def get_ch19_testing():
    return r"""
= Chapter 19 — Testing and Debugging

== 19.1 Backend Testing Architecture
- *Framework:* JUnit 5 + AssertJ + Mockito + Spring Boot Test.
- *In-Memory H2 Database:* Integration tests run against H2 in PostgreSQL compatibility mode (`MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE`), allowing full test suites to execute without a local PostgreSQL instance.
- *Real PostgreSQL Integration Tests:* Dedicated tests (`*PostgresIntegrationTest.java`) execute against a live PostgreSQL container to verify spatial and constraint edge cases.

=== Key Backend Test Suites:
- `WeeklyProgressIntegrationTest`: 10 comprehensive tests validating 7-day period generation, repetition idempotence, revision history immutability, and boundary protections.
- `MonthlyProgressIntegrationTest`: 8 integration tests verifying photo upload constraints, EXIF checks, mentor reviews, and rejection workflows.
- `WeeklyProgressPdfServiceTest` & `MonthlyProgressPdfServiceTest`: Validates Apache PDFBox rendering, text extraction, and signature-free layouts.

== 19.2 Frontend Testing Suite
- Implemented using Node's native test runner (`node:test` and `node:assert/strict`) located in `frontend/tests/`.
- Executes TypeScript component harnesses via transpileModule:
  - `weekly-progress.test.cjs`: Tests student submissions, mentor approvals, rejection reasons, and legacy duration warnings.
  - `monthly-review.test.cjs`: Validates photo modal previews, revision timestamps, and approval button permissions.

== 19.3 Real-World Debugging Playbook
- *HTTP 401 Unauthorized:* Check if JWT has expired, if `JWT_SECRET` matches across environments, or if user's `token_version` was incremented due to a password change.
- *HTTP 409 Conflict:* Thrown when business rules are violated (e.g., attempting to mark attendance when today's record already exists, or picking a workplace that hasn't been approved yet).
- *Flyway Checksum Mismatch:* Occurs if an already applied migration SQL file is modified locally. Resolved via `mvn flyway:repair`.
"""

def get_ch20_running_locally():
    return r"""
= Chapter 20 — Running the Project Locally

== 20.1 System Prerequisites
- Java Development Kit: OpenJDK / Amazon Corretto 17 LTS.
- Node.js: Version 20 LTS or Version 22 LTS.
- Database: PostgreSQL 16, 17, or 18.
- Build Tool: Apache Maven 3.9+.

== 20.2 Database Initialization
```bash
# Connect to PostgreSQL and create user and database
psql -U postgres
CREATE USER ims_user WITH PASSWORD 'YourSecurePasswordHere';
CREATE DATABASE internship_management OWNER ims_user;
GRANT ALL PRIVILEGES ON DATABASE internship_management TO ims_user;
```

== 20.3 Starting the Services

=== 1. Core Backend (Spring Boot):
Create `backend/application-local-secrets.properties` (ignored by Git):
```properties
DB_URL=jdbc:postgresql://localhost:5432/internship_management
DB_USERNAME=ims_user
DB_PASSWORD=YourSecurePasswordHere
JWT_SECRET=your-random-32-byte-minimum-secret-key-goes-here-123456
BOOTSTRAP_ADMIN_EMAIL=admin@institution.edu
BOOTSTRAP_ADMIN_PASSWORD=AdminSecurePassword!23
```
Launch Spring Boot:
```bash
cd backend
mvn clean spring-boot:run
# Backend initializes on port 8080. Flyway runs V1..V60 migrations automatically.
```

=== 2. AI Microservice:
```bash
cd ai-service
npm install
npm run model:setup     # Downloads quantized ONNX models into ./models
npm run start           # Starts Fastify server on port 8000
```

=== 3. Frontend Web Application:
```bash
cd frontend
npm install
npm run dev             # Starts Next.js development server on port 3010
```

Open `http://localhost:3010` in Google Chrome. Log in using `admin@institution.edu` and the configured bootstrap password.
"""
