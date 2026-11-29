# Chapters 1 to 5 for IMS Complete Technical Handbook

def get_ch01_intro():
    return r"""
= Chapter 1 — Project Introduction

== 1.1 What is the Internship Management System (IMS)?
The *Internship Management System (IMS)* is a modern, enterprise-grade, institutional web platform designed specifically for engineering colleges and universities. It automates, standardizes, and monitors the entire lifecycle of student internships from initial registration to final institutional evaluation and certificate generation.

In engineering education, internships are mandatory graduation requirements accredited by bodies such as the All India Council for Technical Education (AICTE), National Board of Accreditation (NBA), and UGC. However, managing hundreds or thousands of students interning across diverse geographic regions, company schedules, and modes of work (On-site/Physical, Hybrid, and Virtual/Online) presents severe operational and academic monitoring challenges.

IMS addresses this by creating a secure, synchronized, role-based ecosystem connecting three core stakeholders:
1. *Students:* Who register approved internships, declare workplace coordinates, log daily attendance with Edge AI biometric verification or GPS/EXIF-validated photo uploads, submit weekly learning diaries, upload monthly milestone reports with workplace photographs, and explore career opportunities with AI resume analysis.
2. *Faculty Mentors:* Institutional professors assigned to guide, review, and evaluate students. Mentors review workplace location submissions, approve or reject weekly logs and monthly reports, grant late attendance permissions, and oversee attendance regularity.
3. *Industry-Institute Interaction Cell (III Cell) / T&P Incharge:* Administrative officers who oversee institute-wide compliance, configure academic sessions, manage mentor allocations, review dual internship petitions, track company partnerships, and generate multi-dimensional analytics with exportable PDF and Excel documentation.

#note(title: "Institutional Context")[
  In traditional academic setups, over 70% of internship verification relies on unverified paper completion certificates brought at the end of the semester. IMS transforms this into *continuous, verifiable evidence gathering* throughout the internship duration.
]

== 1.2 Problems with the Previous / Traditional Process
Prior to IMS, college internship coordination suffered from systemic deficiencies:
- *Ghost / Fake Attendance:* Students frequently submitted fabricated attendance letters signed by acquaintances without actually reporting to company premises.
- *Chaotic Communication:* Updates were scattered across unmonitored WhatsApp groups, personal emails, physical registers, and Google Sheets, leading to lost records.
- *Zero Real-Time Visibility:* Faculty mentors and Head of Departments had no mechanism to know whether a student was attending work on any given Tuesday morning or had abandoned the internship weeks prior.
- *Administrative Overload:* The III Cell had to manually reconcile hundreds of paper diaries, photos, and company evaluations at the end of the term, causing massive grading delays.
- *No Skill-Gap Feedback:* Colleges had no automated way to extract skills from student resumes or match qualified students with incoming corporate opportunities.
- *Dual Internship Chaos:* Students completing a summer internship followed by an autumn corporate internship suffered from database overwrites and mixed evaluations.

== 1.3 Core Project Objectives
The engineering goals established for IMS are:
1. *Establish Verifiable Physical Presence:* Combine device GPS geolocation with OpenStreetMap workplace geofencing (200-meter radius) and browser-based Edge AI (MediaPipe facial landmark & blink liveness) to confirm physical attendance.
2. *Support Modern Work Modalities:* Accommodate Physical (Office Reporting), Virtual (Online Remote), and Hybrid schedules without compromising institutional tracking.
3. *Company-Specific Working Schedules:* Enable 5-day (Mon-Fri), 6-day (Mon-Sat), 7-day, and shift-specific weekly calendars with formal daily attendance exception workflows (company holidays and extra working days).
4. *Continuous Academic Progress Monitoring:* Implement structured weekly log submissions and monthly milestone reports featuring immutable revision history, mentor feedback, and supervisor verification.
5. *AI-Powered Career Intelligence:* Integrate an on-premise NLP microservice leveraging quantized ONNX models (`oksomu/resume-ner` and `all-MiniLM-L6-v2`) for private, local resume entity extraction and deterministic job-skill matching.
6. *Deterministic Institutional Reporting:* Provide a 5-stage Custom Report Builder enabling dynamic column selection, multi-condition filtering, hierarchical grouping, and direct export to PDF, Excel (XLSX), and CSV.
7. *Strict Role-Based Security:* Implement stateless HMAC-SHA256 JWT authentication backed by immediate single-version invalidation (`token_version`), BCrypt password hashing, and defensive row-level authorization.

== 1.4 Target Users & Access Roles
#table(
  columns: (1fr, 1.2fr, 2.8fr),
  [User Role], [Target User Profile], [Primary Responsibilities in IMS],
  [STUDENT], [Enrolled B.Tech / MCA Students], [Complete professional profile, register Internship 1 & 2, pick workplace map coordinates, mark daily GPS/AI attendance, submit weekly diaries & monthly reports, track skill match.],
  [MENTOR], [Assigned Faculty Guides], [Review assigned student roster, approve/reject workplace geofences, review weekly & monthly progress reports with constructive feedback, grant late permissions.],
  [ADMIN], [III Cell Incharge / T&P Officers], [Full institutional administration, session activation, mentor assignment mapping, dual internship reviews, completions sign-off, custom reports & analytics.]
)

== 1.5 Real-World Applications & Impact
- *Accreditation Compliance:* Generates audit-ready evidence for NBA Criterion 4 & 8 and NAAC documentation.
- *Corporate Trust:* Companies value that institutions actively audit student attendance, reducing absenteeism.
- *Student Career Readiness:* Automated resume parsing identifies missing skills against industry requirements.

== 1.6 Advantages and Technical Limitations
*Key Advantages:*
- 100% On-Premise & Private: No student resumes, photos, or GPS tracks are sent to external third-party paid AI APIs.
- Real-Time Geofence Auditing: Evaluates Haversine distance server-side; client manipulation of distance flags is impossible.
- Defensive Concurrency: Uses database-level row locking (`SELECT ... FOR UPDATE`) during mentor reviews and attendance marking to prevent duplicate entries.

*Technical Limitations:*
- Web Browser Geolocation Dependency: Accuracy relies on client device hardware and OS permissions.
- In-Browser MediaPipe AI: Liveness detection requires reasonable lighting and webcam hardware; poor cameras fall back to photo upload with EXIF validation.
"""

def get_ch02_techstack():
    return r"""
= Chapter 2 — Complete Technology Stack

Every technology in the IMS repository was chosen based on specific engineering requirements for security, reliability, institutional auditability, and zero-cost open-source deployment.

== 2.1 Backend Core Stack

=== Java 17 LTS (Amazon Corretto / OpenJDK)
- *What it is:* Long-Term Support release of the Java programming language and runtime platform.
- *Where used:* Entire core backend (`backend/src/main/java`).
- *Internal Mechanics:* Modern Java features heavily utilized include:
  1. `record` types: Used for immutable Data Transfer Objects (DTOs), API requests, and responses (e.g., `Totals`, `Candidate`, `BuiltQuery`). Eliminates boilerplate getters/setters and provides built-in `equals()`, `hashCode()`, and `toString()`.
  2. Pattern matching for `switch` and `instanceof`.
  3. Stream API and Lambdas for functional collections processing.
- *Why selected:* Type safety, high throughput, robust multi-threading, enterprise maintainability, and predictable memory management via G1 garbage collector.
- *Alternatives considered:* Python (rejected due to weaker compile-time type safety for massive financial/attendance calculations); Node.js (used only for the AI microservice).
- *Interview Question:* _"Why did you use Java records instead of traditional Lombok `@Data` classes?"_ \
  *Answer:* Java records provide native, compile-time immutability, cleaner syntax, shallow equality, and zero external dependency risk compared to Lombok bytecode manipulation.

=== Spring Boot 3.4.5 & Spring Framework 6.2
- *What it is:* The industry-standard microservices and enterprise application framework.
- *Where used:* Backend application framework, IoC container, dependency injection, and configuration management.
- *Internal Mechanics:*
  - *Dependency Injection (DI):* Manages bean lifecycles (`@Service`, `@Repository`, `@Component`, `@RestController`) via constructor injection.
  - *Spring Boot Starters:* Pre-configured dependency bundles (`spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`).
  - *Embedded Apache Tomcat 10.1:* Servlet container running on port 8080.
- *Why selected:* Rapid enterprise setup, seamless database integration, and production-ready metrics via Spring Actuator.

=== Spring Security 6.2 & Stateless JWT (JJWT 0.12.6)
- *What it is:* Enterprise authentication and authorization framework.
- *Where used:* `edu.institution.ims.security`, protecting all REST endpoints.
- *Internal Mechanics:*
  - Implements a custom `SecurityFilterChain` configuring `SessionCreationPolicy.STATELESS`.
  - `JwtAuthenticationFilter` intercepts requests, extracts the JWT from the `Authorization: Bearer <token>` header or `ims_auth` HTTP-only cookie.
  - Verifies the HMAC-SHA256 signature using a 256-bit secret.
  - Reads the `ver` (token version) claim and validates it against the user's current database `token_version`. If a password was changed, older tokens are rejected instantly.
- *Why selected:* Stateless architectures scale horizontally without server-side session clustering.

=== Spring Data JPA & Hibernate ORM 6.6
- *What it is:* Object-Relational Mapping (ORM) and data access abstraction.
- *Where used:* Database persistence layer across all 31 repository interfaces.
- *Internal Mechanics:*
  - Maps Java `@Entity` classes to PostgreSQL tables.
  - Automates dirty-checking, transaction boundaries (`@Transactional`), and first-level caching.
  - Uses `@EntityGraph` annotations on queries to eliminate Hibernate's classic N+1 query problem by eagerly joining associated profiles.
  - Employs `@SQLRestriction("deleted_at IS NULL")` for automatic soft-delete filtering.
  - Employs pessimistic write locks (`LockModeType.PESSIMISTIC_WRITE`) for critical review actions.

=== PostgreSQL 18 / 17 Database
- *What it is:* Advanced, open-source object-relational database management system.
- *Where used:* Primary persistence store (`internship_management`).
- *Internal Mechanics:* Provides full ACID compliance, multi-version concurrency control (MVCC), composite indexing, check constraints, foreign key cascades, and high-precision spatial/decimal arithmetic.

=== Flyway 10.20 Database Migrations
- *What it is:* Database version control tool.
- *Where used:* `backend/src/main/resources/db/migration` (V1 to V60 SQL scripts).
- *Internal Mechanics:* Manages table `flyway_schema_history`. At application startup, Flyway checks the checksum of every applied script and applies pending migrations sequentially.

=== Document & Reporting Libraries
- *Apache PDFBox 2.0.32:* Low-level Java PDF generation for weekly and monthly student progress reports. Draws text, institutional headers, metadata tables, and embedded monthly photographs.
- *Apache POI 5.3.0 (`poi-ooxml`):* High-performance Java library for generating Microsoft Excel `.xlsx` spreadsheets from custom institutional reports.
- *Drew Noakes Metadata Extractor 2.19.0:* Reads raw binary EXIF tags from uploaded camera/device photographs to extract capture timestamp and embedded GPS latitude/longitude.

== 2.2 Frontend Stack

=== Next.js 16 (App Router) & React 19
- *What it is:* Modern full-stack React framework with file-system routing and React Server Components.
- *Where used:* Entire frontend application (`frontend/app/` and `frontend/components/`).
- *Internal Mechanics:* Uses React 19 Client Components (`"use client"`) for stateful dashboard views, interactive Leaflet maps, and real-time form validation.

=== TypeScript 5.8
- *What it is:* Strongly typed superset of JavaScript.
- *Where used:* Entire frontend codebase.
- *Internal Mechanics:* Enforces strict compile-time types for API contracts, component props, and model schemas, eliminating `null` and `undefined` runtime crashes.

=== Tailwind CSS 4.1 & PostCSS
- *What it is:* Utility-first CSS framework.
- *Where used:* Styling across all dashboards and modal dialogs.
- *Internal Mechanics:* Generates minimal CSS bundles via compilation, ensuring responsive mobile, tablet, and desktop layouts.

=== Leaflet 1.9 & React-Leaflet 5.0
- *What it is:* Open-source interactive map library.
- *Where used:* `OpenStreetMapWorkplacePicker.tsx`.
- *Internal Mechanics:* Uses OpenStreetMap raster tiles, coordinates selection markers, and renders visual circular geofences (radius in meters) centered on the workplace.

=== Google MediaPipe Vision 1.0 (Edge AI)
- *What it is:* Cross-platform machine learning framework for vision tasks.
- *Where used:* `frontend/components/EdgeAiVerificationModal.tsx`.
- *Internal Mechanics:* Runs directly in the student's browser using WebAssembly (WASM). Detects facial bounding boxes, landmarks, and monitors eye aspect ratio (EAR) to detect physical blinks, guaranteeing live human presence without sending video to a server.

== 2.3 AI Microservice Stack

=== Node.js 22 & Fastify 5.6
- *What it is:* High-performance, low-overhead HTTP web framework for Node.js.
- *Where used:* `ai-service/src/server.ts` running on port 8000.
- *Internal Mechanics:* Handles multipart file uploads (resumes in PDF/DOCX format) and asynchronous execution of machine learning inference.

=== `@huggingface/transformers` 4.3 (ONNX Runtime)
- *What it is:* Transformers.js running Hugging Face models locally using ONNX Runtime.
- *Models Used:*
  1. `oksomu/resume-ner`: Quantized token classification model for Named Entity Recognition on resume text.
  2. `onnx-community/all-MiniLM-L6-v2-ONNX`: 384-dimensional sentence transformer for semantic skill and opportunity embedding.
- *Why selected:* 100% free, zero external API costs, zero data leakage, and runs offline on institutional hardware.
"""

def get_ch03_architecture():
    return r"""
= Chapter 3 — Project Architecture

== 3.1 High-Level Architecture Overview
IMS is structured as a *Layered Monolith with an Autonomous AI Microservice*. This hybrid architecture delivers the transactional integrity, schema consistency, and ACID guarantees required for attendance and evaluations, while isolating compute-heavy AI/NLP processing to a dedicated service.

```
+-------------------------------------------------------------------------+
|                         CLIENT TIER (BROWSER)                           |
|  Next.js 16 (App Router) + React 19 + TypeScript + Tailwind CSS 4       |
|  - Student Dashboard   - Mentor Dashboard   - III Cell Admin Center     |
|  - MediaPipe Edge AI   - Leaflet / OSM      - Dynamic Report Builder    |
+------------------------------------+------------------------------------+
                                     |  HTTP REST / JSON / Cookies
                                     v
+-------------------------------------------------------------------------+
|                      CORE BACKEND TIER (PORT 8080)                      |
|                  Spring Boot 3.4.5 + Java 17 LTS                        |
|                                                                         |
|  [Security Filter Chain] -> JWT Authenticator & Token Version Guard     |
|  [DispatcherServlet]     -> Spring MVC REST Controllers                 |
|  [Service Layer]         -> Business Logic, Geofencing, Durations       |
|  [Data Access Layer]     -> Spring Data JPA + Hibernate 6.6 ORM         |
|  [Native Query Engine]   -> NamedParameterJdbcTemplate (Custom Reports) |
+------------------+----------------------------------+-------------------+
                   |                                  |
                   | JPA / SQL                        | HTTP Internal (Port 8000)
                   v                                  v
+-----------------------------+     +-------------------------------------+
|      DATABASE TIER          |     |          AI SERVICE TIER            |
|   PostgreSQL 18 / 17        |     |     Node.js + Fastify 5.6           |
|   - 60 Flyway Migrations    |     |     - ONNX Runtime Web/Node         |
|   - Relational Tables       |     |     - Model: oksomu/resume-ner      |
|   - Pessimistic Locks       |     |     - Model: all-MiniLM-L6-v2       |
|   - Audit Log Trail         |     |     - Text Extraction (PDF/DOCX)    |
+-----------------------------+     +-------------------------------------+
```

== 3.2 The Complete Request Journey (End-to-End Tracing)
To understand how IMS functions internally, let us trace a real-world request:
*A Student Marks Today's Attendance via Edge AI:*

1. *User Action:* Student clicks "Confirm & Submit Attendance" in the browser.
2. *Edge AI Processing:* MediaPipe running in WebAssembly confirms eye blink liveness. Browser Geolocation API captures `latitude`, `longitude`, and `accuracyMeters`.
3. *Network Call:* Axios sends `POST /api/v1/student/attendance/today` with payload `{ latitude: 21.1458, longitude: 79.0882, accuracyMeters: 14.5, verificationMethod: "PHYSICAL" }`. The request includes `Authorization: Bearer <token>`.
4. *Tomcat & Security Filter:* Embedded Tomcat receives HTTP packet on port 8080. `JwtAuthenticationFilter` intercepts it, parses the token, verifies the cryptographic signature with `key`, reads user ID `105` and version `2`, and verifies that user `105` has active status and `token_version == 2` in PostgreSQL. It populates Spring's `SecurityContextHolder`.
5. *Spring MVC Dispatcher:* `DispatcherServlet` maps the route to `StudentAttendanceController.submitToday()`.
6. *Service Transaction:* `AttendanceSubmissionService.submit()` starts a `@Transactional` boundary. It acquires a row-lock on `internship_details` (`SELECT ... FOR UPDATE`) to prevent concurrent duplicate submissions.
7. *Validation & Geofencing:*
   - Checks if today is within `[startDate, endDate]`.
   - Checks if attendance submission window is open (closes at 12:00 NOON in `Asia/Kolkata`).
   - Calls `PhysicalVerificationPolicy.haversineMeters()` comparing submitted coordinates to the assigned mentor-approved workplace coordinates. Distance is computed as 42.1 meters.
   - Evaluates: $42.1m <= 200m$ (Geofence Radius). Status = `VERIFIED`.
8. *Database Persistence:* `AttendanceRepository.save()` inserts a new row in `attendance_records` with `attendance_result = 'PRESENT'`. `AttendanceLocationVerificationService` inserts audit trail into `attendance_location_verification_audit`.
9. *Transaction Commit & Response:* Hibernate flushes SQL inserts, PostgreSQL commits the transaction, and the controller returns `AttendanceResponse` JSON with HTTP 200.
10. *UI Reconciliation:* React updates state; the card switches from "Mark Attendance" to "Marked PRESENT (Geofence Verified)".

== 3.3 Error Handling & Global Exception Hierarchy
IMS never returns raw Java stack traces to clients. A centralized `@RestControllerAdvice` (`GlobalExceptionHandler`) intercepts all exceptions and transforms them into standardized `ApiError` responses:

```json
{
  "timestamp": "2026-11-25T14:30:00Z",
  "status": 409,
  "code": "WORKPLACE_NOT_APPROVED",
  "message": "The selected internship requires a workplace approved by the assigned mentor before physical attendance.",
  "fieldErrors": null
}
```
"""

def get_ch04_folders():
    return r"""
= Chapter 4 — Complete Project Folder Structure

== 4.1 Root Layout
The repository is divided into clean, decoupled workspaces:
- `backend/`: Spring Boot Java application containing all enterprise business rules, database schema, security, and document exporters.
- `frontend/`: Next.js 16 / React 19 application containing all role-based dashboards, maps, and UI components.
- `ai-service/`: Node.js / Fastify microservice running local ONNX transformer models for resume and job description NLP.
- `docs/`: Comprehensive institutional engineering specifications, database migration scripts, audit files, and this Technical Handbook.

== 4.2 Backend Package Architecture (`backend/src/main/java/edu/institution/ims/`)
#table(
  columns: (1.2fr, 2.8fr),
  [Package Name], [Architectural Purpose & Important Classes],
  [`academicsession`], [Manages college academic years/semesters (`AcademicSessionService`, `AcademicSessionController`). Controls session status: `ACTIVE`, `CLOSED`, `INACTIVE`.],
  [`attendance`], [Largest backend module. Contains `StudentAttendanceController`, `AttendanceSubmissionService`, `AttendanceLocationVerificationService`, `PhysicalVerificationPolicy` (Haversine), `AttendanceAbsenceService` (automatic absences), `AttendanceExceptionService` (working schedule overrides), and `LateAttendancePermissionService`.],
  [`auth`], [Authentication endpoints (`AuthController`, `AuthService`, `AdminPasswordResetService`). Handles login, BCrypt password matching, password reset tokens.],
  [`dashboard`], [Overview metrics aggregation for Student, Mentor, and Admin dashboards (`DashboardController`, `DashboardReportRepository`).],
  [`dashboard.report`], [Quick institutional reports catalog, CSV streaming, Excel generation (`DashboardReportWriter`, `DashboardReportPdfWriter`).],
  [`dashboard.report.custom`], [Custom Report Builder 5-step engine (`CustomReportController`, `CustomReportCatalog`, `CustomReportQueryBuilder`). Dynamic SQL generator.],
  [`deletion`], [Defensive soft-delete and administrative cleanup (`StudentDeletionService`, `MentorRecordDeletionController`). Enforces foreign key dependency review before purging.],
  [`internship`], [Internship 1 & 2 registrations, onboarding state machine, document uploads, and completion lifecycle (`InternshipDetails`, `InternshipLifecycle`, `InternshipCompletionService`).],
  [`mentor`], [Mentor allocations and rosters (`MentorStudentAssignment`, `AdminMentorAssignmentController`, `MentorProfileService`).],
  [`monthlyprogress`], [Monthly milestone photo reports and mentor review workflows (`MonthlyProgressService`, `MonthlyProgressPdfService`, `MonthlyProgressReport`).],
  [`notification`], [Event-driven in-app notifications (`NotificationService`, `MentorNotificationService`).],
  [`opportunity`], [Corporate internship postings, candidate skill matching, and talent discovery (`OpportunityMatchingService`, `AdminOpportunityController`).],
  [`professionalprofile`], [Student resume storage, AI extraction orchestrator, manual skill management (`StudentProfessionalProfileService`, `ResumeCorrectionController`).],
  [`security`], [Spring Security configuration (`SecurityConfig`, `JwtService`, `JwtAuthenticationFilter`, `UserPrincipal`).],
  [`weeklyprogress`], [Weekly learning diaries, 7-day period calculations, and revision history (`WeeklyProgressService`, `WeeklyProgressPdfService`).],
  [`workplace`], [OpenStreetMap location verification and workplace search proxy (`WorkplaceLocationSearchController`).]
)

== 4.3 Architectural Roles Explained
- *Controller (`@RestController`):* Entry point for HTTP requests. Handles deserialization, validation (`@Valid`), role authorization, and delegates immediately to services. No business logic lives here.
- *Service (`@Service`):* The brain of the application. Encapsulates business logic, enforces validation rules, manages transaction boundaries (`@Transactional`), and coordinates between multiple repositories.
- *Repository (`@Repository`):* Spring Data JPA interface or JdbcTemplate wrapper. Executes database queries, joins, and row locking.
- *Entity (`@Entity`):* Java class mapped to a PostgreSQL relational table with primary keys, foreign keys, and column definitions.
- *DTO (Data Transfer Object):* Immutable Java `record` representing data sent over the network. Shields database entities from direct client exposure.
"""

def get_ch05_database():
    return r"""
= Chapter 5 — Database Design

== 5.1 Relational Architecture & Normalization
IMS uses PostgreSQL for its primary persistence. Relational modeling in 3rd Normal Form (3NF) ensures strict referential integrity across students, faculty guides, internship registrations, daily attendance logs, and evaluation reports.

== 5.2 Core Database Entities & Relationships
```
   +-------------------+              +----------------------+
   |       users       | 1          1 |   student_profiles   |
   |-------------------|------------->|----------------------|
   | id (PK)           |              | user_id (FK, PK)     |
   | email (UNIQUE)    |              | student_name         |
   | password_hash     |              | uid / roll_number    |
   | role (ENUM)       |              | branch, semester     |
   | active, token_ver |              | current_cgpa         |
   +---------+---------+              +----------------------+
             | 1
             |
             +------------------------+
             | 1                      | 1
             v                        v
   +-----------------------+  +-------------------------------+
   | internship_onboarding |  |   mentor_student_assignments  |
   |-----------------------|  |-------------------------------|
   | id (PK)               |  | id (PK)                       |
   | student_user_id (FK)  |  | student_user_id (FK)          |
   | internship_number (1|2|  | mentor_user_id (FK)           |
   | workflow_status       |  | academic_session_id (FK)      |
   +-----------+-----------+  | active (BOOLEAN)              |
               | 1            +-------------------------------+
               v
   +---------------------------+
   |    internship_details     |
   |---------------------------|
   | id (PK)                   |
   | onboarding_id (FK, UNIQUE)|
   | company_name, mode        |
   | start_date, end_date      |
   | working_days_per_week     |
   | working_days (VARCHAR)    |
   | lifecycle_status          |
   | completion_status         |
   | deleted_at (SOFT DELETE)  |
   +-------------+-------------+
                 | 1
        +--------+--------+------------------+
        | 1               | 1                | 1
        v                 v                  v
+-------------------+ +-------------------+ +---------------------------+
|attendance_records | |weekly_periods     | |monthly_progress_reports   |
|-------------------| |-------------------| |---------------------------|
| id (PK)           | | id (PK)           | | id (PK)                   |
| internship_id (FK)| | internship_id (FK)| | student_internship_id (FK)|
| attendance_date   | | week_number       | | report_month_number       |
| attendance_result | | period_start/end  | | period_start / end        |
| submission_type   | | active (BOOLEAN)  | | work_description         |
| deleted_at        | +---------+---------+ | photo_storage_key         |
+---------+---------+           | 1         | review_status, reviewer_id|
          | 1                   v           +---------------------------+
          v           +-------------------+
+-------------------+ |weekly_reports     |
|attendance_evidence| |-------------------|
|-------------------| | period_id (PK, FK)|
| attendance_id (FK)| | work_description|
| latitude/longitude| | review_status   |
| location_status   | | reviewer_id     |
| geofence_radius   | +-------------------+
+-------------------+
```


== 5.3 Complete Chronological Catalog of All 60 Flyway Migrations

The database architecture evolved through 60 immutable SQL migration scripts. Each script represents a deliberate architectural enhancement, maintaining zero schema drift across production, staging, and local environments:

#table(
  columns: (0.7fr, 2.2fr, 2.5fr, 1.6fr),
  fill: (col, row) => if row == 0 { rgb("#1e293b") } else if calc.even(row) { rgb("#f8fafc") } else { white },
  stroke: (col, row) => if row == 0 { none } else { 0.5pt + rgb("#cbd5e1") },
  inset: 6pt,
  table.header([*Ver*], [*Migration Script Name*], [*Architectural Purpose & Impact*], [*Affected Tables*]),
  [`V1`], [`create_account_tables`], [Initializes core `users` and `roles` tables with BCrypt hashing support], [`users`, `roles`],
  [`V2`], [`create_student_profiles`], [Establishes academic student profiles with branch, USN, and semester], [`student_profiles`],
  [`V3`], [`create_internship_onboarding`], [Sets up initial internship registration and onboarding workflow states], [`internship_onboarding`],
  [`V4`], [`create_internship_details`], [Stores company name, mode (offline/remote), start/end dates, and stipend], [`internship_details`],
  [`V5`], [`add_dashboard_query_indexes`], [Adds B-Tree indexes on user email, student roll number, and status flags], [`users`, `internships`],
  [`V6`], [`add_bulk_student_account_management`], [Enables CSV/Excel bulk student onboarding by III Cell administrators], [`users`, `student_profiles`],
  [`V7`], [`create_mentor_profiles`], [Creates faculty mentor profiles, department affiliations, and designations], [`mentor_profiles`],
  [`V8`], [`create_mentor_student_assignments`], [Maps students to designated faculty mentors for academic guidance], [`mentor_assignments`],
  [`V9`], [`create_attendance`], [Establishes foundational daily attendance logging with status enumerations], [`attendance_records`],
  [`V10`], [`add_physical_attendance_verification`], [Adds office geofence coordinates and Haversine distance tracking columns], [`attendance_evidence`],
  [`V11`], [`add_online_hybrid_attendance`], [Adds support for remote work from home and hybrid attendance logging], [`attendance_records`],
  [`V12`], [`add_edge_ai_attendance_verification`], [Adds MediaPipe face mesh liveness verification flags and token storage], [`attendance_evidence`],
  [`V13`], [`create_student_professional_profile`], [Stores student resume data, career objectives, and technical portfolios], [`professional_profiles`],
  [`V14`], [`preserve_resume_reupload_history`], [Maintains versioned audit history of student uploaded resume files], [`resume_history`],
  [`V15`], [`add_resume_ai_analysis`], [Stores Fastify AI NER extracted skills and candidate experience summaries], [`resume_ai_analysis`],
  [`V16`], [`add_student_skill_profile`], [Normalized canonical skills table linked to student professional profiles], [`student_skills`],
  [`V17`], [`add_opportunity_management`], [Enables III Cell to post verified industry internship openings], [`opportunities`],
  [`V18`], [`add_opportunity_ai_analysis`], [Stores 384d vector embeddings and extracted required skill sets for jobs], [`opportunity_analysis`],
  [`V19`], [`add_monthly_progress_reports`], [Establishes monthly synthesis report submissions with mentor rubrics], [`monthly_reports`],
  [`V20`], [`add_project_seminar_evaluations`], [Evaluation rubrics for institutional internal viva and seminar presentations], [`seminar_evaluations`],
  [`V21`], [`monthly_photo_verification`], [Stores workplace site visit photographs submitted with monthly reports], [`report_photos`],
  [`V22`], [`complete_monthly_photo_verification`], [Adds EXIF camera metadata columns (capture timestamp, hardware GPS)], [`report_photos`],
  [`V23`], [`password_token_version`], [Implements `token_version` on `users` table for instant JWT invalidation], [`users`],
  [`V24`], [`shared_workplace_verification`], [Allows multiple students interning at same company to share geofence], [`workplaces`],
  [`V25`], [`mentor_record_deletion`], [Configures soft deletion policies for decommissioned mentor records], [`mentor_profiles`],
  [`V26`], [`workplace_names_and_correction_audit`], [Maintains audit trail when company address or GPS coordinates change], [`workplace_audit`],
  [`V27`], [`dual_workplace_approval`], [Supports multi-branch office approvals for rotating corporate internships], [`workplace_approvals`],
  [`V28`], [`attendance_liveness_verification_basis`], [Stores EAR blink detection metrics and confidence scores on check-in], [`attendance_evidence`],
  [`V29`], [`monthly_progress_mentor_review`], [Adds mentor revision request feedback notes and numerical scoring], [`monthly_reports`],
  [`V30`], [`allow_location_only_basic_evidence`], [Fallback mode for low-end devices lacking camera WebAssembly support], [`attendance_evidence`],
  [`V31`], [`automatic_daily_absence`], [Automated 12:00 NOON cron absence generation schema and job locks], [`attendance_records`],
  [`V32`], [`mentor_late_attendance_permission`], [Allows mentors to grant date-specific exemptions for late submissions], [`late_permissions`],
  [`V33`], [`student_notifications`], [In-app notification bell entity with read status, deep links, and alerts], [`notifications`],
  [`V34`], [`attendance_gps_location_signal`], [Captures cellular vs satellite GPS signal accuracy radius metrics], [`attendance_evidence`],
  [`V35`], [`mentor_attendance_notifications`], [Dispatches instant alerts to mentors when students submit outside radius], [`notifications`],
  [`V36`], [`resume_corrections_and_workflow_notifs`], [Notification triggers for resume analysis completion and edits], [`notifications`],
  [`V37`], [`weekly_internship_progress`], [Weekly progress report diaries, hourly work logs, and rubric grading], [`weekly_reports`],
  [`V38`], [`opportunity_matching_history`], [Logs historical matching scores between students and posted openings], [`opportunity_matches`],
  [`V39`], [`mentor_attendance_review`], [Dedicated mentor review queues for flagged and pending attendance entries], [`attendance_reviews`],
  [`V40`], [`academic_sessions_and_completion`], [Establishes academic session boundaries (e.g. 2025-26) and completion rules], [`academic_sessions`],
  [`V41`], [`student_account_deactivation_audit`], [Audit logging when graduated students transition to alumni status], [`account_audit`],
  [`V42`], [`academic_session_lifecycle`], [Active, archived, and upcoming status state machines for academic terms], [`academic_sessions`],
  [`V43`], [`mentor_only_workplace_approval`], [Restricts physical geofence verification authority strictly to mentors], [`workplace_approvals`],
  [`V44`], [`pending_attendance_mentor_review`], [Batch resolution workflow for pending attendance entries], [`attendance_records`],
  [`V45`], [`single_use_student_edit_permissions`], [One-time unlocked edit passes granted by admin for registration typos], [`edit_permissions`],
  [`V46`], [`dual_internship_approval`], [Enforces independent lifecycle tracking for authorized dual internships], [`internship_onboarding`],
  [`V47`], [`repair_dual_internship_links`], [Fixes notification routing links for students with multiple internships], [`notifications`],
  [`V48`], [`add_student_current_cgpa`], [Stores verified CGPA for automatic eligibility filtering in opportunities], [`student_profiles`],
  [`V49`], [`mentor_attendance_acknowledgement`], [Digital timestamp acknowledgment when mentor inspects daily rosters], [`attendance_logs`],
  [`V50`], [`student_change_audit`], [Immutable audit trail of all student profile modifications], [`audit_logs`],
  [`V51`], [`saved_report_configurations`], [Persists 5-stage Custom Report Builder filter queries for one-click reuse], [`saved_reports`],
  [`V52`], [`system_managed_profile_mentor`], [Automated assignment heuristics based on department and quota balances], [`mentor_assignments`],
  [`V53`], [`unify_student_uid_and_roll_number`], [Harmonizes university register numbers and institutional college roll IDs], [`student_profiles`],
  [`V54`], [`create_opportunity_interests`], [Tracks student expressions of interest and job application timestamps], [`opportunity_interests`],
  [`V55`], [`add_progress_report_pdf_attachments`], [Stores supplementary company verification letters and certificates (PDF)], [`report_attachments`],
  [`V56`], [`internship_wise_late_permission`], [Scopes late attendance permissions strictly to designated internship IDs], [`late_permissions`],
  [`V57`], [`allow_partial_student_profiles`], [Permits progressive onboarding without failing registration validation], [`student_profiles`],
  [`V58`], [`allow_partial_internship_details`], [Enables saving draft internship details prior to official submission], [`internship_details`],
  [`V59`], [`internship_working_schedule_and_exceptions`], [Weekly schedules (5/6/7 days) and `attendance_exceptions` table], [`internship_details`, `attendance_exceptions`],
  [`V60`], [`internship_early_termination_and_soft_delete`], [Premature termination reasons, soft deletion (`deleted_at`), and audits], [`internship_details`, `lifecycle_audit`]
)

== 5.4 Soft Deletion and Data Preservation
Academic data must never be permanently deleted by accidental clicks. IMS implements *Audited Soft Deletion*:
- Tables like `internship_details`, `attendance_records`, and `monthly_progress_reports` feature a `deleted_at TIMESTAMP WITH TIME ZONE` column.
- Hibernate entities apply `@SQLRestriction("deleted_at IS NULL")`. Normal queries automatically ignore soft-deleted rows.
- Deletions are logged in dedicated audit tables (e.g., `internship_lifecycle_audit`, `attendance_location_verification_audit`) with `deleted_by`, timestamp, and justification reason.
"""
