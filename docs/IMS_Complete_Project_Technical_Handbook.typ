
#set document(title: "IMS - Complete Technical Handbook & Viva Guide", author: "IMS Engineering Team")

#set page(
  paper: "a4",
  margin: (x: 2.4cm, top: 2.8cm, bottom: 2.8cm),
  header: context {
    if counter(page).get().first() > 3 [
      #grid(
        columns: (1fr, auto),
        align: (left + horizon, right + horizon),
        text(size: 8.5pt, fill: rgb("#475569"), font: "Helvetica", weight: "medium", [IMS Technical Handbook & Viva Guide]),
        text(size: 8.5pt, fill: rgb("#64748b"), font: "Helvetica", [Internship Management System])
      )
      #v(-2pt)
      #line(length: 100%, stroke: 0.5pt + rgb("#cbd5e1"))
    ]
  },
  footer: context {
    if counter(page).get().first() > 1 [
      #line(length: 100%, stroke: 0.5pt + rgb("#cbd5e1"))
      #v(2pt)
      #grid(
        columns: (1fr, auto),
        align: (left + horizon, right + horizon),
        text(size: 8pt, fill: rgb("#64748b"), font: "Helvetica", [Department of Computer Engineering | Academic Project]),
        text(size: 8.5pt, fill: rgb("#1e293b"), font: "Helvetica", weight: "bold", [Page #counter(page).display()])
      )
    ]
  }
)

#set text(
  font: "Helvetica",
  size: 10.5pt,
  fill: rgb("#0f172a"),
  spacing: 120%,
  lang: "en"
)

#set par(
  justify: true,
  leading: 0.75em,
  first-line-indent: 0pt
)

#set heading(numbering: "1.1.1 ")

#show heading.where(level: 1): it => block(
  breakable: false,
  below: 14pt,
  above: 24pt,
  [
    #v(6pt)
    #rect(fill: rgb("#1e3a8a"), radius: 4pt, inset: (x: 12pt, y: 8pt))[
      #text(fill: white, size: 16pt, weight: "bold", it.body)
    ]
  ]
)

#show heading.where(level: 2): it => block(
  breakable: false,
  below: 10pt,
  above: 18pt,
  [
    #text(fill: rgb("#1d4ed8"), size: 12.5pt, weight: "bold", it)
  ]
)

#show heading.where(level: 3): it => block(
  breakable: false,
  below: 8pt,
  above: 14pt,
  [
    #text(fill: rgb("#334155"), size: 10.8pt, weight: "bold", it)
  ]
)

#show heading.where(level: 4): it => block(
  breakable: false,
  below: 6pt,
  above: 10pt,
  [
    #text(fill: rgb("#475569"), size: 10pt, weight: "bold", it)
  ]
)

#show raw.where(block: true): it => block(
  fill: rgb("#f8fafc"),
  stroke: 0.5pt + rgb("#e2e8f0"),
  radius: 4pt,
  inset: 8pt,
  width: 100%,
  text(size: 8.5pt, font: "Courier", it)
)

#show raw.where(block: false): it => box(
  fill: rgb("#f1f5f9"),
  radius: 2pt,
  inset: (x: 3pt, y: 1pt),
  text(size: 8.5pt, font: "Courier", fill: rgb("#0f172a"), it)
)

#show table: set text(size: 8.5pt)
#set table(
  stroke: (x, y) => if y == 0 { (bottom: 1.5pt + rgb("#1e3a8a")) } else { 0.5pt + rgb("#e2e8f0") },
  fill: (x, y) => if y == 0 { rgb("#eff6ff") } else if calc.even(y) { rgb("#f8fafc") } else { white }
)

// Reusable callout boxes
#let callout(title: "", body: [], border-color: rgb("#2563eb"), bg-color: rgb("#eff6ff"), title-color: rgb("#1d4ed8")) = block(
  width: 100%,
  stroke: (left: 3.5pt + border-color, rest: 0.5pt + rgb("#cbd5e1")),
  fill: bg-color,
  radius: (right: 4pt),
  inset: (x: 10pt, y: 8pt),
  spacing: 8pt,
  [
    #if title != "" [
      #text(fill: title-color, weight: "bold", size: 9.5pt, title)
      #v(2pt)
    ]
    #text(size: 9pt, body)
  ]
)

#let note(title: "NOTE", body) = callout(title: title, body: body, border-color: rgb("#3b82f6"), bg-color: rgb("#eff6ff"), title-color: rgb("#1d4ed8"))
#let tip(title: "KEY TIP", body) = callout(title: title, body: body, border-color: rgb("#10b981"), bg-color: rgb("#ecfdf5"), title-color: rgb("#047857"))
#let important(title: "CRITICAL CONCEPT", body) = callout(title: title, body: body, border-color: rgb("#f59e0b"), bg-color: rgb("#fffbeb"), title-color: rgb("#b45309"))
#let warning(title: "COMMON MISTAKE", body) = callout(title: title, body: body, border-color: rgb("#ef4444"), bg-color: rgb("#fef2f2"), title-color: rgb("#b91c1c"))

// Cover Page Layout
#let cover_page() = [
  #set page(header: none, footer: none)
  #v(2cm)
  #align(center)[
    #rect(fill: rgb("#eff6ff"), stroke: 1pt + rgb("#bfdbfe"), radius: 6pt, inset: (x: 16pt, y: 6pt))[
      #text(size: 10pt, weight: "bold", fill: rgb("#1d4ed8"), tracking: 1.5pt)[ACADEMIC ENGINEERING CAPSTONE & HANDBOOK]
    ]
    
    #v(1.5cm)
    #text(size: 26pt, weight: "bold", fill: rgb("#0f172a"), font: "Helvetica")[
      INTERNSHIP MANAGEMENT SYSTEM (IMS)
    ]
    
    #v(0.6cm)
    #text(size: 14pt, weight: "medium", fill: rgb("#1e40af"))[
      Complete Project Technical Handbook, Architecture Deep Dive, Engineering Blueprint & Comprehensive Viva Preparation Guide
    ]
    
    #v(1cm)
    #line(length: 60%, stroke: 2pt + rgb("#2563eb"))
    #v(1cm)
    
    #text(size: 11pt, fill: rgb("#334155"))[
      *Enterprise Full-Stack Web Application for Engineering Institutions*       *Spring Boot 3.4 · Next.js 16 · React 19 · PostgreSQL 18 · Fastify AI Service · MediaPipe*
    ]
    
    #v(3.5cm)
    
    #grid(
      columns: (1fr, 1fr),
      align: (left, right),
      [
        #text(size: 9pt, fill: rgb("#64748b"))[Target Examinations & Reviews:]         #text(size: 9.5pt, weight: "bold", fill: rgb("#1e293b"))[
          • Final-Year B.Tech / MCA Viva Voce           • College Technical Evaluation & Demo           • Full-Stack & Backend Interviews           • System Design & Architecture Rounds
        ]
      ],
      [
        #text(size: 9pt, fill: rgb("#64748b"))[Document Classification:]         #text(size: 9.5pt, weight: "bold", fill: rgb("#1e293b"))[
          Institutional Technical Documentation           Version 2.5 (60 Database Migrations)           Publication Date: November 2026           Status: Verified Implementation
        ]
      ]
    )
  ]
  #pagebreak()
]

#cover_page()

#set page(header: context {
  if counter(page).get().first() > 3 [
    #grid(
      columns: (1fr, auto),
      align: (left + horizon, right + horizon),
      text(size: 8.5pt, fill: rgb("#475569"), font: "Helvetica", weight: "medium", [IMS Technical Handbook & Viva Guide]),
      text(size: 8.5pt, fill: rgb("#64748b"), font: "Helvetica", [Internship Management System])
    )
    #v(-2pt)
    #line(length: 100%, stroke: 0.5pt + rgb("#cbd5e1"))
  ]
})

#outline(title: "Comprehensive Table of Contents", depth: 3, indent: 1.5em)
#pagebreak()


#pagebreak()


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


#pagebreak()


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


#pagebreak()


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


#pagebreak()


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


#pagebreak()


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


#pagebreak()


= Chapter 6 — Authentication and Authorization

== 6.1 User Registration and Account Provisioning
IMS manages three categories of accounts:
1. *Admin (III Cell Incharge):* Bootstrapped via initial application properties (`BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD`) or registered by an existing administrator.
2. *Faculty Mentors:* Created by the III Cell Incharge via the Mentor Accounts panel or bulk imported.
3. *Students:* Created through the Student Account Import workflow or self-registration during institutional enrollment.

== 6.2 Password Security & BCrypt Hashing
Passwords are never stored in plaintext. Spring Security's `BCryptPasswordEncoder` hashes passwords using a salted, adaptive hashing algorithm:
- *Algorithm:* Blowfish-based key derivation function.
- *Salt:* 16-byte cryptographically secure random salt generated per password, embedded into the resulting 60-character string (e.g., `$2a$10$...`).
- *Cost Factor:* Set to default work factor 10 ($2^{10} = 1024$ iterations), resisting offline dictionary and GPU rainbow-table attacks.

== 6.3 Stateless JWT Architecture & Token Version Invalidation
IMS utilizes JSON Web Tokens (JWT) signed via HMAC-SHA256 (`Keys.hmacShaKeyFor` with a 256-bit secret key).

=== Token Payload Structure:
```json
{
  "sub": "105",
  "role": "STUDENT",
  "ver": 2,
  "iat": 1764082800,
  "exp": 1764111600
}
```

=== Instant Invalidation via `token_version`:
Traditional JWTs suffer from the limitation that they cannot be revoked before their expiration time without maintaining server-side blacklists. IMS solves this with the `token_version` pattern:
1. Every record in table `users` contains a column `token_version BIGINT NOT NULL DEFAULT 0`.
2. When a JWT is minted upon login, the user's current `token_version` is embedded in the `"ver"` claim.
3. When `JwtAuthenticationFilter` validates an incoming request, it checks whether `token.ver == user.token_version`.
4. If a student changes their password, or if an administrator resets or deactivates an account, PostgreSQL increments `token_version = token_version + 1`.
5. Any previously issued JWT now has an outdated `"ver"` value and is immediately rejected with HTTP 401 Unauthorized across all devices and sessions!

#important(title: "Viva Defense: JWT Revocation")[
  If asked _"How do you invalidate a stateless JWT when a user changes their password or gets fired?"_, explain the *Token Version Pattern*: the database stores an integer version counter incremented on password changes, and the JWT filter compares the token's claim against the database counter.
]

== 6.4 Role-Based Access Control (RBAC)
Endpoints are strictly protected by role authorization:
- `ROLE_STUDENT`: Permitted to access `/api/v1/student/*`. Blocked from viewing mentor reviews or institutional administration.
- `ROLE_MENTOR`: Permitted to access `/api/v1/mentor/*`. Can only view and approve students explicitly assigned to them via active `mentor_student_assignments`.
- `ROLE_ADMIN`: Permitted to access `/api/v1/admin/*` and institutional configuration.


#pagebreak()


= Chapter 7 — Student Dashboard

== 7.1 Architecture of the Student Dashboard
The Student Dashboard (`/student/dashboard`) serves as the personal operational hub for the student. It is implemented in `frontend/app/student/dashboard/page.tsx` and communicates with multiple backend services.

== 7.2 Core Modules & Feature Walkthrough

=== 1. Institutional Profile & Professional Details (`/student/profile` & `/student/professional-profile`)
- *Data Captured:* Full Name, Unified UID / Roll Number, Academic Branch (Computer, Mechanical, etc.), Current Semester, Current CGPA, and Contact Phone.
- *Professional Profile:* GitHub profile URL, LinkedIn profile URL, Portfolio link, Technical Skills list, Certifications, and Uploaded Resume (PDF/DOCX).
- *Validation:* Enforces valid email formats, phone length checks, and CGPA ranges (0.00 to 10.00).

=== 2. Dual Internship Selection & Registration (`/student/internship`)
- *Internship 1 (Primary) & Internship 2 (Secondary):* Students can independently register two internships. A tab toggle switches context without data cross-contamination.
- *Company Information:* Company Name, Company Type (IT, Manufacturing, Startup, Research, Other), HR / Supervisor Name, Designation, Official Email, and Contact Number.
- *Internship Duration:* Start Date and End Date. Automatically invokes duration calculation to compute total internship weeks.
- *Company Working Schedule:* Students configure weekly working days (5-day, 6-day, or 7-day schedule with specific active weekdays).

=== 3. Workplace Location Declaration (`/student/internship/details`)
- Integrated with OpenStreetMap via Leaflet (`OpenStreetMapWorkplacePicker.tsx`).
- Student searches workplace address or drops a pin on the map.
- Captures `latitude`, `longitude`, `address`, and `geofence_radius_meters` (default 200m).
- Submits for assigned mentor approval. Status displays `AWAITING_MENTOR_APPROVAL` until mentor verifies.

=== 4. Mark Today's Attendance (`TodayAttendanceCard.tsx`)
- Displays real-time eligibility: whether today is a working day, whether the 12:00 NOON submission window is open, and current attendance status.
- Offers two verified pathways:
  1. *Take Photo (Edge AI):* Opens camera stream, MediaPipe performs live face landmark and blink liveness detection, captures coordinates, and posts to `/api/v1/student/attendance/today`.
  2. *Upload Photo (EXIF Verified):* Allows uploading a camera-captured photo, extracts EXIF capture datetime and GPS coordinates, and posts to `/api/v1/student/attendance/today/upload`.

=== 5. Attendance History Calendar (`DailyAttendanceHistory.tsx`)
- Renders an interactive calendar mapping every calendar day of the internship to its resolved result: `PRESENT` (Green), `ABSENT` (Red), `AUTO_ABSENT` (Orange), `PENDING_MENTOR_REVIEW` (Yellow), `HOLIDAY` (Blue), and `SCHEDULED_DAY_OFF` (Light Gray).

=== 6. Weekly Diaries & Monthly Progress Reports (`/student/progress-reports`)
- Submits weekly work summaries (up to 3,000 characters) with optional report PDF attachment.
- Submits monthly milestone reports accompanied by a workplace photograph and optional institutional report PDF.


#pagebreak()


= Chapter 8 — Mentor Dashboard

== 8.1 Purpose & Mentor Responsibilities
The Mentor Dashboard (`/mentor/dashboard` and `/mentor/students`) equips faculty guides with the tools to oversee, review, and evaluate their assigned student cohort.

== 8.2 Key Workflows & Code Implementation

=== 1. Assigned Students Roster (`/mentor/students`)
- Displays all students assigned to the authenticated mentor in the current active academic session.
- Queries `mentor_student_assignments` where `mentor_user_id = principal.id and active = true`.
- Shows student name, UID, branch, company name, current workflow status, and real-time attendance percentage.

=== 2. Workplace Geofence Approval (`WorkplaceApprovalModal.tsx`)
- When a student picks a workplace location, the mentor reviews the submitted latitude, longitude, and physical address.
- The mentor verifies that the pin matches the genuine corporate office premises before granting approval (`fully_approved = true`).

=== 3. Attendance Review & Anomaly Resolution (`AttendanceReviewPanel.tsx`)
- Displays attendance submissions flagged as `PENDING_MENTOR_REVIEW` (e.g., student marked attendance outside the geofence due to client-side network drift, or submitted during an off-site client visit).
- Mentor evaluates student remarks and submitted coordinates, choosing to *Approve as PRESENT* or *Mark ABSENT*.
- Concurrency protection: Locks the attendance row with `SELECT ... FOR UPDATE` during review.

=== 4. Late Attendance Permissions (`LateAttendancePermissions.tsx`)
- When a student fails to mark attendance before the 12:00 NOON daily deadline due to genuine emergencies, the mentor can issue a single-use permission for a specific date.
- The permission is logged in `late_attendance_permissions` and `late_attendance_permission_audit`. Once used by the student, it is permanently marked as consumed.

=== 5. Weekly & Monthly Progress Reviews (`/mentor/progress`)
- *Weekly Diary Review:* Mentor reads weekly tasks performed, reviews revision history, and can *Approve* or *Reject with Reason*.
- *Monthly Report Review:* Mentor inspects monthly milestones, views the uploaded workplace photograph, and confirms or rejects the submission. Rejection triggers an instant in-app notification enabling student resubmission.


#pagebreak()


= Chapter 9 — III Cell Incharge Dashboard

== 9.1 Purpose of the Administrative Control Center
The III Cell Incharge Dashboard (`/admin/dashboard`) provides institutional leadership, Training & Placement officers, and Department Heads with end-to-end governance, compliance tracking, and automated documentation generation.

== 9.2 Key Modules & Capabilities

=== 1. Institutional KPI Overview Cards
Real-time counts aggregated across the university:
- *Total Enrolled Students:* Count of active student accounts in the session.
- *Internship Details Completed:* Students with approved company details.
- *Active / Ongoing Internships:* Students currently in their internship window ().
- *Completed Internships:* Internships whose end date has passed or signed off administratively.
- *Pending Approvals:* Count of unapproved workplaces, pending completions, and review bottlenecks.

=== 2. Student & Mentor Account Management (`/admin/accounts`)
- *Bulk Student Import:* Upload student lists via CSV/Excel, automatically generating student accounts and profile placeholders.
- *Mentor Profiles & Allocations:* Assigns faculty guides to students based on department and quota.
- *Password Resets:* Generates cryptographically secure temporary passwords and enforces password change on next login (`must_change_password = true`).

=== 3. Academic Sessions Management (`/admin/settings/academic-sessions`)
- Manages institutional cohorts (e.g., "2025-2026 Autumn Semester").
- Controls lifecycle states: `ACTIVE` (only one active session permitted at a time), `CLOSED`, and `INACTIVE`.
- Implements strict deletion pre-flight checks: Prevents deleting sessions containing registered student internships or attendance records.

=== 4. Dual Internship Petitions (`/admin/second-internship-requests`)
- Reviews applications from students requesting a second internship.
- Enforces institutional rules: First internship must be completed or near completion without academic backlogs.

=== 5. Internship Completions Center (`/admin/internship-completions`)
- *Completion Date Standardization:* Automatically assigns the registered End Date as the authoritative Completion Date for normally completed internships.
- Administrative sign-off: III Cell reviewer inspects final attendance percentage, weekly diary approvals, and monthly reports before stamping the internship as administratively approved.

=== 6. Custom Report Builder (`/admin/reports`)
- Comprehensive 5-step dynamic report generator (detailed in Chapter 15).


#pagebreak()


= Chapter 10 — Internship Registration and Lifecycle

== 10.1 Complete Lifecycle State Machine
Every registered internship transitions through a strictly defined state machine evaluated by `InternshipLifecycle.java`:

```
              +----------------------------+
              |   Student Registers Form   |
              +--------------+-------------+
                             |
                             v
              +----------------------------+
              | DETAILS_COMPLETE / ACTIVE  |
              +--------------+-------------+
                             |
         +-------------------+-------------------+
         |                   |                   |
         v                   v                   v
+------------------+ +-----------------+ +-----------------------+
|  Today < Start   | |Start <= Today   | |   Today > End Date    |
|                  | |      <= End     | |                       |
|   NOT STARTED    | |     ONGOING     | |  COMPLETED_BY_DATE    |
+------------------+ +-------+---------+ +-----------+-----------+
                             |                       |
                             | III Cell Admin Action | Administrative Review
                             v                       v
                     +---------------+       +---------------+
                     |  TERMINATED_  |       |  COMPLETED    |
                     |     EARLY     |       | (ADMIN SIGN)  |
                     +---------------+       +---------------+
```

== 10.2 State Definitions & Decision Rules
The authoritative status of an approved internship is derived using local institutional time (`Asia/Kolkata`):
1. *NOT STARTED:* Current calendar date is before the inclusive `start_date`. Student cannot mark attendance or submit weekly reports.
2. *ONGOING:* Current calendar date is between `start_date` and `end_date` inclusive, and `lifecycle_status == 'ACTIVE'`. Student marks daily attendance and submits weekly diaries.
3. *COMPLETED_BY_DATE:* Current calendar date is strictly after `end_date`. Attendance marking closes automatically. The Completion Date is definitively set to `end_date`.
4. *TERMINATED_EARLY:* Administratively terminated by the III Cell Incharge before the scheduled end date due to company closure, disciplinary action, or medical withdrawal.
5. *COMPLETED (Admin Approved):* Formally approved and signed off by the III Cell reviewer after verifying attendance percentage and diary compliance.

== 10.3 Dual Internship Architecture (Internship 1 vs Internship 2)
To allow students to complete multiple internships (e.g., Summer Research Internship followed by Final Semester Industry Internship) without database overwrites:
- Table `internship_onboarding` holds `(student_user_id, internship_number)` with a unique constraint.
- `internship_details` holds a foreign key to `onboarding_id`.
- All dependent tables (`attendance_records`, `weekly_internship_periods`, `monthly_progress_reports`, `attendance_exceptions`) store the explicit `internship_id`.
- All API queries scope records by `internship_id`, completely preventing data cross-bleeding between Internship 1 and Internship 2.

== 10.4 Administrative Early Termination & Audited Soft Deletion
Implemented in Flyway migration `V60`:
- *Early Termination:* Sets `completion_status = 'TERMINATED_EARLY'`, `terminated_at = NOW()`, `terminated_by = principal.id()`, and stores the mandatory `termination_reason`. Logs entry in `internship_lifecycle_audit`.
- *Soft Deletion:* Sets `deleted_at = NOW()` and `deleted_by = principal.id()`. The internship disappears from normal student and mentor views while retaining all historical attendance logs in the database for legal auditing.


#pagebreak()


= Chapter 11: The Attendance Subsystem — Core Architecture, Formulas & Verification

The Attendance Subsystem is the central operational core of IMS. It converts volatile physical student presence into cryptographically verified, mathematically audited academic records. This chapter deconstructs every layer: business workflows, company schedule variations, exact formulas, geofencing mathematics, Edge AI MediaPipe liveness, Drew Noakes EXIF metadata extraction, automatic 12:00 NOON absence generation, and cross-dashboard data consistency.

== 11.1 Section A — Complete End-to-End Attendance Workflow

#figure(
  align(center)[
    #rect(stroke: 0.5pt + rgb("#cbd5e1"), radius: 4pt, fill: rgb("#f8fafc"), inset: 10pt)[
      *Student Action: Opens Mark Attendance Modal (06:00 AM – 12:00 NOON IST)* \
      $arrow.b$ \
      *Hardware Verification Selection:* Option 1: Live Webcam (Edge AI) | Option 2: Upload Photo (EXIF) \
      $arrow.b$ \
      *GPS Acquisition & Geofence Check:* Haversine Distance $d <= 200.0$m and Accuracy $<= 200.0$m \
      $arrow.b$ \
      *Facial Verification:* MediaPipe Eye Aspect Ratio (EAR) Blink Detection or Camera Timestamp Match \
      $arrow.b$ \
      *Backend Transaction:* Single Source `StudentAttendanceDirectoryService.java` -> PostgreSQL Write \
      $arrow.b$ \
      *Post-Submission:* Real-Time Dashboard Synchronization across Student, Mentor, and Admin
    ]
  ],
  caption: [End-to-End Attendance Verification Pipeline]
)

=== Step-by-Step Execution Lifecycle:
1. *Eligibility Verification:*
   - The student accesses `/student/attendance/mark`.
   - The backend checks: Is the internship status `APPROVED` or `ONGOING`?
   - Is today within registered `start_date` and `end_date`?
   - Is today an applicable working day according to the company's weekly schedule (e.g. Mon–Fri vs Mon–Sat)?
   - Is today an active institutional holiday or approved company holiday?
   - Has attendance already been recorded for today? (Enforced by PostgreSQL compound unique index `(internship_id, attendance_date)`).
2. *Verification Mode Execution:*
   - *Mode A (Live Camera & Edge AI):* Stream starts -> MediaPipe 468-point face mesh tracks eye landmarks in WebAssembly -> Detects natural blink ($"EAR" < 0.20$ and rebound $> 0.25$) -> Captures frame.
   - *Mode B (Photo Upload & EXIF Extraction):* Student uploads original image -> Backend Drew Noakes `metadata-extractor` parses camera shutter timestamp and embedded hardware GPS tags -> Matches against attendance date and office location.
3. *Physical Location Verification (GPS Geofencing):*
   - Browser acquires latitude, longitude, and accuracy via HTML5 Geolocation API.
   - Calculates the great-circle distance $d$ between student GPS and approved office coordinates.
   - Evaluates: Is $d <= 200.0$m and accuracy $<= 200.0$m?
4. *Server-Side Processing & Persistence:*
   - If distance $<= 200.0$m and face/EXIF verified -> Status = `PRESENT`, Verification = `LOCATION_VERIFIED`.
   - If distance $> 200.0$m -> Status = `PENDING_MENTOR_REVIEW`, Reason = `GPS_DISTANCE_EXCEEDED` ($d$ meters recorded).
   - If time $> 12:00$ NOON without prior submission -> System Cron records `ABSENT`, Verification = `SYSTEM_AUTOMATIC`.
5. *Mentor Audit & Override:*
   - Mentors view flagged entries with Leaflet map pinpointing student location vs office geofence.
   - Mentor can approve legitimate exceptions (e.g. client site visit) or reject fraudulent submissions.

== 11.2 Section B — Company-Specific Working Schedules & Daily Exceptions

=== 1. Why Hardcoded Monday–Friday Logic Fails
Many engineering students intern in manufacturing plants, media agencies, startup incubators, or construction sites operating on 6-day (Monday–Saturday) or non-standard schedules.
If a system hardcodes Monday–Friday:
- Saturday submissions are rejected or dropped as invalid.
- Attendance percentages for 6-day students are falsely calculated against a 5-day denominator, producing impossible percentages ($> 100%$).
- Auto-absence jobs inappropriately penalize students on company-specific non-working weekdays (e.g. Tuesday off in retail/hospitals).

=== 2. Implementation in Registration & Storage
In `internship_details`:
- `working_days_per_week`: Integer representing weekly work days (e.g. 5, 6, 7).
- `working_days_list`: String array or comma-separated list of active days: `["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"]`.

=== 3. Daily Attendance Exceptions (`attendance_exceptions` table)
Daily exceptions override the standard weekly schedule for specific calendar dates:
#table(
  columns: (1fr, 1.2fr, 2.5fr),
  fill: (col, row) => if row == 0 { rgb("#1e293b") } else if calc.even(row) { rgb("#f8fafc") } else { white },
  stroke: (col, row) => if row == 0 { none } else { 0.5pt + rgb("#cbd5e1") },
  inset: 7pt,
  table.header([*Exception Type*], [*Target Day*], [*Impact on Attendance Calculation*]),
  [`COMPANY_HOLIDAY`],
  [Scheduled Workday (e.g. Diwali on Wed)],
  [Converts regular working day to non-working holiday. No attendance required; expected working days reduced by 1. Auto-absence disabled.],
  [`EXTRA_WORKDAY`],
  [Scheduled Non-Workday (e.g. Urgent Sunday)],
  [Converts regular off-day into an expected working day. Attendance must be marked; expected working days increased by 1.]
)

== 11.3 Section C — Complete Mathematical Attendance Formulas

=== 1. Authoritative Source of Truth
The definitive calculation engine resides in `StudentAttendanceDirectoryService.java` in the method:
`public Totals totals(List<AttendanceRecord> records, InternshipDetails fallbackInternship)`

All three dashboards (Student, Mentor, and III Cell) invoke this exact service, guaranteeing numerical identity across the entire system.

=== 2. Mathematical Formulas & Variable Definitions
#table(
  columns: (1.5fr, 2.5fr),
  fill: (col, row) => if row == 0 { rgb("#1e293b") } else if calc.even(row) { rgb("#f8fafc") } else { white },
  stroke: (col, row) => if row == 0 { none } else { 0.5pt + rgb("#cbd5e1") },
  inset: 7pt,
  table.header([*Metric Name*], [*Exact Mathematical Definition*]),
  [1. Total Internship Days], [$D_"total" = D_"end" - D_"start" + 1$ (Inclusive calendar span)],
  [2. Applicable Working Days], [$D_"working" = sum [d in "Schedule" and d in.not "Holidays" and d in.not "Leaves"]$],
  [3. Submitted Days], [$D_"submitted" =$ Count of distinct dates student submitted attendance],
  [4. Present Days], [$D_"present" =$ Resolved PRESENT records on scheduled or extra workdays],
  [5. Absent Days], [$D_"absent" =$ Resolved ABSENT records (including auto-absences)],
  [6. Pending Review Days], [$D_"pending" =$ Records awaiting mentor geofence/photo review],
  [7. Approved Holidays], [$D_"holidays" =$ Institutional college holidays + approved company holidays],
  [8. Approved Extra Days], [$D_"extra" =$ Non-schedule days worked under approved extra workday exceptions],
  [9. Resolved Total Days], [$D_"evaluated" = D_"present" + D_"absent"$],
  [10. Attendance Percentage], [$"Percentage" = (D_"present" times 100) / D_"evaluated"$ (Rounded half-up to 1 decimal place)]
)

=== 3. Numerical Worked Example (Step-by-Step)
*Scenario:*
- Student: Bismeet Kukreja | Company: IT Solutions Ltd.
- Start Date: 1 November 2026 | End Date: 30 November 2026
- Schedule: Monday to Saturday (6-day work week; Sunday off).
- Evaluation Date: 30 November 2026 (Full month evaluated).

*Breakdown of Days:*
- Total calendar days: $30 - 1 + 1 = 30$ days.
- Sundays (Scheduled Off): 5 days (1, 8, 15, 22, 29 Nov).
- Scheduled Weekdays (Mon–Sat): 25 days.
- Institutional Holidays: 14 Nov (Diwali, Saturday).
- Approved Company Holiday Exception: 25 Nov (Local foundation day, Wednesday).
- Student Approved College Leave: 10 Nov (Tuesday).

*Expected Working Days Calculation:*
$ D_"working" = 25 - 1 " (Diwali)" - 1 " (Company Holiday)" - 1 " (College Leave)" = 22 " days" $

*Student's Actual Submissions & Records:*
- Student submitted attendance on 20 scheduled working days: Verified `PRESENT`.
- Student worked on Sunday, 22 Nov (Approved Extra Workday): Verified `PRESENT`.
- Student was sick on 12 Nov (Thursday) and did not submit: Automatic `ABSENT`.
- Student submitted on 18 Nov outside geofence: `PENDING_MENTOR_REVIEW`.
- Student submitted on holiday (25 Nov): Excluded from evaluated denominator.

*Final Aggregation Result:*
- $D_"submitted" = 20 + 1 + 1 + 1 = 23$ days.
- $D_"present" = 20 + 1 = 21$ days.
- $D_"absent" = 1$ day.
- $D_"pending" = 1$ day.
- $D_"evaluated" = 21 + 1 = 22$ days.
- $"Attendance Percentage" = (21 times 100) / 22 = 95.4545... -> bold(95.5%)$.

== 11.4 Section D — GPS Geofencing & The Haversine Formula

=== 1. Why Euclidean Distance is Mathematically Invalid
The Earth is an oblate spheroid, not a flat 2D plane. Euclidean distance ($d = sqrt((x_2 - x_1)^2 + (y_2 - y_1)^2)$) produces massive distortions because lines of longitude converge at the poles (1 degree of longitude is 111 km at the Equator, but 0 km at the North Pole).

=== 2. The Haversine Derivation
The Haversine formula calculates the great-circle distance between two points on a sphere of radius $R$:
$ R = 6,371,000 " meters (Earth Mean Radius)" $

*Step 1: Convert coordinates from degrees to radians:*
$ phi_1 = "lat"_1 times pi / 180, quad phi_2 = "lat"_2 times pi / 180 $
$ Delta phi = phi_2 - phi_1, quad Delta lambda = ("lon"_2 - "lon"_1) times pi / 180 $

*Step 2: Compute square of half the chord length ($a$):*
$ a = sin^2((Delta phi) / 2) + cos(phi_1) dot cos(phi_2) dot sin^2((Delta lambda) / 2) $

*Step 3: Constrain $a in [0, 1]$ and compute angular distance ($c$):*
$ c = 2 dot "atan2"(sqrt(a), sqrt(1 - a)) $

*Step 4: Compute surface distance ($d$):*
$ d = R dot c = 6,371,000 dot c $

=== 3. Concrete Numerical Geofence Verification Example
- *Approved Office Coordinates (Nagpur IT Park):*
  Latitude $phi_2 = 21.125500 degree$, Longitude $lambda_2 = 79.052000 degree$
  Geofence Radius = $200.0$ meters.
- *Student Device Reported Coordinates:*
  Latitude $phi_1 = 21.126400 degree$, Longitude $lambda_1 = 79.053100 degree$
  GPS Accuracy = $15.0$ meters.

*Step-by-Step Calculation:*
- $Delta phi = (21.125500 - 21.126400) times (pi / 180) = -1.570796 times 10^(-5)$ rad.
- $Delta lambda = (79.052000 - 79.053100) times (pi / 180) = -1.919862 times 10^(-5)$ rad.
- $sin^2((Delta phi) / 2) = 6.1685 times 10^(-11)$.
- $cos(phi_1) = 0.932782, quad cos(phi_2) = 0.932788$.
- $sin^2((Delta lambda) / 2) = 9.21468 times 10^(-11)$.
- $a = 6.1685 times 10^(-11) + (0.932782 dot 0.932788 dot 9.21468 times 10^(-11)) = 1.41864 times 10^(-10)$.
- $c = 2 dot "atan2"(sqrt(1.41864 times 10^(-10)), sqrt(1)) = 2.382134 times 10^(-5)$ rad.
- $d = 6,371,000 times 2.382134 times 10^(-5) = bold(151.77 " meters")$.

*Verification Decision:*
- Calculated Distance $d = 151.77"m" <= 200.0"m"$ (PASS).
- GPS Accuracy $15.0"m" <= 200.0"m"$ (PASS).
- Status: `LocationVerificationStatus.VERIFIED` -> Evaluated as `PRESENT`.

== 11.5 Section E — Edge AI & Image/EXIF Metadata Processing

=== 1. Live In-Browser Edge AI Liveness (Google MediaPipe)
- *Technology:* `@mediapipe/tasks-vision` running in WebAssembly (WASM).
- *Mechanism:* Tracks 468 3D facial landmarks directly on the client's device.
- *Eye Aspect Ratio (EAR) Blink Formula:*
  $ "EAR" = (norm(p_2 - p_6) + norm(p_3 - p_5)) / (2 dot norm(p_1 - p_4)) $
  - Open eye: $"EAR" approx 0.30$.
  - Blink: $"EAR"$ drops below $0.20$ and rebounds above $0.25$ within 400ms.
- *Privacy & Latency:* The biometric video stream never leaves the student's browser. Only a cryptographically signed verification proof token is transmitted upon confirmed blink.

=== 2. Upload Photo with EXIF Metadata Extraction
For low-bandwidth environments, students can upload a camera photo. IMS validates presence using binary EXIF tags (`PhotoMetadataExtractor.java` via Drew Noakes metadata library):
- `ExifSubIFDDirectory.TAG_DATETIME_ORIGINAL`: Shutter timestamp. Must match current attendance date.
- `GpsDirectory.TAG_DEST_LATITUDE` / `TAG_DEST_LONGITUDE`: Hardware GPS tags embedded by camera sensor. Must satisfy Haversine radius $<= 200$m.

== 11.6 Section F — Automatic Daily Absence Processing (12:00 NOON Cutoff)

=== 1. The Scheduled Job Architecture
A Spring Boot background cron job runs daily at 12:00 NOON in the `Asia/Kolkata` timezone:
```java
@Scheduled(cron = "0 0 12 * * ?", zone = "Asia/Kolkata")
@Transactional
public void processDailyAbsences() { ... }
```

=== 2. Execution Logic:
1. Evaluates today's local date in `Asia/Kolkata`.
2. Queries all internships with status `ONGOING`.
3. Checks if today is an applicable working day (schedule check, holiday check, leave check).
4. For any student without a recorded attendance record by 12:00 NOON:
   - Inserts record: status = `ABSENT`, type = `AUTO_ABSENT`, verification = `SYSTEM_AUTOMATIC`.
5. *Self-Purge Mechanism:* If an approved Late Attendance Permission or Mentor Override is subsequently granted, the system soft-deletes or updates the automatic absence record, preventing duplicate records.

== 11.7 Section G — Cross-Dashboard Attendance Consistency

=== Root Cause of Historical Divergence:
In early iterations, three separate controllers performed custom SQL `COUNT` queries:
- Student dashboard counted all records without checking internship ID.
- Mentor dashboard counted unapproved submissions as absences.
- Admin dashboard computed calendar weeks assuming Monday–Friday.

=== The Unified Solution:
All dashboards now route through `StudentAttendanceDirectoryService.java`:
```java
public Totals calculateAttendanceTotals(Long internshipId) {
    List<AttendanceRecord> records = attendanceRepository.findByInternshipId(internshipId);
    InternshipDetails internship = internshipRepository.findById(internshipId).orElseThrow();
    return totals(records, internship);
}
```
This guarantees identical numerical values across Student, Mentor, and Administrator interfaces.


#pagebreak()


= Chapter 12 — Weekly and Monthly Progress Reports

== 12.1 Weekly Progress Diaries (`WeeklyProgressService.java`)
Weekly reporting enforces continuous learning reflection. Unlike simple blog posts, IMS links weekly reports to pre-calculated academic periods:

=== 1. Weekly Period Calculation
When an internship is registered, IMS pre-calculates inclusive 7-day calendar slices:
- *Formula for Total Weeks:*
$ "totalWeeks" = ceil(("endDate" - "startDate" + 1) / 7) $
- Every week begins on day $(i - 1) times 7 + "startDate"$.
- Week 1: Day 1 to Day 7.
- Week 2: Day 8 to Day 14.
- *Final Week Truncation:* The final week period end is truncated to match the exact `endDate` of the internship, even if it contains fewer than 7 days.

=== 2. Worked Example with Odd Start Date
- Start Date: Wednesday, 5 November 2026
- End Date: Tuesday, 25 November 2026 (21 total days)
- Weeks: $ceil(21 / 7) = 3$ weeks.
  - Week 1: Wed 5 Nov 2026 to Tue 11 Nov 2026 (7 days)
  - Week 2: Wed 12 Nov 2026 to Tue 18 Nov 2026 (7 days)
  - Week 3: Wed 19 Nov 2026 to Tue 25 Nov 2026 (7 days)
If End Date was Friday, 28 Nov 2026 (24 days, $ceil(24/7) = 4$ weeks):
  - Week 4 begins Wed 26 Nov and ends on Fri 28 Nov (3 days, truncated to `endDate`).

=== 3. Diary Submission & Rejection Workflow
- Student enters work description (1 to 3,000 characters) and can optionally attach an official weekly PDF report.
- Mentor reviews the entry:
  - *Approve:* Status becomes `APPROVED`. Locked from further edits.
  - *Reject:* Mentor enters a mandatory explanation (1 to 1,000 characters). Status becomes `REJECTED`. The student receives a notification, revises their draft, and resubmits.
- *Immutable Revision Audit:* Every submission, approval, and rejection is recorded in `weekly_progress_events` with revision number, actor ID, timestamp, and notes.

== 12.2 Monthly Milestone Reports (`MonthlyProgressService.java`)
Monthly reports capture high-level deliverables and verified workplace photographs:
- Calculated on an anniversary monthly cycle (e.g., Month 1 = 1 Nov to 30 Nov; Month 2 = 1 Dec to 31 Dec).
- *Workplace Photograph Requirement:* Enforces upload of an unedited JPG/PNG photograph taken at the company workspace (max 20MB). The backend validates image integrity and stores the file in `storage/` using a cryptographic content key.
- *Institutional PDF Generation (Apache PDFBox):* Generates a downloadable milestone document including college emblem, student details, company metadata, monthly achievements, and embedded workplace photograph.


#pagebreak()


= Chapter 13 — Opportunities & Student Skill Matching

== 13.1 Corporate Opportunity Management
The III Cell Incharge posts verified corporate internships (`/admin/opportunities`):
- Role Title, Organization Name, Location, Stipend per Month, Internship Mode (Physical, Online, Hybrid).
- Eligibility Criteria: Eligible Academic Branches, Minimum Semester, and Minimum CGPA cutoff.
- Technical Criteria: Mandatory *Required Skills* and Optional *Preferred Skills*.

== 13.2 Deterministic Skill-Matching Engine
Rather than relying on opaque third-party scoring algorithms, IMS uses a transparent, deterministic matching engine in `OpportunityMatchingService.java`:

=== Matching Formula:
$ "matchScore" = (| "StudentSkills" inter "RequiredSkills" |) / (| "RequiredSkills" |) times 100 $

=== Numerical Worked Example:
An opportunity for "Backend Cloud Developer" lists:
- *Required Skills (5):* `Java`, `Spring Boot`, `PostgreSQL`, `Docker`, `Git`.
- *Preferred Skills (2):* `Kubernetes`, `AWS`.

*Student A's Profile:*
- Extracted Skills: `Java`, `Spring Boot`, `PostgreSQL`, `Git`, `React`.
- Matched Required Skills: 4 (`Java`, `Spring Boot`, `PostgreSQL`, `Git`).
- Missing Required Skills: 1 (`Docker`).
- Matched Preferred Skills: 0.
$$"matchScore} = <=ft(\\frac{4}{5}) times 100 = bold(80.0%}$$

*Eligibility Gate:*
Separately evaluates: Does Student A meet the minimum CGPA (e.g., $8.2 >= 7.5$) and Branch requirement? If both score and criteria match, the candidate is flagged as `STRONG_MATCH` and ranked on the administrative talent roster.


#pagebreak()


= Chapter 14 — Resume Analyzer and AI Service

== 14.1 Microservice Architecture (`ai-service/`)
The AI microservice operates as an independent daemon on port 8000:
- Framework: Node.js 22 + Fastify 5.6.
- In-memory execution: Eliminates external cloud dependencies (e.g., OpenAI or AWS Comprehend), guaranteeing 100% data privacy and zero API bills for universities.

== 14.2 Resume Parsing Pipeline
1. *Text Extraction:* `resume-extract` extracts raw strings and text blocks from uploaded PDF or Microsoft Word DOCX resumes.
2. *Named Entity Recognition (NER):* Loads the quantized transformer model `oksomu/resume-ner` using `@huggingface/transformers` ONNX Runtime. The model tokenizes the text and performs classification:
   - `B-SKILL` / `I-SKILL`: Technical skills and tools.
   - `B-DEGREE` / `I-DEGREE`: Educational qualifications.
   - `B-ORG`: Companies and institutional colleges.
3. *Skill Normalization Dictionary (`canonicalSkills`):*
   Raw extracted strings are mapped to standardized industry labels:
   - `py`, `python3` $->$ `Python`
   - `springboot`, `spring-boot` $->$ `Spring Boot`
   - `postgres`, `psql` $->$ `PostgreSQL`
   - `reactjs`, `react-js` $->$ `React`
4. *Semantic Opportunity Embedding:*
   Loads `onnx-community/all-MiniLM-L6-v2-ONNX` to generate 384-dimensional dense semantic vectors for job descriptions, enabling semantic similarity matching between resume project experience and opportunity specifications.


#pagebreak()


= Chapter 15 — Reporting and Analytics

== 15.1 Quick Reports
The III Cell Reports Center provides immediate one-click institutional rosters:
- Student Directory with Attendance Statistics.
- Unassigned Students (students lacking a faculty mentor).
- Pending Completions (internships completed by date awaiting administrative sign-off).
- Mode-wise distribution (Physical vs Online vs Hybrid).

== 15.2 The 5-Step Custom Report Builder (`/admin/reports`)
The Custom Report Builder empowers administrators to construct ad-hoc institutional reports without writing raw SQL queries.

```
+------------------------------------------------------------------------+
|                   5-STAGE CUSTOM REPORT WIZARD                         |
|                                                                        |
|  [Stage 1: Title, Session & Scope]                                     |
|  - Report Title: "Final Year Physical Attendance Audit"               |
|  - Session: 2025-2026 Autumn                                           |
|  - Scope: INTERNSHIP (Internship level) vs STUDENT (Student level)     |
|                                                                        |
|  [Stage 2: Select Columns]                                             |
|  - Multi-select from 30+ catalog fields: Student Name, UID, Company,   |
|    Mode, Working Days, Present Days, Absent Days, Attendance %        |
|                                                                        |
|  [Stage 3: Apply Filters]                                              |
|  - Add dynamic predicates with operators: EQUALS, CONTAINS, GT, LT     |
|  - Combine via AND / OR logic (e.g. Mode = PHYSICAL and Attendance < 75)|
|                                                                        |
|  [Stage 4: Group & Sort]                                               |
|  - Group By: Company Name, Branch, or Faculty Mentor                   |
|  - Sort Order: Student Name ASC, Attendance % DESC                     |
|                                                                        |
|  [Stage 5: Preview & Multi-Format Export]                              |
|  - Paginated on-screen table preview                                  |
|  - Download Institutional PDF (via Apache PDFBox)                     |
|  - Download Microsoft Excel Workbook .xlsx (via Apache POI)           |
|  - Download Plain CSV (Streaming NamedParameterJdbcTemplate)          |
+------------------------------------------------------------------------+
```

== 15.3 Export Implementations
- *Excel XLSX (`DashboardReportWriter.java`):* Employs Apache POI to construct stylized workbooks with colored headers, bold font styles, auto-sized columns, and formula cells.
- *PDF Export (`DashboardReportPdfWriter.java`):* Draws structured tabular pages with university branding, running headers, and page counts.


#pagebreak()


= Chapter 16 — Notifications

== 16.1 Notification Architecture
IMS implements an internal, event-driven notification hub (`NotificationService.java`):
- Stored in PostgreSQL table `notifications` (`user_id`, `type`, `title`, `message`, `link_url`, `read_status`, `created_at`).
- Triggered automatically whenever key academic events occur:
  - Student submits weekly log $->$ Mentor receives review request.
  - Mentor approves or rejects progress report $->$ Student notified immediately.
  - Mentor grants late attendance permission $->$ Student alerted to submit before midnight.
  - Admin posts a high-matching opportunity $->$ Qualified students notified.

== 16.2 In-App Notification Center
- Header navigation bell icon indicates unread counts in real-time.
- Clicking any notification deep-links directly to the specific record (e.g., `/student/progress-reports?tab=weekly#week-12`).
- Supports mark-as-read and mark-all-read operations.


#pagebreak()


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


#pagebreak()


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


#pagebreak()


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


#pagebreak()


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


#pagebreak()


= Chapter 21 — System Design and Engineering Decisions

== 21.1 Architectural Trade-Off Analysis

=== 1. Why a Layered Monolith with an AI Sidecar?
- *Option A: Fully Distributed Microservices (Auth, Attendance, Reports, Notifications, AI as separate microservices):* \
  _Rejected:_ High operational complexity, distributed transaction failures, two-phase commit overhead, and network latency between services for relational checks.
- *Option B: Pure Monolith (Java ML inside JVM):* \
  _Rejected:_ JVM-based deep learning libraries (DL4J) are heavy, difficult to maintain, and poorly suited for modern Hugging Face tokenizers.
- *Selected: Core Spring Boot Monolith + Node.js AI Sidecar:* \
  Combines the best of both worlds: Spring Boot guarantees robust ACID database transactions, while the Node.js Fastify service excels at asynchronous ONNX transformer inference without blocking the core web thread pool.

=== 2. Relational PostgreSQL vs NoSQL (MongoDB)
- Attendance and academic evaluations represent high-integrity institutional contracts.
- Relational foreign keys prevent orphan attendance records if a student account is removed.
- Check constraints ensure `working_days_per_week` is between 1 and 7 and `completion_status` matches valid workflow states.
- PostgreSQL JSONB is used judiciously for flexible metadata (e.g., custom report query parameters).

=== 3. In-Browser Edge AI vs Server-Side Video Processing
- *Server-Side Video Streaming:* Streaming webcam video from 1,000 concurrent students to the university server at 9:00 AM would require massive GPU bandwidth, high cloud server costs, and raise severe student data privacy concerns.
- *Edge AI (MediaPipe WASM):* Runs locally on the client's CPU via WebAssembly. Zero video bytes leave the device. The server only receives the verified timestamp and GPS coordinates, slashing bandwidth by 99.8%.

== 21.2 Performance Optimizations

=== 1. Eliminating Hibernate's N+1 Query Problem
When querying lists of 200 students with their associated profiles, naive JPA executes 1 initial query plus 200 individual queries for student profiles ($N+1$).
IMS resolves this using JPA `@EntityGraph`:
```java
@EntityGraph(attributePaths = {"studentProfile", "studentAccount"})
List<User> findAllByRole(Role role);
```
Hibernate transforms this into a single `LEFT OUTER JOIN`, reducing query execution time from 850ms to 18ms.

=== 2. Composite Database Indexes
To accelerate attendance aggregation and report queries across millions of rows, composite indexes were established:
- `CREATE INDEX idx_attendance_internship_date ON attendance_records(internship_id, attendance_date);`
- `CREATE INDEX idx_attendance_exceptions_internship ON attendance_exceptions(internship_id, status);`


#pagebreak()


= Chapter 22 — Problems Encountered and Solutions

This chapter documents real engineering challenges faced during project development and their exact resolutions.

== Case Study 1: The Missing Table Alias in Weekly Progress Queries
- *Problem:* Admin and Mentor progress pages (`/admin/progress?tab=weekly` and `/mentor/progress`) threw HTTP 500: `"An unexpected error occurred while processing your request."`
- *Root Cause:* In `WeeklyProgressService.java`, the helper method `weeks(String scope, Object... args)` runs two distinct SQL queries: Query 1 joins `weekly_progress_events` with periods and details; Query 2 joins `weekly_internship_periods` with `weekly_progress_reports r`. When `scope` was updated to filter by `r.period_id is not null`, Query 1 threw `PSQLException: ERROR: missing FROM-clause entry for table "r"` because `r` was absent from its `FROM` clause.
- *Solution:* Added `left join weekly_progress_reports r on r.period_id = p.id` to Query 1, and restored `monitoring()` query scope to use existing active-user and mentor-assignment predicates without invalid table references.
- *Technical Lesson:* Always inspect every query that shares a dynamic `WHERE` scope string to ensure all referenced table aliases exist in their respective `FROM` clauses.

== Case Study 2: H2 Database Syntax Incompatibilities in Flyway Migrations
- *Problem:* Backend unit test suites failed with `FlywayException: Script V59__internship_working_schedule_and_exceptions.sql failed`.
- *Root Cause:* Migration V59 used compound `ALTER TABLE ... ADD COLUMN ..., ADD COLUMN ...` and PostgreSQL-specific `ON CONFLICT DO NOTHING` inside an `INSERT ... SELECT`. H2 database in test mode rejects compound `ADD COLUMN` and `ON CONFLICT` syntax with subqueries.
- *Solution:* Split the `ALTER TABLE` into two standalone statements and converted `ON CONFLICT` into standard ANSI `WHERE NOT EXISTS (...)`.
- *Technical Lesson:* Use ANSI standard SQL in shared Flyway migrations so both development H2 in-memory test databases and production PostgreSQL engines execute seamlessly.

== Case Study 3: Attendance Count Discrepancies
- *Problem:* Mentor Attendance displayed 38 total days with only 2 Present and 36 Absent, despite attendance history showing multiple approved Present entries.
- *Root Cause:* Absent days were being incremented for non-working weekend dates, and independent services were aggregating attendance with conflicting date filters.
- *Solution:* Standardized on `StudentAttendanceDirectoryService.totals()` as the single institutional source of truth, enforcing that `ABSENT` is only counted on scheduled working days, and `PRESENT` is awarded on working days or approved extra workdays.

== Case Study 4: Spring Boot Dependency Injection Startup Failure
- *Problem:* Backend startup crashed with `BeanInstantiationException: Failed to instantiate AttendanceSubmissionService: No default constructor found`.
- *Root Cause:* Multiple constructors were added during feature development without explicit `@Autowired` annotations, causing Spring's reflection resolver to fail to choose the primary constructor.
- *Solution:* Consolidated constructors and tagged the primary constructor with `@Autowired`.


#pagebreak()


= Chapter 23 — Limitations and Future Scope

== 23.1 Current System Limitations
1. *Hardware / Browser Permission Dependency:* Geolocation and camera access require student browser permissions. If a device has broken GPS hardware or blocks permissions, attendance cannot be automatically validated.
2. *Single Institution Tenancy:* The current database schema is designed for a single university. Multi-college clustering requires adding an `institution_id` partition key across all tables.
3. *Simulated Notifications:* Notifications are delivered in-app. SMS or WhatsApp gateway integrations are not yet wired to live telecommunication APIs.

== 23.2 Future Engineering Roadmap
1. *Cross-Platform Mobile App (React Native):* A native mobile application utilizing background geofencing and device biometrics (FaceID / Fingerprint) to completely eliminate browser camera constraints.
2. *Automated University Transcript Generator:* Direct integration with the university's Examination Board ERP to push final approved internship credits directly into the student's degree grade card.
3. *Corporate Supervisor Portal:* A dedicated lightweight web dashboard allowing external company HR managers and industry guides to review and sign off on monthly student evaluations with one click.


#pagebreak()


= Chapter 24: Comprehensive Viva & Technical Interview Question Bank

This chapter provides an exhaustive repository of *150+ real-world viva, project evaluation, and technical interview questions* derived directly from the Internship Management System (IMS) codebase and architecture. Every question is accompanied by an in-depth, technically rigorous, yet easy-to-understand explanation that equips you to defend the project before college external examiners, senior architects, and engineering interviewers.

== Category 1: Project Overview & Architecture (10 Questions)

=== Q1.1: What is the core problem that IMS solves, and why is an Excel sheet or Google Form insufficient?
*Answer:*
Traditional internship tracking relies on spreadsheets, Google Forms, or email threads. This approach suffers from five critical failure modes:
1. *Zero Verification of Attendance:* Students can claim they attended an internship office while actually being at home or on vacation. IMS enforces cryptographic Edge AI facial blink detection and strict mathematical GPS Haversine radius validation ($<= 200$m).
2. *Data Fragmentation & Desynchronization:* Mentors, departmental coordinators (III Cell), and students maintain divergent records. IMS provides a single source of truth across PostgreSQL with automated status reconciliation.
3. *Time-Theft & Retrospective Fabrication:* In manual systems, students submit a semester's worth of logbooks in the final week. IMS enforces daily cutoffs (12:00 NOON IST), locking previous days and automatically generating institutional absence records for non-submissions.
4. *Accreditation Compliance Nightmare:* NBA (National Board of Accreditation) and NAAC audits require tamper-evident attendance records, verified progress reports, and industry feedback. IMS maintains immutable audit logs and generates institutional PDF dossiers.
5. *Administrative Overhead:* Manually calculating working days, holidays, leaves, and attendance percentages across hundreds of students with different company workweeks (5-day vs 6-day) is mathematically error-prone. IMS automates calendar matrix calculations natively.

=== Q1.2: Explain the high-level architecture of IMS. Why did you choose a 3-tier architecture with an AI microservice?
*Answer:*
IMS employs a hybrid architectural pattern:
- *Tier 1 (Presentation):* Next.js 16 with React 19, TypeScript 5.8, and Tailwind CSS 4.1. It handles responsive UI rendering, client-side WebAssembly face mesh landmark tracking, and Leaflet interactive geofencing.
- *Tier 2 (Core Business Logic & Data Access):* Spring Boot 3.4.5 enterprise monolith running Java 17 LTS, secured by Spring Security 6 with stateless JWTs, Hibernate 6 JPA, and Flyway database migrations.
- *Tier 3 (Relational Persistence):* PostgreSQL 15+ relational database enforcing strict foreign keys, composite indexes, check constraints, and transactional consistency.
- *Sidecar Microservice (AI & NLP):* Node.js 22 + Fastify 5.6 microservice running ONNX Runtime Hugging Face Transformers (`oksomu/resume-ner` and `onnx-community/all-MiniLM-L6-v2-ONNX`).

*Why this design?*
Running heavy machine learning inference and tensor mathematics inside the JVM introduces large native memory overhead (JNI), garbage collection pauses, and startup latency. Isolating resume NER and semantic vector embeddings into a lightweight Fastify Node.js sidecar protects the core Spring Boot application's heap and enables independent scaling.

=== Q1.3: What are the three primary user roles in IMS, and what are their distinct responsibilities?
*Answer:*
1. *ROLE_STUDENT:* Registers internships, marks daily GPS/Edge AI attendance, logs daily tasks, submits weekly and monthly progress reports with site photographs, applies for company opportunities, and parses resumes.
2. *ROLE_MENTOR:* College faculty member assigned to a batch of students. Reviews and approves workplace GPS coordinates, monitors daily attendance in real time, approves or rejects late attendance permission requests, grades progress reports with rubric feedback, and monitors at-risk students.
3. *ROLE_ADMIN (III Cell Incharge):* Institutional administrator overseeing industry relations. Configures academic sessions, approves or terminates internships, manages mentor-student allocations, posts placement and internship opportunities, designs multi-criteria institutional reports, and exports official compliance dossiers (PDF/Excel/CSV).

=== Q1.4: How does IMS ensure backward compatibility and database schema evolution over time?
*Answer:*
IMS uses *Flyway Migration Engine* (`flyway-core`). Database migrations are versioned sequentially from `V1__init_schema.sql` through `V60__update_attendance_records.sql`.
- Every migration is an immutable SQL script stored in `src/main/resources/db/migration/`.
- On application boot, Flyway checks the `flyway_schema_history` table in PostgreSQL.
- It calculates an MD5/SHA-256 checksum of each migration script. If a historical script has been modified, the boot fails immediately to prevent schema drift.
- Flyway runs pending migrations inside a database transaction, guaranteeing that partial schema updates never leave the database in an inconsistent state.

=== Q1.5: How do the frontend and backend communicate, and how is network latency minimized?
*Answer:*
Communication is purely RESTful over HTTPS, exchanging JSON payloads. Latency is minimized through:
1. *HTTP Connection Keep-Alive and Pooling:* Reusing underlying TCP sockets.
2. *Next.js Server-Side Proxying & Edge Optimization:* Assets and bundles are compiled with Turbopack and chunk-split.
3. *Stateless Bearer JWTs:* Eliminates backend session store lookups (e.g., Redis or database session table queries) on every request.
4. *Selective Entity Graphs (`@EntityGraph`):* JPA endpoints fetch joined records in a single SQL query, preventing multiple HTTP/SQL round-trips.

=== Q1.6: What design patterns are used in the backend Spring Boot codebase?
*Answer:*
1. *Controller-Service-Repository Pattern (Layered Architecture):* Decouples HTTP handling, business logic, and database access.
2. *Data Transfer Object (DTO) Pattern:* Shields JPA entities from direct external exposure, preventing mass-assignment security vulnerabilities.
3. *Builder Pattern:* Used via Lombok `@Builder` for constructing complex immutable domain objects and API responses.
4. *Strategy / Provider Pattern:* Implemented in the Attendance verification pipeline, supporting both `EDGE_AI` (real-time camera) and `PHOTO_UPLOAD` (EXIF metadata verification).
5. *Observer / Event-Driven Pattern:* Spring `ApplicationEventPublisher` decouples notification generation (e.g., Attendance Marked -> Push Notification Created) from the core transactional write.
6. *Template Method Pattern:* Used by Spring's `JdbcTemplate` and Spring Data JPA internally for database resource management.

=== Q1.7: What is the purpose of the III Cell in an engineering institution?
*Answer:*
The *Industry Institute Interaction (III) Cell* (also referred to as the Training and Placement Cell or Internship Bureau) is the official institutional liaison between academia and industry. Its mandate includes:
- Vetting the authenticity and learning outcomes of company internships.
- Ensuring compliance with AICTE (All India Council for Technical Education) guidelines, which mandate minimum internship credits for undergraduate engineering degrees.
- Allocating faculty mentors to monitor student progress in industrial environments.
- Gathering industry supervisor feedback to assess Course Outcomes (COs) and Program Outcomes (POs) for NBA accreditation.

=== Q1.8: Why did you choose PostgreSQL over MongoDB or MySQL?
*Answer:*
1. *ACID Transactions & Financial-Grade Data Integrity:* Internship records, attendance submissions, and grade allocations require strict consistency. MongoDB's eventual consistency model risks race conditions in attendance cutoffs.
2. *Complex Relational Constraints:* IMS has over 20 interrelated tables with foreign key cascades, unique compound indexes (e.g., `(internship_id, attendance_date)` to prevent duplicate daily check-ins), and database-level `CHECK` constraints.
3. *Advanced JSONB Capabilities:* PostgreSQL provides native binary JSON support (`jsonb`), allowing IMS to store flexible dynamic structures (such as resume skill maps and report rubrics) while indexing them using GIN indexes.
4. *Mature Date/Time Arithmetic:* PostgreSQL provides robust `TIMESTAMPTZ` and `INTERVAL` calculations critical for timezone-aware (Asia/Kolkata) institutional scheduling.

=== Q1.9: What happens if the AI Microservice goes down? Does the entire IMS stop working?
*Answer:*
*No.* The system is designed with *graceful degradation (fault tolerance)*:
- Core operations—student logins, GPS attendance check-in, mentor reviews, progress report submissions, and admin exports—operate entirely on the Spring Boot backend and PostgreSQL.
- Only features requiring ML inference (Resume PDF skill extraction and semantic job matching) depend on the Fastify sidecar.
- If the AI service is unreachable, Spring Boot's HTTP client catches the connection timeout / 503 error, logs a warning, and returns a user-friendly error ("AI Parsing Service temporarily unavailable, manual skill entry enabled") without crashing the JVM or blocking the user.

=== Q1.10: How does IMS handle timezones? Why is UTC not used exclusively for attendance decisions?
*Answer:*
In distributed systems, servers typically store UTC timestamps. However, institutional attendance operates on *local calendar days*.
- If a student in Mumbai marks attendance on November 15 at 05:00 AM IST, the UTC timestamp is November 14, 23:30:00 UTC.
- A naive UTC date comparison would record the attendance against *November 14*, creating phantom absences or double submissions!
- *IMS Solution:* The database stores timestamps in UTC (`TIMESTAMPTZ`), but all institutional date boundaries, daily submission cutoffs (12:00 NOON), working schedule checks, and attendance aggregations are evaluated in the authoritative institutional timezone: `ZoneId.of("Asia/Kolkata")`.

---

== Category 2: Frontend & Client-Side Technologies (10 Questions)

=== Q2.1: Why did you choose Next.js App Router over Vite or Create React App?
*Answer:*
1. *Hybrid Rendering & Performance:* Next.js App Router enables React Server Components (RSC) for heavy static layouts and data fetching, drastically reducing the JavaScript bundle size sent to the client browser.
2. *Built-in File-System Routing & Nested Layouts:* IMS has deep hierarchical dashboards (`/student/...`, `/mentor/...`, `/admin/...`). Next.js nested layouts (`layout.tsx`) preserve navigation state and prevent unnecessary re-rendering of sidebars and headers.
3. *Route Handlers & API Proxying:* Next.js provides built-in server routes (`/api/...`) that act as a secure BFF (Backend For Frontend), handling HTTP-only cookie mediation and CORS abstraction.
4. *Production Readiness:* Built-in image optimization (`next/image`), font self-hosting (`next/font`), and automatic bundle splitting out of the box.

=== Q2.2: What is the difference between a Client Component and a Server Component in Next.js?
*Answer:*
- *Server Components (default in App Router):* Execute exclusively on the Node.js server. They never ship their JavaScript to the browser, have direct access to backend resources, and reduce client bundle size. However, they cannot use browser APIs, event listeners (`onClick`), or React state hooks (`useState`, `useEffect`).
- *Client Components (marked with `'use client'` at the top):* Pre-rendered on the server into HTML and then hydrated on the client. They have access to browser APIs (Camera, GPS `navigator.geolocation`, WebAssembly, LocalStorage) and React interactive hooks (`useState`, `useCallback`, `useRef`).
- In IMS, pages like `attendance/mark/page.tsx` are Client Components because they interact with device hardware (Webcam and Geolocation).

=== Q2.3: How does Leaflet work in Next.js without throwing `window is not defined` errors?
*Answer:*
Leaflet is an open-source mapping library that directly accesses browser DOM objects (`window`, `document`, `navigator`). In Next.js, Server Components run on the server where `window` does not exist, causing a server crash if Leaflet is imported statically.
*IMS Solution:*
We dynamically import the Leaflet map component using Next.js `dynamic()` with SSR disabled:
```typescript
const LeafletMap = dynamic(() => import('@/components/maps/AttendanceMap'), {
  ssr: false,
  loading: () => <div className="h-64 bg-slate-100 animate-pulse rounded" />
});
```
This guarantees that Leaflet is only loaded and executed in the client browser environment after hydration.

=== Q2.4: How does Tailwind CSS 4.1 differ from Tailwind CSS 3?
*Answer:*
Tailwind CSS 4.1 is a major architectural overhaul:
1. *Oxide Engine:* Built from the ground up in Rust, making compilation up to 10x faster.
2. *CSS-First Configuration:* Replaces `tailwind.config.js` with pure modern CSS `@theme` directives in `globals.css`.
3. *Native Container Queries and Cascade Layers:* Built-in support for modern CSS features without requiring additional third-party PostCSS plugins.
4. *Zero-Configuration Content Detection:* Automatically scans project files for class names without needing manual `content: []` path globs.

=== Q2.5: What is React Hydration, and how did you prevent Hydration Mismatch errors?
*Answer:*
*Hydration* is the process where React in the client browser attaches event listeners and state management to the static HTML received from the server.
*Hydration Mismatch* occurs when the HTML generated on the server differs from the HTML generated during the initial client render (for example, displaying `new Date().toLocaleTimeString()` or reading `localStorage`).
*IMS Prevention Techniques:*
1. Utilizing `useEffect` to ensure date/time formatting only runs on the client after mount.
2. Using `suppressHydrationWarning` on elements that render browser-specific timestamps.
3. Ensuring consistent server and client fallback states using loading skeletons.

=== Q2.6: Explain how the webcam video stream is captured and rendered in HTML5.
*Answer:*
The client calls `navigator.mediaDevices.getUserMedia({ video: { facingMode: 'user', width: 640, height: 480 } })`.
- This returns a `MediaStream` object representing the live hardware camera feed.
- The stream is assigned to the `srcObject` property of an HTML5 `<video autoPlay playsInline muted ref={videoRef} />` element.
- When capturing a frame or running MediaPipe inference, the video frame is drawn onto an in-memory offscreen HTML5 `<canvas>` using `canvasContext.drawImage(video, 0, 0, width, height)`.

=== Q2.7: How is state managed across the Next.js application?
*Answer:*
IMS uses a multi-tiered state management strategy:
1. *Local Component State (`useState`, `useReducer`):* Used for form inputs, modal visibility, and camera capture states.
2. *Global Authentication State (React Context API):* `AuthContext` provides the current user profile, role permissions, and token refresh mechanisms across the component tree.
3. *Server State & Caching:* Managed via SWR / custom hooks with revalidation triggers, caching API responses while keeping the UI responsive.
4. *URL Query Parameters:* Used for filters, pagination, and active tabs (`?tab=weekly&page=1`), enabling bookmarkable and shareable dashboard views.

=== Q2.8: How is the GPS location acquired on the client device?
*Answer:*
Via the HTML5 Geolocation API:
```typescript
navigator.geolocation.getCurrentPosition(
  (position) => {
    const { latitude, longitude, accuracy } = position.coords;
    // Accuracy is in meters representing 95% confidence radius
  },
  (error) => { /* Handle PERMISSION_DENIED, POSITION_UNAVAILABLE, TIMEOUT */ },
  { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
);
```
`enableHighAccuracy: true` forces the device to query GPS satellites and Wi-Fi triangulation rather than coarse IP-based geolocation.

=== Q2.9: What is the purpose of TypeScript in this project, and what are strict type checks?
*Answer:*
TypeScript adds compile-time static typing to JavaScript. In IMS:
- Strict null checks (`strictNullChecks: true`) prevent `Cannot read property of undefined` runtime crashes.
- Shared interfaces match backend Java DTOs (`InternshipDTO`, `AttendanceRecordDTO`, `ReportDTO`), ensuring end-to-end type safety.
- Discriminated unions (`type Status = 'PENDING' | 'APPROVED' | 'REJECTED'`) eliminate invalid state transitions at compile time.

=== Q2.10: How does the client handle responsive design across desktop, tablet, and mobile?
*Answer:*
Tailwind CSS mobile-first utility classes (`sm:`, `md:`, `lg:`, `xl:`) are used:
- Mobile viewports display collapsible hamburger navigation drawers, single-column summary cards, and stacked camera feeds.
- Desktop viewports display multi-column statistical grids, side-by-side Leaflet geofence visualizers, and comprehensive data tables with sticky headers.

---

== Category 3: Backend & Java/Spring Boot (10 Questions)

=== Q3.1: What is Inversion of Control (IoC) and Dependency Injection (DI) in Spring Boot?
*Answer:*
- *Inversion of Control (IoC):* A software design principle where the control of object creation, configuration, and lifecycle is transferred from the individual application classes to a central container (the Spring IoC Container).
- *Dependency Injection (DI):* The concrete design pattern used to implement IoC. Instead of a class instantiating its own dependencies using `new AttendanceService()`, the container injects required dependencies at runtime.
- *In IMS:* Constructor injection is strictly enforced (using Lombok `@RequiredArgsConstructor`). This ensures dependencies are immutable (`final`), eliminates `NullPointerException` risks, and makes classes easily testable with mock objects.

=== Q3.2: What is the Spring Boot Bean lifecycle?
*Answer:*
1. *Instantiation:* The IoC container creates the bean instance via constructor reflection.
2. *Populate Properties:* Dependencies are injected into fields/constructors.
3. *Aware Interfaces:* Calls `BeanNameAware`, `BeanFactoryAware`, etc.
4. *BeanPostProcessor (Pre-Initialization):* Methods like `postProcessBeforeInitialization` execute.
5. *Initialization:* `@PostConstruct` annotated methods or `InitializingBean.afterPropertiesSet()` are executed.
6. *BeanPostProcessor (Post-Initialization):* AOP proxies (for `@Transactional`, `@PreAuthorize`) wrap the bean.
7. *Ready:* The bean is live in the `ApplicationContext` and ready for use.
8. *Destruction:* On container shutdown, `@PreDestroy` or `DisposableBean.destroy()` clean up resources (e.g., database connection pools).

=== Q3.3: What is the difference between `@Component`, `@Service`, and `@Repository`?
*Answer:*
All three are meta-annotations derived from Spring's `@Component` stereotype, marking a class for automatic component scanning:
- `@Component`: General-purpose Spring-managed bean.
- `@Service`: Denotes a class holding business logic, transaction boundaries, and orchestration.
- `@Repository`: Denotes a Data Access Object (DAO). In addition to bean registration, it activates Spring's automatic persistence exception translation, catching native database exceptions (like PostgreSQL `SQLException`) and translating them into Spring's unified `DataAccessException` hierarchy.

=== Q3.4: How does Spring Boot auto-configuration work under the hood?
*Answer:*
Spring Boot's `@SpringBootApplication` includes `@EnableAutoConfiguration`.
- On startup, it inspects the classpath for libraries (e.g., PostgreSQL driver, Flyway, Spring Security).
- It reads `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
- Conditional annotations evaluate environmental conditions:
  - `@ConditionalOnClass`: Configures DataSource beans only if `javax.sql.DataSource` is on the classpath.
  - `@ConditionalOnMissingBean`: Provides default implementations only if the developer hasn't declared a custom bean.
  - `@ConditionalOnProperty`: Enables features based on `application.properties` flags.

=== Q3.5: What is the difference between JDK dynamic proxies and CGLIB proxies in Spring?
*Answer:*
- *JDK Dynamic Proxies:* Built into the Java platform (`java.lang.reflect.Proxy`). They can only proxy classes that implement an interface (e.g., Spring Data JPA repositories extending `JpaRepository`).
- *CGLIB (Code Generation Library) Proxies:* Generates bytecode at runtime by creating a subclass of the target class. Used when proxying concrete classes without interfaces.
- Spring Boot 3 uses CGLIB by default for AOP features (like `@Transactional`) to allow proxying of concrete service classes.

=== Q3.6: How does `@Transactional` work, and what are its common failure modes?
*Answer:*
`@Transactional` uses Spring AOP to wrap the annotated method in an interceptor:
1. Opens a database connection/transaction.
2. Executes the method body.
3. If no unhandled exception occurs, commits the transaction.
4. If an unchecked exception (`RuntimeException` or `Error`) is thrown, rolls back the transaction.

*Common Failure Modes:*
1. *Self-Invocation Bug:* Calling a `@Transactional` method from another method *within the same class* (`this.methodB()`) bypasses the Spring proxy, so no transaction is opened!
2. *Checked Exceptions:* By default, checked exceptions (`Exception`, `IOException`) do *not* trigger rollback unless explicitly declared: `@Transactional(rollbackFor = Exception.class)`.
3. *Non-public Methods:* Placing `@Transactional` on `private` or `protected` methods is ignored by default proxying.

=== Q3.7: What is the N+1 Query Problem in Hibernate, and how did you resolve it in IMS?
*Answer:*
*The Problem:* When querying a parent entity (e.g., 50 `Internship` entities) that has a `@ManyToOne` or `@OneToMany` relationship with `Student` and `Company`:
- Hibernate executes 1 query to fetch the 50 internships.
- Then, while iterating through the list, Hibernate executes 1 separate query for *each* internship to fetch its associated student (50 queries).
- Total: $1 + 50 = 51$ queries, severely degrading database performance.

*IMS Solution:*
We eliminated N+1 queries using JPA *Entity Graphs* (`@EntityGraph`) and `JOIN FETCH` queries:
```java
@EntityGraph(attributePaths = {"student", "company", "mentor")
List<Internship> findAllWithDetailsByStatus(InternshipStatus status);
```
This forces Hibernate to generate a single SQL `LEFT OUTER JOIN`, loading all parent and child entities in exactly one database trip.

=== Q3.8: What is the difference between JPA and Hibernate?
*Answer:*
- *JPA (Jakarta Persistence API):* A Java specification/standard that defines interfaces, annotations (`@Entity`, `@Table`, `@Id`), and rules for Object-Relational Mapping (ORM). JPA contains no executable code.
- *Hibernate:* The concrete implementation (ORM provider) of the JPA specification. Hibernate implements all JPA interfaces and provides additional proprietary features (e.g., second-level caching, specific batching algorithms, custom types).

=== Q3.9: Explain Java 17 features utilized in the IMS backend.
*Answer:*
1. *Records (`record`):* Immutable data carriers used for DTOs and API responses. Eliminates boilerplate constructors, getters, `equals()`, `hashCode()`, and `toString()`.
2. *Pattern Matching for `switch` and `instanceof`:* Simplifies complex attendance status branching and exception handling without verbose casting.
3. *Text Blocks (`triple-quotes`):* Used for multi-line SQL queries, JSON templates, and system prompt formatting.
4. *Sealed Classes & Interfaces:* Restricts class inheritance hierarchies for domain event modeling.
5. *Enhanced Garbage Collection:* Uses ZGC / G1GC improvements native to Java 17 for low-latency memory management.

=== Q3.10: How are PDF documents generated dynamically in the backend?
*Answer:*
IMS uses *Apache PDFBox 2.0.32*:
- A `PDDocument` is instantiated in memory.
- Pages (`PDPage`) are appended with standard A4 dimensions (`PDRectangle.A4`).
- Content streams (`PDPageContentStream`) draw vector graphics, institutional borders, and text strings using calibrated TrueType fonts.
- Tables and progress report photos are placed using explicit Cartesian coordinate calculations $(X, Y)$, preventing text overlapping.
- The document is converted to a byte array (`ByteArrayOutputStream`) and streamed over HTTP with `Content-Type: application/pdf` and `Content-Disposition: inline; filename=report.pdf`.

---

== Category 4: Security, Authentication & Authorization (10 Questions)

=== Q4.1: How does stateless JWT authentication work in IMS?
*Answer:*
1. *Authentication:* The user submits email and password to `/api/auth/login`.
2. *Verification:* Spring Security verifies credentials against BCrypt hashes in PostgreSQL.
3. *Token Minting:* On success, the backend mints a signed JSON Web Token (JWT) containing `sub` (user email), `role` (`ROLE_STUDENT`), `token_version` (integer), `iat` (issued at), and `exp` (expiration, e.g., 24 hours).
4. *Signing:* Signed using HMAC-SHA256 (`HS256`) with a 256-bit cryptographically secure secret key.
5. *Request Propagation:* The client includes the token in the HTTP `Authorization: Bearer <token>` header for subsequent requests.
6. *Filter Validation:* A custom `JwtAuthenticationFilter` intercepts the request, validates the signature, extracts user claims, checks token version against the DB, and sets the `SecurityContextHolder`.

=== Q4.2: How do you invalidate a stateless JWT before its expiration date (e.g., on logout or password change)?
*Answer:*
Stateless JWTs cannot be "deleted" from the client without cooperation. To achieve true server-side invalidation without maintaining an expensive Redis blacklist of millions of tokens, IMS implements the *Token Version Pattern*:
1. The `users` table contains an integer column: `token_version INT DEFAULT 1`.
2. The `token_version` is embedded as a custom claim inside the JWT payload during login.
3. When `JwtAuthenticationFilter` verifies incoming requests, it compares the JWT's `token_version` claim with the user's current `token_version` in the database.
4. *Instant Invalidation:* When a user clicks "Logout" or changes their password, the backend executes:
   `UPDATE users SET token_version = token_version + 1 WHERE id = :userId;`
5. All previously issued tokens now have an outdated version and are instantly rejected (401 Unauthorized), achieving immediate revocation across all devices!

=== Q4.3: Why is BCrypt used for password hashing, and why is plain SHA-256 forbidden?
*Answer:*
- *SHA-256 is a fast cryptographic hash function:* Modern GPUs can compute billions of SHA-256 hashes per second. Attackers with leaked database dumps can crack unsalted or salted SHA-256 passwords using brute-force rainbow tables in minutes.
- *BCrypt is an adaptive, deliberately slow key-derivation function:*
  1. *Automatic Salt Generation:* Embeds a unique 16-byte cryptographically random salt into the output string, defeating rainbow table attacks.
  2. *Configurable Work Factor (Cost):* IMS uses cost factor 12 ($2^{12} = 4096$ key expansion iterations). This forces an intentional computation delay (~250ms per hash), making offline brute-force attacks computationally and financially impossible.

=== Q4.4: How does Spring Security enforce Role-Based Access Control (RBAC)?
*Answer:*
RBAC is enforced at two distinct architectural levels:
1. *HTTP Filter Security Matchers:*
   In `SecurityConfig.java`, ant-matchers secure URL endpoints:
   ```java
   .requestMatchers("/api/admin/*").hasRole("ADMIN")
   .requestMatchers("/api/mentor/*").hasRole("MENTOR")
   .requestMatchers("/api/student/*").hasRole("STUDENT")
   ```
2. *Method-Level Security:*
   Enabled via `@EnableMethodSecurity`. Methods in service and controller classes are annotated with `@PreAuthorize("hasRole('ADMIN') or #studentId == authentication.principal.id")`, ensuring defense-in-depth even if URL routing rules are modified.

=== Q4.5: What is Cross-Site Scripting (XSS), and how does IMS prevent it?
*Answer:*
*XSS:* An attack where malicious JavaScript is injected into trusted web applications and executed in the victim's browser.
*Prevention in IMS:*
1. *React JSX Auto-Escaping:* React automatically escapes all string variables rendered in JSX before inserting them into the DOM, neutralizing `<script>` tags.
2. *Sanitization of Rich Text:* Input fields that allow HTML formatting (e.g., report descriptions) are scrubbed using HTML sanitizers before persistence.
3. *Content Security Policy (CSP):* HTTP response headers restrict script execution sources to trusted origins.

=== Q4.6: What is Cross-Site Request Forgery (CSRF), and why is CSRF disabled in our stateless API?
*Answer:*
*CSRF:* An attack that tricks an authenticated user's browser into executing an unauthorized action on a web application where the user is currently authenticated via ambient credentials (like automatic session cookies).
*Why CSRF is disabled (`csrf.disable()`) in IMS:*
IMS uses stateless JWT authentication sent via the custom HTTP `Authorization: Bearer <token>` header. Browsers *never* automatically attach custom headers across cross-origin requests; only the client-side JavaScript application can explicitly read and attach the header. Therefore, cross-site forgery is structurally impossible for bearer-token-protected endpoints.

=== Q4.7: What is SQL Injection, and how does Hibernate/JPA prevent it?
*Answer:*
*SQL Injection:* Occurs when untrusted user input is directly concatenated into a dynamic SQL query string, allowing an attacker to manipulate query syntax and execute arbitrary commands.
*Prevention in IMS:*
1. *Parameterized Queries:* Spring Data JPA and Hibernate strictly use JDBC `PreparedStatement` with placeholder parameters (`:param` or `?1`).
2. *Separation of Code and Data:* The database engine compiles the SQL query plan *before* inserting parameter values. The parameters are treated strictly as literal data, never as executable SQL tokens, completely neutralizing injection.

=== Q4.8: What is CORS, and how is it configured in the backend?
*Answer:*
*CORS (Cross-Origin Resource Sharing):* A browser security mechanism that restricts web pages running on one origin (domain/port) from making HTTP requests to a different origin.
*In IMS:*
The frontend runs on `http://localhost:3000` while the backend runs on `http://localhost:8080`.
The Spring Boot backend configures a `CorsConfigurationSource` bean explicitly whitelisting:
- Allowed Origins: `http://localhost:3000`, institutional domain.
- Allowed Methods: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`.
- Allowed Headers: `Authorization`, `Content-Type`, `X-Requested-With`.
- Exposed Headers: `Content-Disposition` (essential for client PDF download filenames).

=== Q4.9: What is IDOR (Insecure Direct Object Reference), and how does IMS prevent it?
*Answer:*
*IDOR:* Occurs when an API endpoint accepts an object ID directly from user input (e.g., `/api/student/reports/55`) and fetches the record without checking whether the authenticated user actually owns that object. A malicious student could change `55` to `56` and view a peer's private report!
*IMS Prevention:*
Every service query joins with the authenticated user ID extracted from `SecurityContextHolder`:
```java
reportRepository.findByIdAndInternshipStudentUserEmail(reportId, currentUserEmail)
  .orElseThrow(() -> new AccessDeniedException("Unauthorized access to report"));
```
Even if a valid `reportId` is supplied, access is strictly rejected if ownership verification fails.

=== Q4.10: How are sensitive credentials (database passwords, JWT secret keys) managed?
*Answer:*
1. *Zero Hardcoding:* Secrets are never committed to Git source control.
2. *Environment Variables:* Configured via `System.getenv()` or `application.properties` placeholders:
   `jwt.secret=${JWT_SECRET:default_dev_secret_never_use_in_production}`
3. *Gitignore:* `.env`, `.env.local`, and credential files are registered in `.gitignore`.

---

== Category 5: Attendance Subsystem & Mathematics (15 Questions)

=== Q5.1: State the exact Haversine Formula and explain what each variable represents.
*Answer:*
The Haversine formula calculates the great-circle distance between two points on the surface of a sphere given their geographical latitudes and longitudes:
$ d = 2 R dot arcsin(sqrt(sin^2((Delta phi) / 2) + cos(phi_1) cos(phi_2) sin^2((Delta lambda) / 2))) $
*Variables:*
- $phi_1, phi_2$: Latitude of Point 1 (Student) and Point 2 (Workplace) in *radians* (radians = degrees $times pi / 180$).
- $Delta phi = phi_2 - phi_1$: Difference in latitude (radians).
- $Delta lambda = lambda_2 - lambda_1$: Difference in longitude (radians).
- $R$: Mean radius of the Earth, defined in IMS as exactly $6,371,000$ meters ($6,371$ km).
- $d$: Surface distance between the two coordinates in meters.

=== Q5.2: What is the maximum allowable GPS distance in IMS, and why was this threshold selected?
*Answer:*
- *Threshold:* $<= 200.0$ meters.
- *Reasoning:* A strict threshold (like 10 or 20 meters) causes false rejections because commercial smartphone GPS has inherent atmospheric signal jitter, multipath reflections from tall office buildings, and Wi-Fi triangulation inaccuracies. A 200-meter radius safely accommodates indoor office seating, parking structures, and hardware GPS inaccuracy while strictly preventing off-site fraud (such as marking attendance from a dormitory miles away).

=== Q5.3: Why does IMS reject a submission if `gpsAccuracy > 200` meters?
*Answer:*
The HTML5 Geolocation API returns an `accuracy` radius representing a 95% confidence circle.
- If a student is indoors with GPS blocked by concrete, the phone may fall back to cellular tower triangulation, yielding an accuracy circle of $1,500$ meters.
- Under such poor accuracy, the calculated center coordinate could happen to fall within the 200m office fence purely by chance, or vice versa!
- To preserve data integrity, IMS strictly requires `gpsAccuracy <= 200.0m`. If accuracy is worse, the submission is rejected with: *"GPS signal too weak. Please move closer to a window or outdoors to acquire satellite lock."*

=== Q5.4: How does IMS detect GPS spoofing or mock location apps?
*Answer:*
1. *Hardware Integrity Flags:* On supported Android/iOS browsers, the API checks `position.coords.isMock` or mock provider flags.
2. *Location Age Verification:* IMS checks `position.timestamp`. If the location fix is older than 300 seconds (5 minutes), it is rejected as a cached replay.
3. *Impossible Speed Check:* If a student marks attendance in Delhi at 09:00 AM and in Bangalore at 09:30 AM, the calculated velocity exceeds supersonic aircraft speed ($> 1000 " km/h"$), triggering automatic fraud rejection.
4. *Edge AI Multi-Modal Pairing:* GPS cannot be submitted in isolation; it must be paired with live camera facial blink detection or verified EXIF camera hardware metadata.

=== Q5.5: Explain the Eye Aspect Ratio (EAR) formula used in Face Liveness Detection.
*Answer:*
Google MediaPipe Face Mesh detects 468 facial landmarks. For each eye, 6 specific landmark points are monitored:
$ "EAR" = (norm(p_2 - p_6) + norm(p_3 - p_5)) / (2 dot norm(p_1 - p_4)) $
*Where:*
- $p_1, p_4$ are the horizontal corner landmarks (inner and outer canthi).
- $p_2, p_6$ and $p_3, p_5$ are the two pairs of vertical eyelid landmarks.
- *Blink Mechanics:*
  - Open Eye: EAR is typically between $0.28$ and $0.35$.
  - Closed Eye (Blink): Eyelids touch, causing vertical distance to collapse to zero ($"EAR" < 0.20$).
  - IMS registers a verified blink when EAR drops below $0.20$ and rebounds above $0.25$ within 400 milliseconds, defeating static paper photographs and digital screen replays.

=== Q5.6: What is EXIF metadata, and how does backend photo verification work?
*Answer:*
*EXIF (Exchangeable Image File Format):* Metadata embedded inside JPEG/HEIC image headers by digital cameras and smartphones.
*Backend Verification Pipeline:*
1. Student uploads an attendance photo.
2. Spring Boot backend reads image binary using Drew Noakes `metadata-extractor 2.19.0`.
3. Extracts `ExifSubIFDDirectory.TAG_DATETIME_ORIGINAL`.
4. Extracts GPS latitude, longitude, and reference bearings from `GpsDirectory`.
5. *Tamper Check:* Compares photo capture date with the selected attendance date. If the photo was taken yesterday or two weeks ago, it is rejected.
6. Compares photo GPS coordinates against registered workplace coordinates using Haversine ($d <= 200$m).

=== Q5.7: What is the daily attendance submission cutoff time, and what happens at that time?
*Answer:*
- *Cutoff Time:* 12:00 NOON (`Asia/Kolkata` timezone).
- *Action:* Students must submit their daily attendance between 06:00 AM and 12:00 NOON.
- At 12:00 NOON, a Spring Boot scheduled cron job (`@Scheduled(cron = "0 0 12 * * ?", zone = "Asia/Kolkata")`) executes.
- It scans all `ONGOING` internships. For every student who has not marked attendance or applied for leave by 12:00 NOON on an applicable working day, the system automatically inserts an `ABSENT` attendance record with verification source `SYSTEM_AUTOMATIC`.

=== Q5.8: How does IMS handle 5-day, 6-day, and 7-day company work schedules?
*Answer:*
Each internship registration defines a `Company Working Schedule`:
- Stored as `working_days_per_week` (e.g., 5 or 6) and a comma-separated list `working_days_list` (e.g., `"MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY"`).
- When evaluating attendance eligibility or calculating statistics for any date $D$:
  1. The system checks if $D$'s day of the week (e.g., `SATURDAY`) is in the registered schedule.
  2. If it is NOT a working day (e.g., Saturday in a 5-day company), no attendance is expected, and the student cannot be penalized as absent.
  3. If the company operates on a 6-day schedule, Saturday is an expected working day.

=== Q5.9: What is the difference between a `COMPANY_HOLIDAY` and an `EXTRA_WORKDAY` exception?
*Answer:*
Stored in the `attendance_exceptions` table:
1. `COMPANY_HOLIDAY`: Overrides a regular working day. For example, Diwali on a Wednesday. Although Wednesday is normally a working day, this exception marks the day as a non-working holiday. No attendance is required, and expected working days decrease by 1.
2. `EXTRA_WORKDAY`: Overrides a regular non-working day. For example, a company asks interns to work on Sunday for a major server migration. This exception transforms Sunday into an expected working day. Expected working days increase by 1, and attendance must be marked.

=== Q5.10: How does IMS calculate Total Applicable Working Days? Write the formula.
*Answer:*
$ "Working Days" = sum_(d="Start")^(min("Today", "End")) (bold(1)_"Schedule"(d) dot (1 - bold(1)_"Holiday"(d)) + bold(1)_"Extra"(d)) $
*Where:*
- $bold(1)_"Schedule"(d) = 1$ if day $d$'s weekday is in `working_days_list`, else $0$.
- $bold(1)_"Holiday"(d) = 1$ if date $d$ has an active `COMPANY_HOLIDAY` exception, else $0$.
- $bold(1)_"Extra"(d) = 1$ if date $d$ has an active `EXTRA_WORKDAY` exception and is not already in schedule, else $0$.

=== Q5.11: How is the Attendance Percentage calculated?
*Answer:*
$ "Attendance %" = ("PRESENT" + 0.5 times "HALF_DAY") / "Expected Working Days" times 100 $
- If $"Expected Working Days" == 0$, percentage defaults to $0.0%$.
- Approved `LEAVE` days do not count as present days, but institutional policies can configure whether approved leaves reduce the denominator or count as excused absences.

=== Q5.12: What is the "Self-Purge" mechanism for automatic absences?
*Answer:*
If a student's network was down before 12:00 NOON, the automatic job marks them `ABSENT`.
However, if the mentor later approves a *Late Attendance Permission* or if the student successfully submits an approved attendance correction with proof:
- The system replaces the automated `ABSENT` record with the newly approved `PRESENT` record.
- The automated record is updated or soft-deleted, preventing ghost absences from distorting semester totals.

=== Q5.13: How is attendance consistency maintained across Student, Mentor, and III Cell dashboards?
*Answer:*
Historically, individual controllers wrote their own SQL aggregation queries, causing numbers to diverge.
*IMS Architectural Fix:*
All dashboards route through a single, authoritative service class: `StudentAttendanceDirectoryService.java`.
- Whether a student views their profile, a mentor opens the roster, or an administrator generates an NBA report, they invoke the exact same method: `calculateAttendanceTotals(internshipId)`.
- Guarantees 100% mathematical consistency across the entire platform.

=== Q5.14: Can a student mark attendance for past dates or future dates?
*Answer:*
*Strictly No:*
- *Future Dates:* Blocked. Attendance can only be marked on or before the current local calendar date.
- *Past Dates:* Blocked by default. Previous dates are locked at 12:00 NOON.
- *Exception:* A student can only mark a past date if they have an active `late_attendance_permission` approved by their faculty mentor for that specific calendar date.

=== Q5.15: What database constraint prevents a student from submitting attendance twice on the same day?
*Answer:*
A unique compound database index on the `attendance_records` table:
`CREATE UNIQUE INDEX uq_internship_attendance_date ON attendance_records (internship_id, attendance_date);`
If a concurrent race condition bypasses application-level checks, PostgreSQL rejects the second write with a `UniqueViolationException` (Error code 23505), preserving data integrity.

---

== Category 6: Progress Reports & Internship Lifecycle (10 Questions)

=== Q6.1: What are the states in the Internship Lifecycle State Machine?
*Answer:*
1. `DRAFT`: Student created registration but has not submitted.
2. `PENDING_APPROVAL`: Submitted to III Cell Incharge for verification.
3. `APPROVED`: Officially approved by III Cell and assigned a faculty mentor.
4. `NOT_STARTED`: Approved, but current local date is before `start_date`.
5. `ONGOING`: Current local date is between `start_date` and `end_date` (inclusive).
6. `COMPLETED`: Current local date is strictly after `end_date`.
7. `TERMINATED`: Terminated prematurely due to disciplinary or administrative reasons.
8. `REJECTED`: Initial registration rejected by III Cell.

=== Q6.2: How is an internship determined to be completed? Does it require manual admin approval?
*Answer:*
*Date-Based Authoritative Lifecycle:*
- If an approved internship satisfies: $"Current Date" > "End Date"$, the system automatically evaluates its effective lifecycle status as `COMPLETED`.
- The `completion_date` automatically defaults to the registered `end_date`.
- Administrative review/sign-off by the III Cell Incharge is an independent compliance check and does *not* delay or block the date-based completion of the internship.

=== Q6.3: How does IMS calculate Weekly Report Period numbers for odd start dates?
*Answer:*
Many students start internships mid-week (e.g., Thursday, Nov 12).
*IMS Mathematical Formula:*
For any report covering date $D$:
$ "Elapsed Days" = D - "Start Date" $
$ "Report #" = ceil(("Elapsed Days" + 1) / 7) $
*Boundary Rules:*
- Week 1: Day 1 through Day 7.
- Week 2: Day 8 through Day 14.
- Report periods are strictly anchored to the individual internship's start date, eliminating alignment errors with calendar Sundays.

=== Q6.4: What is the difference between Weekly and Monthly Progress Reports?
*Answer:*
- *Weekly Report:* Focuses on immediate operational activities: daily bulleted task log, skills learned, blockers encountered, and total hours worked.
- *Monthly Report:* Comprehensive academic synthesis: executive summary of project milestones, software tools mastered, challenges solved, self-evaluation, and *mandatory uploaded photographs* of the student actively working at the company premises.

=== Q6.5: How does the Faculty Mentor evaluate a progress report?
*Answer:*
When a report is submitted, its status becomes `PENDING_REVIEW`:
1. Mentor inspects the report details, task logs, and uploaded photos in `/mentor/progress`.
2. Mentor inputs evaluation marks (e.g., $1-10$ rubric scale) and qualitative feedback comments.
3. Mentor clicks "Approve" (status becomes `APPROVED`) or "Request Revision" (status becomes `REVISION_REQUESTED` with feedback, allowing student re-submission).

=== Q6.6: Why were physical signatures removed from generated Report PDFs?
*Answer:*
In older workflows, PDFs contained empty signature lines requiring students to print, sign, scan, and re-upload documents.
*Modern Digital Compliance:*
Signatures were replaced with *Digital Tamper-Evident Audit Blocks*:
- The generated PDF dynamically includes:
  - Student Digital Submission Hash & Timestamp (`Submitted by John Doe on Nov 15, 2026 10:30 IST`).
  - Mentor Approval Stamp & Digital ID (`Approved by Prof. Sharma on Nov 16, 2026 14:15 IST`).
This eliminates paper waste, conforms to paperless university accreditation, and prevents forged ink signatures.

=== Q6.7: Can a student have two concurrent internships in IMS?
*Answer:*
*Policy Enforcement:*
- Under institutional rules, a student cannot hold two active, full-time `ONGOING` internships simultaneously.
- When submitting an internship registration, the backend checks for overlapping date ranges against existing `APPROVED` or `ONGOING` records for that student.
- If an overlap exists, registration is blocked unless flagged as a specialized part-time research fellowship approved by the Dean.

=== Q6.8: What happens when an internship is Terminated early?
*Answer:*
- Status is updated to `TERMINATED` with mandatory `termination_reason` and `termination_date`.
- Daily attendance submission is instantly blocked.
- Outstanding progress reports are locked.
- The student's attendance percentage is calculated up to the `termination_date`, and an institutional notice is dispatched.

=== Q6.9: How are site visit photographs stored and rendered?
*Answer:*
- Uploaded image files (JPEG, PNG) are validated for MIME type and file size ($<= 5$MB).
- Stored on disk in a secure, non-executable directory (`/uploads/reports/`) or cloud object storage.
- Filenames are randomized with UUIDs (`f47ac10b-58cc-4372-a567-0e02b2c3d479.jpg`) to prevent directory traversal and name collision attacks.
- Displayed in the Next.js frontend using optimized image components.

=== Q6.10: What is Soft Deletion, and why is it used for internships and reports?
*Answer:*
*Soft Deletion:* Instead of executing `DELETE FROM internships WHERE id = 5;`, the table includes `deleted_at TIMESTAMP NULL`.
- Deletion sets `deleted_at = NOW()`.
- Repository queries include `WHERE deleted_at IS NULL`.
*Why?* Academic and accreditation records must be preserved for 5–7 years for legal compliance and NBA auditing. Physical deletion destroys historical attendance data and audit trails.

---

== Category 7: AI Microservice, Resume Parsing & Fastify (10 Questions)

=== Q7.1: Why was Node.js / Fastify chosen for the AI Microservice instead of Python / Flask?
*Answer:*
1. *Fastify Performance:* Fastify is one of the fastest web frameworks in existence, capable of processing up to 75,000 requests/sec with minimal routing overhead and JSON schema compilation via `fast-json-stringify`.
2. *ONNX Runtime JavaScript (`@huggingface/transformers`):* Machine learning models converted to ONNX execute with native C++ SIMD hardware acceleration directly inside the Node.js V8 runtime.
3. *Single Language Synergy:* Using TypeScript/JavaScript across frontend and AI microservice simplifies code reuse and deployment containers.
4. *Memory Footprint:* Python PyTorch runtimes often consume $1.5 " GB"+$, whereas Fastify with ONNX operates within a lean $300 " MB"$ memory footprint.

=== Q7.2: What is Named Entity Recognition (NER)?
*Answer:*
NER is an Information Extraction subfield of Natural Language Processing (NLP). It automatically locates and classifies unstructured text elements into predefined categories.
In IMS, the model `oksomu/resume-ner` extracts entities such as:
- `SKILL` (e.g., Python, Docker, Spring Boot).
- `EXPERIENCE` (e.g., Software Intern, 6 months).
- `EDUCATION` (e.g., B.Tech Computer Science).
- `INSTITUTION` (e.g., IIT Delhi).

=== Q7.3: Explain how the Resume Parsing Pipeline processes a PDF.
*Answer:*
1. *Upload:* Student uploads resume PDF via `/api/resume/parse`.
2. *Text Extraction:* Fastify uses `pdf-parse` to extract raw textual strings from binary PDF streams.
3. *Tokenization:* Text is tokenized into word and sub-word tokens using the Hugging Face tokenizer.
4. *Transformer Inference:* The tokenized inputs pass through the ONNX-optimized transformer model.
5. *Entity Classification:* Softmax classification outputs token entity labels with confidence scores.
6. *Canonical Normalization:* Raw extracted strings are mapped to canonical industry skills (e.g., `"reactjs"`, `"react.js"` $->$ `"React"`).
7. *JSON Output:* Structured JSON returned to Spring Boot backend.

=== Q7.4: What are Vector Embeddings, and what model is used in IMS?
*Answer:*
- *Vector Embedding:* A high-dimensional numerical vector (array of floating-point numbers) that captures the semantic meaning and context of a text string.
- *Model:* `onnx-community/all-MiniLM-L6-v2-ONNX`.
- *Dimensions:* Maps any input sentence into a dense 384-dimensional vector space ($RR^384$). Words with similar conceptual meanings reside close to each other in this geometric space.

=== Q7.5: What is Cosine Similarity, and how does it match students to job opportunities?
*Answer:*
Cosine similarity measures the cosine of the angle between two non-zero vectors in multi-dimensional space:
$ "Cosine Sim"(A, B) = (A dot B) / (norm(A) norm(B)) = (sum A_i B_i) / (sqrt(sum A_i^2) sqrt(sum B_i^2)) $
*Application in IMS:*
- Vector $A$ represents the student's extracted skills and project summary.
- Vector $B$ represents the company's job opportunity requirements.
- The result is a normalized score between $-1$ and $+1$ (practically $0.0$ to $1.0$). A score of $0.85$ indicates an $85%$ semantic match, powering intelligent recommendations.

=== Q7.6: What is the deterministic Skill-Matching formula used in the Opportunities module?
*Answer:*
While vector embeddings provide semantic similarity, institutional placements also require strict deterministic skill overlap:
$ "Match %" = (|S inter R|) / (|R|) times 100 $
*Where:*
- $S$: Set of normalized skills possessed by the student.
- $R$: Set of mandatory skills required by the opportunity posting.
- $|S inter R|$: Cardinality (count) of skills present in both sets.
- *Example:* If a job requires `{Java, Spring Boot, PostgreSQL, Docker}` ($|R| = 4$) and the student has `{Java, Spring Boot, React, Git}` ($S inter R = {"Java", "Spring Boot"$, count 2), the match is $(2 / 4) times 100 = 50.0%$.

=== Q7.7: What is ONNX, and why is it beneficial?
*Answer:*
*ONNX (Open Neural Network Exchange):* An open standard format for representing machine learning models.
*Benefits:*
- Eliminates dependency on heavy Python ML frameworks (PyTorch, TensorFlow) in production.
- Enables execution across diverse runtimes (Node.js, C++, Java, browser WebAssembly).
- Built-in graph optimizations, constant folding, and hardware quantization (INT8/FP16) reduce memory usage and double inference speed.

=== Q7.8: How is PDF text extraction handled when a resume is an image scan?
*Answer:*
`pdf-parse` extracts text streams from selectable digital PDFs.
If a student uploads a flattened scanned image disguised as a PDF:
- The extracted text stream returns empty or below minimum character length ($< 50$ characters).
- The system catches this condition and prompts the student: *"Scanned or image-based PDF detected. Please upload a searchable digital PDF or enter your skills manually."*

=== Q7.9: How does the AI service handle concurrent inference requests?
*Answer:*
Node.js is single-threaded for JavaScript execution, but ONNX Runtime executes underlying tensor operations in a native C++ thread pool (`libuv` worker pool).
- Incoming HTTP requests are queued asynchronously.
- Tensor operations utilize multi-core CPU threads, preventing single requests from blocking the event loop.

=== Q7.10: What are canonical skills, and why is alias normalization necessary?
*Answer:*
Different resumes describe the same competency using different nomenclature:
- `"Node"`, `"Node.js"`, `"NodeJS"` $->$ Canonical: `"Node.js"`.
- `"Amazon Web Services"`, `"AWS Cloud"`, `"aws"` $->$ Canonical: `"AWS"`.
Without alias normalization, string matching fails to recognize that a student with `"NodeJS"` meets an opportunity requiring `"Node.js"`.

---

== Category 8: Database & PostgreSQL Internals (10 Questions)

=== Q8.1: What are Database Indexes, and how do B-Tree indexes work?
*Answer:*
*Database Index:* An auxiliary data structure that improves the speed of data retrieval operations on a database table at the cost of additional writes and storage space.
*B-Tree (Balanced Tree) Mechanics:*
- PostgreSQL's default index structure. It maintains sorted key values in a self-balancing hierarchical tree of pages.
- Search, insertion, and deletion operate in $O(log N)$ logarithmic time.
- Looking up a student by email across 100,000 records takes only 3 to 4 page reads, compared to a sequential full-table scan ($O(N)$) of thousands of disk blocks.

=== Q8.2: What is a Composite Index, and why is column order crucial?
*Answer:*
A composite index covers multiple columns, such as `idx_attendance_student_date (internship_id, attendance_date)`.
*Column Order Rule (Leftmost Prefix Rule):*
- The B-Tree is sorted first by the first column, then by the second.
- A query filtering by `WHERE internship_id = 5 AND attendance_date = '2026-11-15'` will use the index.
- A query filtering by `WHERE internship_id = 5` will also use the index.
- However, a query filtering *only* by `WHERE attendance_date = '2026-11-15'` *cannot* utilize this composite index efficiently because the tree is not partitioned by date at the top level!

=== Q8.3: Explain ACID properties with concrete IMS examples.
*Answer:*
- *Atomicity:* When submitting a report with photos, either the report record, the photo associations, and the audit log all save successfully, or *none* do. No partial records remain.
- *Consistency:* Database constraints (foreign keys, check constraints) are never violated. A report cannot reference a non-existent `internship_id`.
- *Isolation:* If two concurrent scheduled jobs attempt to mark automatic absences at 12:00 NOON, transaction isolation guarantees they do not corrupt each other's calculations.
- *Durability:* Once an attendance submission is committed, it is written to PostgreSQL's Write-Ahead Log (WAL) on disk. Even if the server suffers an immediate power failure, the record survives intact upon restart.

=== Q8.4: What are PostgreSQL Transaction Isolation Levels?
*Answer:*
1. *Read Uncommitted:* Dirty reads allowed (PostgreSQL treats this as Read Committed).
2. *Read Committed (PostgreSQL Default):* Queries only see data committed before the query began. Prevents dirty reads.
3. *Repeatable Read:* Queries see a snapshot of the database as of the start of the transaction. Prevents non-repeatable reads and phantom reads.
4. *Serializable:* Strict mathematical serializability. Transactions execute as if they ran sequentially one after the other. Prevents serialization anomalies at the cost of rollback retries.

=== Q8.5: What is Pessimistic vs Optimistic Locking?
*Answer:*
- *Optimistic Locking:* Assumes conflicts are rare. Tables include a `@Version int version` column. When saving, Hibernate checks `WHERE id = :id AND version = :oldVersion`. If another transaction updated the row first, an `OptimisticLockException` is thrown. Used in IMS for Report updates.
- *Pessimistic Locking:* Assumes conflicts are frequent. Locks the database row at the SQL level (`SELECT ... FOR UPDATE`). No other transaction can read or write that row until the locking transaction commits. Used in critical quota or seat-allocation processes.

=== Q8.6: What is Database Normalization, and is IMS in 3NF?
*Answer:*
Normalization organizes database tables to reduce data redundancy and eliminate update/delete anomalies:
- *1NF:* Atomic values; no repeating groups.
- *2NF:* In 1NF and all non-key attributes are fully functionally dependent on the entire primary key.
- *3NF:* In 2NF and no transitive dependencies exist (non-key attributes depend *only* on the primary key).
*IMS Compliance:* IMS is strictly normalized to 3NF. User data, company information, internships, attendance records, and evaluations reside in dedicated tables linked by primary/foreign keys.

=== Q8.7: What is the Write-Ahead Log (WAL) in PostgreSQL?
*Answer:*
The WAL is PostgreSQL's transaction log mechanism. Before any change is written to the actual database data pages on disk, a description of the change is written sequentially to the WAL.
*Purpose:*
- Ensures durability with high performance: sequential disk writes to the WAL are orders of magnitude faster than random disk writes across fragmented table files.
- Provides crash recovery: on unexpected reboot, PostgreSQL replays the WAL to restore data consistency.
- Enables streaming replication to secondary standby database servers.

=== Q8.8: How does PostgreSQL handle JSONB, and how does it differ from JSON?
*Answer:*
- `JSON`: Stored as raw text. Preserves exact whitespace and key ordering, but must be reparsed every time it is queried.
- `JSONB` (Binary JSON): Stored in a decomposed binary format. Minor overhead during insertion, but significantly faster query processing because no reparsing is needed. Supports GIN (Generalized Inverted Index) indexing for instantaneous key-value searches.

=== Q8.9: What is Connection Pooling, and why is HikariCP the default in Spring Boot?
*Answer:*
Establishing a physical TCP connection to PostgreSQL is expensive (handshake, SSL negotiation, authentication, process spawning).
- *Connection Pool:* Maintains a pool of pre-allocated, active database connections ready for immediate reuse.
- *HikariCP:* A high-performance JDBC connection pool known for zero-overhead byte-code engineering, lock-free micro-optimizations, and exceptional concurrency throughput.

=== Q8.10: What is a Database Deadlock, and how does PostgreSQL detect it?
*Answer:*
*Deadlock:* A situation where Transaction A holds Lock 1 and waits for Lock 2, while Transaction B holds Lock 2 and waits for Lock 1. Neither can proceed.
*Detection:*
PostgreSQL runs a background deadlock detection algorithm. If a cyclic wait-for dependency persists beyond `deadlock_timeout` (default 1 second), PostgreSQL breaks the cycle by aborting one of the transactions with a `40P01` error (`deadlock_detected`), allowing the other transaction to proceed.

---

== Category 9: System Design, Scalability & Reliability (10 Questions)

=== Q9.1: How would you scale IMS to handle 100,000 concurrent students marking attendance at 09:00 AM?
*Answer:*
A sudden spike at 09:00 AM (thundering herd) requires horizontal scaling and asynchronous decoupling:
1. *Stateless Backend Horizontal Scaling:* Deploy multiple Spring Boot instances behind an AWS ALB (Application Load Balancer) or Nginx reverse proxy.
2. *Asynchronous Message Queuing (Apache Kafka / RabbitMQ):* Instead of executing synchronous database writes for GPS/AI calculations during the HTTP request:
   - The API pushes attendance submissions into a high-throughput Kafka topic (`attendance-submissions`).
   - Responds to the student immediately with `202 Accepted` ("Attendance queued for verification").
   - A cluster of worker consumer services reads from Kafka, performs Haversine and EXIF math, and writes to PostgreSQL at a controlled rate.
3. *Database Read/Write Splitting:* Route all read queries (dashboards, rosters) to PostgreSQL Read Replicas, leaving the Primary database dedicated exclusively to write traffic.
4. *Redis Distributed Caching:* Cache static internship details, student profiles, and mentor allocations in Redis with a 1-hour TTL.

=== Q9.2: How would you implement rate limiting to prevent Denial of Service (DoS)?
*Answer:*
Implement the *Token Bucket Algorithm* using Redis:
- Each user or IP is assigned a bucket of tokens (e.g., maximum 60 tokens, refilling at 1 token/second).
- Every incoming API request consumes 1 token. If the bucket is empty, return `429 Too Many Requests`.
- In Spring Boot, this is achieved using Bucket4j or at the API Gateway level (Nginx / Cloudflare).

=== Q9.3: What is the difference between horizontal and vertical scaling?
*Answer:*
- *Vertical Scaling (Scale-Up):* Adding more power (CPU cores, RAM, faster NVMe SSD) to a single machine. Limitation: finite hardware ceiling, expensive, single point of failure.
- *Horizontal Scaling (Scale-Out):* Adding more machines/nodes to the pool (e.g., running 10 small containers instead of 1 giant server). Provides fault tolerance, dynamic auto-scaling, and virtually unlimited capacity.

=== Q9.4: How would you secure sensitive student PII (Personally Identifiable Information)?
*Answer:*
1. *Encryption at Rest:* PostgreSQL database files encrypted using AES-256 (TDE or LUKS disk encryption).
2. *Encryption in Transit:* Strict TLS 1.3 for all HTTP connections with HSTS (HTTP Strict Transport Security).
3. *Application-Level Field Encryption:* Storing sensitive national IDs or phone numbers using Spring Data JPA Attribute Converters with AES-GCM.
4. *Data Masking:* Masking student email and phone numbers in administrative logs and audit trails (`j**e@college.edu`).

=== Q9.5: What is the Circuit Breaker pattern, and where should it be applied in IMS?
*Answer:*
*Circuit Breaker Pattern:* Prevents cascading failures when a downstream dependency (e.g., the AI Microservice) is failing or slow:
- *Closed State:* Requests pass through normally.
- *Open State:* If failure rate exceeds a threshold (e.g., 50% over 10 seconds), the circuit opens. Subsequent requests fail immediately or return a fallback response without calling the broken service.
- *Half-Open State:* Periodically allows a trial request through. If it succeeds, the circuit closes; if it fails, it remains open.
- In Spring Boot, implemented using *Resilience4j* on the HTTP client calling the AI service.

=== Q9.6: How would you handle file storage for 500,000 student report photographs?
*Answer:*
Storing large binary files directly inside PostgreSQL (`BYTEA`) causes database bloat and slow backups.
*Production Solution:*
1. Use an S3-compatible Cloud Object Store (Amazon S3, Google Cloud Storage, or MinIO).
2. The client requests a *Presigned Upload URL* from the backend.
3. The client uploads the binary image directly to S3 via HTTPS PUT, completely bypassing the backend application servers.
4. The backend only persists the lightweight immutable S3 object URL (`https://bucket.s3.amazonaws.com/...`) in PostgreSQL.

=== Q9.7: What is database sharding, and would IMS ever need it?
*Answer:*
*Sharding:* Horizontally partitioning a database table across multiple independent physical database servers based on a shard key (e.g., `institution_id`).
*Necessity in IMS:*
For a single university or a consortium of 50 colleges ($< 1,000,000$ records), PostgreSQL with table partitioning (by academic year) and proper indexing handles the load with sub-millisecond query times. Sharding introduces massive architectural complexity (distributed transactions, cross-shard joins) and is only justified for multi-tenant SaaS platforms scaling to tens of millions of users.

=== Q9.8: How do you guarantee idempotency in payment or attendance APIs?
*Answer:*
*Idempotence:* The property of an operation where making multiple identical requests has the same effect as making a single request.
*Implementation:*
1. The client generates a unique UUID `Idempotency-Key` and sends it in the HTTP header.
2. The backend records the key in Redis or a DB table with a status `PROCESSING`.
3. If a duplicate request arrives with the same key, the backend returns the cached initial response instead of executing the business logic a second time.

=== Q9.9: What monitoring and observability tools would you integrate in production?
*Answer:*
1. *Metrics:* Prometheus scraping Spring Boot Actuator `/actuator/prometheus` endpoints (JVM memory, GC pauses, HTTP request duration, connection pool active threads).
2. *Visualization:* Grafana dashboards.
3. *Log Aggregation:* ELK Stack (Elasticsearch, Logstash, Kibana) or Grafana Loki.
4. *Distributed Tracing:* OpenTelemetry / Jaeger for tracking end-to-end request latency across Next.js, Spring Boot, and the AI sidecar.

=== Q9.10: How would you perform zero-downtime deployments for IMS?
*Answer:*
Using *Blue-Green Deployment* or *Rolling Updates* on Kubernetes:
1. Version 1 (Blue) is actively serving traffic.
2. Version 2 (Green) is deployed and health checks pass.
3. Reverse proxy / load balancer switches traffic seamlessly to Green.
4. *Database Migrations:* Flyway scripts must follow the *Expand and Contract Pattern* (only backward-compatible additive changes like new columns; never renaming or dropping columns until all running versions have transitioned).

---

== Category 10: Testing, Debugging & Troubleshooting (10 Questions)

=== Q10.1: What is the difference between Unit Testing and Integration Testing?
*Answer:*
- *Unit Testing:* Tests an isolated unit of code (a single method or class) in total isolation from external systems. All dependencies are mocked using Mockito (`@Mock`, `@InjectMocks`). Fast, executes in milliseconds.
- *Integration Testing:* Tests the interaction between multiple layers of the application (e.g., Controller $->$ Service $->$ Repository $->$ Database). In Spring Boot, annotated with `@SpringBootTest` or `@DataJpaTest`, running against real database containers via Testcontainers.

=== Q10.2: Why use Testcontainers instead of an H2 in-memory database for testing?
*Answer:*
*The Problem with H2:* H2 is not PostgreSQL! H2 does not support native PostgreSQL syntax, `TIMESTAMPTZ` nuances, composite unique constraints with nulls, advanced JSONB operators, or specific locking semantics. Code passing on H2 can silently fail in production on PostgreSQL!
*Testcontainers:* Spins up a real, ephemeral PostgreSQL Docker container during the test suite execution. Guarantees 100% production parity.

=== Q10.3: How do you debug a `NullPointerException` (NPE) in Spring Boot?
*Answer:*
1. Inspect the stack trace for line numbers. In Java 17, Helpful NullPointerExceptions precisely identify which variable was null (`Cannot invoke "String.length()" because "user.getName()" is null`).
2. Verify dependency injection: ensure the field was not left uninitialized or missed by constructor injection.
3. Use Java `Optional<T>` for methods that may return no result, forcing explicit null handling.

=== Q10.4: How did you fix the Spring Boot startup failure caused by `BeanInstantiationException`?
*Answer:*
*Root Cause:* In `AttendanceSubmissionService.java`, a custom parameterized constructor was introduced, but another dependency injected into it lacked a matching Spring Bean or `@Autowired` was missing, causing Spring's reflection mechanism to search for an absent no-argument default constructor.
*Fix:* Consolidated constructor injection using Lombok `@RequiredArgsConstructor` on the class and ensuring every injected dependency (including newly created schedule and exception repositories) was properly annotated with `@Service` or `@Repository` for IoC container registration.

=== Q10.5: How do you troubleshoot high CPU usage in a running Spring Boot application?
*Answer:*
1. Capture thread dumps using `jcmd <PID> Thread.print` or `jstack`.
2. Identify threads in `RUNNABLE` state consuming CPU time.
3. Correlate thread IDs with top CPU threads from Linux command `top -H -p <PID>`.
4. Inspect the offending method in code (often an unintentional infinite loop, regex catastrophic backtracking, or heavy unindexed database sorting).

=== Q10.6: How do you identify and fix a memory leak in Java?
*Answer:*
1. Monitor heap growth using VisualVM, JConsole, or Eclipse Memory Analyzer (MAT).
2. Trigger a heap dump: `jcmd <PID> GC.heap_dump /tmp/dump.hprof`.
3. Analyze dominator trees to identify objects retaining the largest shallow/retained heap memory.
4. Common causes in web apps: static collections holding references to user sessions, unclosed I/O streams, or thread-local variables not cleaned up after request processing.

=== Q10.7: How do you test client-side React components?
*Answer:*
Using *Jest* and *React Testing Library*:
- Focuses on user-centric behavior rather than implementation details.
- Simulates user interactions: `fireEvent.click(button)`, `userEvent.type(input, 'test')`.
- Asserts DOM presence: `expect(screen.getByText('Attendance Marked')).toBeInTheDocument()`.

=== Q10.8: What is Mockito and how does `@MockBean` work in Spring Boot?
*Answer:*
- *Mockito:* A Java mocking framework used to create dummy objects that return predetermined values (`when(repo.findById(1L)).thenReturn(Optional.of(mockUser))`).
- `@MockBean`: A Spring Boot test annotation that replaces an existing bean inside the `ApplicationContext` with a Mockito mock, allowing developers to isolate controllers from actual database repositories during `@WebMvcTest`.

=== Q10.9: What is Code Coverage, and is 100% coverage necessary?
*Answer:*
*Code Coverage:* A metric indicating the percentage of lines, branches, or instructions executed during automated test runs (measured via JaCoCo).
*Perspective:* 100% coverage is often a vanity metric that tests trivial getters/setters without verifying business edge cases. A solid 80–85% branch coverage focusing on critical business logic (attendance calculations, report submissions, security filters) is vastly superior to shallow 100% line coverage.

=== Q10.10: How do you troubleshoot slow SQL queries in PostgreSQL?
*Answer:*
1. Run `EXPLAIN ANALYZE <SQL Query>` in `psql`.
2. Inspect the query execution plan:
   - `Seq Scan` (Sequential Scan): Indicates the database is reading the entire table from disk because an index is missing or ignored.
   - `Index Scan` / `Index Only Scan`: Indicates optimal B-Tree lookup.
3. Enable `pg_stat_statements` to track the most time-consuming queries across the entire database.

---

== Category 11: Edge AI, MediaPipe & Computer Vision (10 Questions)

=== Q11.1: What is Google MediaPipe Vision, and how does it operate in the browser?
*Answer:*
MediaPipe is Google's open-source cross-platform machine learning framework for live perceptual computing.
In the browser, MediaPipe Vision compiles lightweight neural network graphs into *WebAssembly (WASM)* binaries with WebGL/WebGPU acceleration. This enables high-frame-rate ($30+ " FPS"$) facial landmark tracking directly on the client's device without sending video frames over the internet.

=== Q11.2: Why perform Edge AI face tracking on the client rather than the server?
*Answer:*
1. *Zero Server Video Ingestion Overhead:* Streaming HD video feeds from thousands of students to a central server would require massive bandwidth, expensive GPU clusters, and high infrastructure costs.
2. *Absolute Privacy Protection:* Biometric facial video streams never leave the student's personal device; only a tiny cryptographic verification proof token is transmitted upon verified blink.
3. *Zero Latency:* Client-side inference provides instantaneous visual feedback to the student with no network round-trip delay.

=== Q11.3: How many facial landmarks does MediaPipe Face Mesh track?
*Answer:*
MediaPipe Face Mesh tracks *468 3D facial landmarks* (or 478 including iris tracking landmarks) in real time. Each landmark point has $(X, Y, Z)$ spatial coordinates normalized between $0.0$ and $1.0$ relative to image dimensions.

=== Q11.4: Explain how Liveness Detection defeats photo presentation attacks.
*Answer:*
*Presentation Attack (Spoofing):* An imposter holds up a printed photograph or smartphone screen showing the student's face in front of the camera.
*Liveness Defeat Mechanism:*
- A static photo has an immutable Eye Aspect Ratio ($"EAR" = "constant"$).
- MediaPipe continuously samples EAR across successive video frames.
- A live human must dynamically blink: EAR must drop sharply below $0.20$ and rebound to $> 0.25$ within a natural physiological duration ($100-400 " ms"$).
- Static photos and non-responsive images fail this temporal threshold test.

=== Q11.5: What happens if a student's webcam lighting is very dim?
*Answer:*
Under poor lighting, landmark confidence scores drop. MediaPipe provides a detection confidence metric. If confidence falls below $0.5$, the client displays an alert: *"Face not detected clearly. Please move to a well-lit area."* The capture button remains disabled until confident facial alignment is established.

=== Q11.6: How is WebAssembly (WASM) initialized in a Next.js application?
*Answer:*
WASM files (`.wasm`) and model weight assets (`.task` or `.tflite`) are served as static binary assets from Next.js `public/` directory.
During component initialization, `@mediapipe/tasks-vision` loads the WASM runtime into memory asynchronously using `FilesetResolver.forVisionTasks()`, caching the binary in the browser for subsequent visits.

=== Q11.7: What are the landmark indices for the left and right eyes in MediaPipe?
*Answer:*
- *Left Eye Landmarks:* Upper and lower eyelid bounds include indices 362, 385, 387, 263, 373, 380.
- *Right Eye Landmarks:* Upper and lower eyelid bounds include indices 33, 160, 158, 133, 153, 144.
The EAR is calculated independently for both eyes and averaged to prevent single-eye winking fraud.

=== Q11.8: Can a student bypass Edge AI by modifying the client-side JavaScript?
*Answer:*
*Defense-in-Depth:* While client-side JavaScript can theoretically be tampered with in browser developer tools:
1. Client code is minified, bundled, and obfuscated.
2. The client must still submit the captured photo to the backend.
3. The backend independently validates EXIF metadata, GPS coordinates, and server-side submission timestamps.
4. Faculty mentors visually review attendance logs and progress report photographs, making persistent spoofing easily detectable.

=== Q11.9: What is the computational cost of running MediaPipe on a low-end mobile phone?
*Answer:*
MediaPipe models use Depthwise Separable Convolutions and quantized INT8 weights. On an average budget smartphone, inference consumes $< 15%$ CPU and $< 40 " MB"$ RAM, maintaining a smooth $25-30 " FPS"$ pipeline.

=== Q11.10: Why is WebGL / WebGPU acceleration important for Edge AI?
*Answer:*
CPUs are optimized for complex sequential instruction execution. Neural networks, however, require massive parallel matrix multiplications. WebGL exposes the device's Graphics Processing Unit (GPU) through the browser, allowing MediaPipe to parallelize tensor calculations across hundreds of GPU shader cores.

---

== Category 12: Scenario-Based & Real-World Edge Cases (10 Questions)

=== Q12.1: Scenario: A student's phone has no internet while at the office. They return to their hostel at 02:00 PM and try to mark attendance. What happens?
*Answer:*
- At 02:00 PM, the 12:00 NOON submission window has already closed.
- Furthermore, the student's GPS location is now at the hostel (miles away from the registered workplace, failing the 200m Haversine check).
- The submission is rejected.
- *Remedy:* The student must contact their faculty mentor and submit a *Late Attendance Permission Request* detailing the network outage. If approved, the mentor grants a one-time exemption allowing the student to mark attendance for that date.

=== Q12.2: Scenario: A company moves its office to a new building 5 km away mid-internship. How does IMS handle this?
*Answer:*
- The student's attendance would immediately fail the Haversine 200m radius check against the old coordinates.
- *Procedure:*
  1. In Student Dashboard, the student navigates to Internship Details and clicks "Request Workplace Location Update".
  2. The student pins the new office location on the Leaflet map.
  3. The status of the workplace geofence reverts to `PENDING_MENTOR_APPROVAL`.
  4. The faculty mentor receives an automated notification, verifies the company's address change, and clicks "Approve".
  5. The new coordinates become active, and future check-ins succeed.

=== Q12.3: Scenario: Two students are interning at the exact same company. Can they mark attendance for each other?
*Answer:*
*No:*
1. Each student must log in using their own unique credentials protected by BCrypt and individual JWTs.
2. Edge AI requires live facial landmark detection matching the student's profile.
3. Simultaneous submissions from the same IP or device session are flagged in audit logs.

=== Q12.4: Scenario: An intern works on a national holiday (e.g., Independence Day). How is this recorded?
*Answer:*
- By default, national holidays are registered as `COMPANY_HOLIDAY` exceptions.
- If the company explicitly requires the student to work for an emergency release, the student or mentor registers an `EXTRA_WORKDAY` exception for that specific date.
- The date is converted to an expected working day, allowing the student to mark attendance and earn credit.

=== Q12.5: Scenario: A student submits a Weekly Progress Report for Week 3 before submitting Week 1. Is this allowed?
*Answer:*
- The system enforces sequential compliance: progress reports must be submitted in chronological sequence.
- Attempting to submit Week 3 while Week 1 or Week 2 remains unsubmitted triggers a validation error: *"Previous reporting periods must be completed before submitting subsequent weeks."*

=== Q12.6: Scenario: A student claims they were present, but the dashboard shows ABSENT. How does the mentor investigate?
*Answer:*
The mentor opens the *Student Attendance Audit Trail*:
1. Inspects the `attendance_records` table: did a submission occur?
2. If status is `ABSENT` with source `SYSTEM_AUTOMATIC`, no submission was recorded before 12:00 NOON.
3. If an attempt was rejected, the audit log shows the exact failure reason (e.g., `GPS_DISTANCE_EXCEEDED: 450m` or `ACCURACY_TOO_POOR: 320m`).
4. If a genuine glitch occurred, the mentor uses administrative override to correct the status to `PRESENT`.

=== Q12.7: Scenario: A student's registered internship ends on Friday, but they submit a report on Sunday. Does the system allow it?
*Answer:*
*Yes:* Report submission deadlines typically allow a grace period (e.g., 5 days following the conclusion of a reporting cycle). However, the student *cannot* mark daily attendance for Saturday or Sunday because the internship's authoritative date lifecycle marked it `COMPLETED` on Friday.

=== Q12.8: Scenario: The database server runs out of disk space during peak morning submissions. What happens?
*Answer:*
- PostgreSQL enters read-only emergency mode to protect WAL consistency; incoming writes fail.
- Spring Boot's `@Transactional` boundaries catch the database exception and roll back all active transactions, preventing partial data corruption.
- Spring Boot returns `503 Service Unavailable` with friendly messages.
- *Recovery:* Administrators expand storage volume; PostgreSQL resumes normal operation; students are granted a 2-hour late submission window.

=== Q12.9: Scenario: A student attempts to upload a 50MB RAW image file for report verification. How is it handled?
*Answer:*
1. *Frontend Validation:* Client-side file input checks `file.size <= 5 * 1024 * 1024` and MIME type (`image/jpeg`, `image/png`). Rejects the upload immediately before network transmission.
2. *Backend Defense:* Spring Boot's `spring.servlet.multipart.max-file-size=5MB` rejects oversized payloads with `MaxUploadSizeExceededException` (HTTP 413 Payload Too Large).

=== Q12.10: Scenario: A faculty mentor leaves the institution mid-semester. How are their assigned students managed?
*Answer:*
- The III Cell Incharge opens `/admin/mentors`.
- Selects the departing mentor and clicks "Reallocate Students".
- Selects the replacement faculty mentor.
- The backend executes a bulk update: `UPDATE internships SET mentor_id = :newMentorId WHERE mentor_id = :oldMentorId AND status = 'ONGOING'`.
- All historical reports and attendance remain completely intact, and the new mentor instantly gains review privileges.

---

== Category 13: Accreditation, Compliance & Institutional Impact (10 Questions)

=== Q13.1: How does IMS directly support NBA (National Board of Accreditation) Tier-I / Tier-II criteria?
*Answer:*
NBA Accreditation evaluates outcome-based education (OBE):
- *Criterion 4 (Students' Performance):* Requires documented industrial training and internships.
- *Criterion 7 (Industry-Institute Interaction):* Evaluates the structure and rigor of internship monitoring.
- IMS provides:
  1. Direct mapping of internship tasks to Program Outcomes (POs) and Program Specific Outcomes (PSOs).
  2. Objective, verifiable attendance records that prove real industrial presence.
  3. Continuous evaluation rubrics from faculty mentors and industry supervisors.
  4. Instant generation of standardized compliance audit dossiers.

=== Q13.2: What are Program Outcomes (POs), and how does an internship satisfy them?
*Answer:*
POs are statements that describe what students are expected to know and be able to do by graduation (prescribed by the Washington Accord):
- *PO1 (Engineering Knowledge):* Applying theoretical computer science principles to production codebases.
- *PO5 (Modern Tool Usage):* Learning enterprise tools (Docker, Git, Spring Boot, Next.js).
- *PO8 (Ethics):* Maintaining professional work ethics, punctual attendance, and intellectual property confidentiality.
- *PO9 (Individual and Team Work):* Collaborating with industry professionals in multidisciplinary teams.
- *PO10 (Communication):* Authoring weekly technical progress reports and final project presentations.

=== Q13.3: How does IMS support NAAC (National Assessment and Accreditation Council) audits?
*Answer:*
NAAC Criterion 1.3 (Curriculum Enrichment) and Criterion 3.5 (Collaborations):
- Requires statistical proof of experiential learning through internships.
- IMS provides instantaneous one-click exports of quantitative institutional metrics: total students placed, gender ratios, industry domain distributions, and completion percentages.

=== Q13.4: Why is tamper-evident logging required for institutional records?
*Answer:*
Institutional accreditation bodies inspect records to verify that institutions do not award grades or attendance retroactively. Immutable audit logging (recording exact timestamps, IP addresses, and user roles for every status change) guarantees that student evaluations represent authentic, timely academic tracking.

=== Q13.5: How does the Continuous Internal Evaluation (CIE) rubric function in IMS?
*Answer:*
Instead of assigning an arbitrary final grade at the end of the semester:
- Mentors grade 8 to 12 Weekly Reports (weight: 40%).
- Mentors grade 2 to 3 Monthly Synthesis Reports (weight: 30%).
- Attendance percentage contributes to professional punctuality (weight: 15%).
- Final Industry Supervisor Feedback contributes to industrial performance (weight: 15%).
- IMS aggregates these weighted scores automatically into the final institutional CIE grade.

=== Q13.6: What is AICTE's mandate regarding undergraduate engineering internships?
*Answer:*
AICTE mandates a minimum of *14 to 20 credits* of internship/entrepreneurial activities for undergraduate engineering students (equivalent to 6 to 8 weeks of full-time internship). IMS ensures that every graduating student fulfills the requisite number of certified working days.

=== Q13.7: How does IMS handle student feedback on industry companies?
*Answer:*
At the conclusion of an internship, students complete an exit survey evaluating the company: work culture, mentorship quality, relevance of technical tasks, and stipend fairness. This data helps the III Cell identify premier hiring partners and blacklist exploitative organizations.

=== Q13.8: How are exported PDF dossiers formatted to satisfy academic inspection teams?
*Answer:*
Generated dossiers include:
- Official university emblem and department header.
- Student registration, USN/Roll Number, and batch year.
- Company registration certificate number and workplace address.
- Day-by-day attendance log with verification source.
- Complete weekly task logs, mentor rubrics, and site photographs.
- Digital audit timestamps and college seal placeholder.

=== Q13.9: How does IMS promote green campus initiatives?
*Answer:*
A single cohort of 500 students submitting 12 weekly reports and 3 monthly reports over a semester consumes over *30,000 sheets of paper* (approx. 3 trees) in manual logbooks. IMS digitizes the entire lifecycle end-to-end, achieving a 100% paperless operation.

=== Q13.10: How does the system ensure equity for students with physical disabilities or remote work assignments?
*Answer:*
For certified remote/work-from-home (WFH) internships approved by the III Cell:
- The system allows the workplace geofence to be registered at the student's residential address, or configures the internship with `GEOFENCE_EXEMPT` mode.
- Attendance is validated via Edge AI facial liveness and periodic task submissions without enforcing commercial office GPS boundaries.

---

== Category 14: Personal Contribution & Engineering Depth (10 Questions)

=== Q14.1: What was your specific individual contribution to this project?
*Answer:*
I designed and implemented the full-stack architecture end-to-end:
1. Engineered the relational schema across 60 Flyway migrations in PostgreSQL.
2. Developed the complete Spring Boot 3.4.5 backend services, including stateless JWT security, Haversine GPS validation, EXIF metadata extraction, and PDFBox document generation.
3. Built the Next.js 16 frontend with interactive Leaflet geofencing, MediaPipe WebAssembly face mesh liveness, and responsive Tailwind layouts.
4. Architected and deployed the Node.js Fastify AI sidecar microservice running ONNX Hugging Face transformer models for automated resume parsing and semantic skill matching.
5. Diagnosed and resolved complex distributed bugs, including cross-dashboard attendance reconciliation and UTC timezone drift.

=== Q14.2: What was the most difficult bug you encountered, and how did you resolve it?
*Answer:*
*The Cross-Dashboard Attendance Inconsistency Bug:*
Students who attended multiple days showed conflicting attendance totals across the Student, Mentor, and Admin dashboards (e.g., Student dashboard showed 38 days, Mentor showed 2 present and 36 absent).
*Diagnosis:*
Three separate SQL aggregation queries had evolved independently in different controllers. One query failed to filter by `internship_id` (aggregating old internships), another treated unapproved late submissions as absences, and a third suffered from UTC date shift.
*Resolution:*
I centralized all attendance aggregation logic into one authoritative service: `StudentAttendanceDirectoryService.java`. I unified the mathematical formulas, enforced Asia/Kolkata timezone normalization, and updated all dashboards to query this single source of truth.

=== Q14.3: If you were given another 6 months to work on this project, what major feature would you build?
*Answer:*
I would build an *Autonomous Real-Time Anomaly Detection Engine*:
- Using unsupervised machine learning (Isolation Forests or Autoencoders) to analyze student check-in telemetry patterns.
- Detecting subtle behavioral anomalies: identical check-in times across groups of students, anomalous accelerometer/gyroscope movement during photo capture, or sudden network IP hopping.
- In addition, I would develop native iOS and Android applications using React Native with hardware-backed biometric Secure Enclave integration.

=== Q14.4: How did you ensure your code is clean, maintainable, and adheres to SOLID principles?
*Answer:*
- *Single Responsibility Principle (SRP):* Separated controllers (HTTP handling), services (business logic), repositories (data access), and specialized helpers (Haversine calculator, EXIF extractor).
- *Open/Closed Principle (OCP):* Used strategy interfaces for attendance verification, allowing new verification modes to be added without modifying existing submission code.
- *Liskov Substitution Principle (LSP):* Derived repository interfaces seamlessly substitute Spring Data `JpaRepository`.
- *Interface Segregation Principle (ISP):* Kept DTOs and API interfaces focused and lean.
- *Dependency Inversion Principle (DIP):* High-level services depend on repository abstractions rather than concrete database drivers.

=== Q14.5: What coding standards and linters were used in the project?
*Answer:*
- *Frontend:* ESLint with Next.js Core Web Vitals config and Prettier for automated code formatting. Strict TypeScript compilation (`noImplicitAny: true`).
- *Backend:* Checkstyle enforcing Google Java Style Guide conventions, Lombok for boilerplate elimination, and SpotBugs for static bytecode defect analysis.

=== Q14.6: How did you handle configuration management across development and production environments?
*Answer:*
Using Spring Profiles (`application-dev.properties` and `application-prod.properties`):
- Dev profile: connects to local PostgreSQL container, enables detailed SQL query logging (`show-sql: true`), and uses permissive CORS.
- Prod profile: reads credentials exclusively from secure environment variables, disables SQL logging, enforces HTTPS HSTS, and uses production database connection pool sizing.

=== Q14.7: What browser APIs did you explore that didn't make it into the final build?
*Answer:*
We experimented with the *Web Bluetooth API* to detect institutional BLE (Bluetooth Low Energy) beacons placed at company entrances. While highly effective, it was shelved because many student laptops and budget smartphones lack compatible Bluetooth hardware or restrict Web Bluetooth access inside browser sandboxes. We pivoted to GPS + Edge AI liveness, which is universally accessible.

=== Q14.8: How did you verify that the mathematical calculations (Haversine, EAR, Attendance %) are correct?
*Answer:*
Via comprehensive automated JUnit 5 unit tests with parameterized test datasets:
- Fed verified global coordinate pairs (e.g., distance between London and Paris) into the Haversine calculator, asserting results within $0.01%$ of standard geodetic tables.
- Fed synthetic eye aspect coordinate arrays into the EAR calculator to assert exact threshold triggers ($0.18 -> "blink"$, $0.32 -> "open"$).
- Tested attendance edge cases (0 working days, 100% holidays, leap years, odd start dates) to prevent division-by-zero crashes.

=== Q14.9: What was the biggest trade-off you had to make during system design?
*Answer:*
*The AI Model Deployment Trade-Off:*
We had to choose between running a state-of-the-art 7-billion-parameter LLM (like Llama 3 or Mistral) via an external API vs running a compact 384-dimensional ONNX transformer model locally.
- Large LLM: Richer parsing, but high API cost, latency ($3-5$ seconds), and dependency on external cloud services.
- Local ONNX: Faster ($< 200 " ms"$), completely free, runs offline, zero data privacy leakage to third-party APIs.
- *Decision:* We prioritized data privacy, zero operating cost, and sub-second response times by selecting the local ONNX transformer pipeline.

=== Q14.10: Why should the external examiner award this project an 'A' grade?
*Answer:*
Because IMS is not a trivial CRUD prototype; it is an enterprise-grade, production-hardened institutional platform:
1. Solves a high-stakes, real-world educational problem directly impacting NBA accreditation.
2. Employs advanced engineering: WebAssembly Edge AI, mathematical geofencing, ONNX NLP sidecars, and stateless JWT security with instant invalidation.
3. Exhibits exceptional data integrity: 60 versioned Flyway migrations, ACID compliance, zero N+1 queries, and unified cross-dashboard mathematics.
4. Backed by rigorous automated test suites and complete technical documentation.

---

== Category 15: Rapid-Fire Technical Terminology (15 Questions)

#table(
  columns: (1fr, 3fr),
  fill: (col, row) => if row == 0 { rgb("#1e293b") } else if calc.even(row) { rgb("#f8fafc") } else { white },
  stroke: (col, row) => if row == 0 { none } else { 0.5pt + rgb("#cbd5e1") },
  inset: 7pt,
  table.header(
    [*Technical Term*], [*One-Sentence Precision Definition*]
  ),
  [*JWT*], [An open standard (RFC 7519) defining a compact, URL-safe container for cryptographically transmitting verified claims between parties as a JSON object.],
  [*Haversine Formula*], [An essential spherical trigonometry equation calculating great-circle surface distances between two coordinate points on a sphere given their latitudes and longitudes.],
  [*Edge AI*], [Executing machine learning inference algorithms locally on client-side hardware devices rather than offloading computation to centralized cloud servers.],
  [*Flyway*], [An open-source database migration tool that applies sequential, version-controlled SQL scripts to guarantee consistent schema evolution across environments.],
  [*BCrypt*], [A password-hashing function based on the Blowfish cipher incorporating a cryptographic salt and configurable work factor to protect against brute-force attacks.],
  [*Entity Graph*], [A JPA 2.1 specification feature allowing developers to define which entity relationships should be fetched eagerly in a single SQL query, defeating the N+1 problem.],
  [*Pessimistic Locking*], [A concurrency control mechanism that places an exclusive row-level database lock (`SELECT FOR UPDATE`) on accessed data to prevent concurrent modifications.],
  [*WebAssembly (WASM)*], [A low-level binary code format that executes with near-native hardware performance inside modern web browsers alongside JavaScript.],
  [*MediaPipe*], [Google's cross-platform framework for building modular, high-performance machine learning pipelines for live perceptual data like faces and poses.],
  [*ONNX*], [Open Neural Network Exchange: an open standard format representing machine learning models to enable cross-framework and cross-platform hardware acceleration.],
  [*Fastify*], [A highly performant, low-overhead Node.js web framework focused on minimal routing latency and automatic JSON schema compilation.],
  [*Idempotency*], [The property of an API operation where making multiple identical requests produces the exact same system state and outcome as a single request.],
  [*Tailwind CSS*], [A utility-first CSS framework providing low-level styling classes that compose directly inside markup to construct custom responsive user interfaces.],
  [*Next.js App Router*], [A modern React framework architecture utilizing React Server Components, nested streaming layouts, and file-based routing.],
  [*HikariCP*], [A high-performance, lightweight JDBC connection pool engineered with lock-free micro-optimizations for minimal resource consumption and high concurrency.]
)


#pagebreak()


= Chapter 25: Quick Revision, Presentation Walkthroughs & Viva Survival Guide

This final chapter serves as your high-intensity revision handbook. Whether you have 24 hours, 1 hour, or 10 minutes before your project viva or technical interview, this chapter provides structured presentation scripts, visual cheat sheets, critical mathematical formulas, rapid-fire drills, and psychological strategies to ace your defense.

== 1. Tailored Project Presentation Pitches

=== A. The 60-Second Elevator Pitch (For Quick Intros & HR Rounds)
#quote(block: true)[
Good morning, examiners. My project is the *Internship Management System (IMS)*, a production-grade enterprise web platform designed to solve the critical problems of fraud, manual overhead, and accreditation compliance in engineering internships.

Traditional tracking relies on unverified spreadsheets and paper logbooks where students can fabricate attendance. IMS enforces *cryptographic Edge AI facial liveness detection* using Google MediaPipe in WebAssembly and *mathematical GPS geofencing* using the Haversine formula ($<= 200$m) with 12:00 NOON automated cutoffs.

The system is built on a full-stack architecture: Next.js 16 with React 19 and Tailwind CSS on the frontend, Spring Boot 3.4.5 with Java 17 LTS and PostgreSQL 15 on the backend, and a dedicated Node.js Fastify AI microservice running ONNX Hugging Face transformers for automated resume skill extraction and semantic job matching.

It provides role-based workflows for Students, Faculty Mentors, and III Cell Administrators, automating weekly progress reports, tamper-evident PDF dossiers, and NBA accreditation metrics. In summary, IMS transforms a chaotic manual process into a verified, paperless, tamper-proof academic pipeline.
]

=== B. The 3-Minute Executive Summary (For Project Viva Opening Statement)
#quote(block: true)[
Respected examiners, university internships are mandatory under AICTE and NBA guidelines, requiring students to earn industry credits. However, existing institutional tracking suffers from three major flaws: *attendance fraud*, *data desynchronization*, and *administrative audit overhead*.

To solve this, I architected IMS around three distinct core innovations:

*1. Multi-Modal Verified Attendance Subsystem:*
Instead of trusting self-reported presence, IMS validates attendance using two client-side Edge AI modes:
- A live webcam stream running 468-point 3D Face Mesh tracking in WebAssembly to detect dynamic eye blinks via the Eye Aspect Ratio formula ($"EAR" < 0.20$), completely defeating static photo spoofing.
- Mathematical GPS verification using the Haversine great-circle distance equation with an Earth radius of $6,371,000$ meters, enforcing a maximum allowable distance of 200 meters from the approved workplace.
- Support for company-specific working schedules (5-day, 6-day, 7-day) with holiday exceptions and an automated 12:00 NOON cron job that records institutional absences for non-submissions.

*2. Enterprise-Grade Backend & Data Integrity:*
- Built with Spring Boot 3.4.5, Spring Security 6, and PostgreSQL.
- Database schema evolved through 60 immutable Flyway migrations in 3NF.
- Stateless JWT authentication coupled with a database `token_version` invalidation pattern, enabling instant revocation across devices upon logout.
- JPA Entity Graphs (`@EntityGraph`) to eliminate the N+1 query problem, and a unified `StudentAttendanceDirectoryService` ensuring 100% mathematical consistency across all dashboards.

*3. Decoupled AI NLP Sidecar Microservice:*
- Built with Node.js 22 and Fastify 5.6.
- Executes ONNX Runtime machine learning models: `oksomu/resume-ner` for tokenized skill extraction and `all-MiniLM-L6-v2` for 384-dimensional vector embeddings and Cosine Similarity job recommendations.

The system is fully documented, thoroughly tested using JUnit 5 and Testcontainers, and directly produces NBA/NAAC compliance reports. I welcome your questions and look forward to demonstrating the live system.
]

=== C. The 5-Minute Technical Project Walkthrough (Standard Evaluation Script)
Use this 5-minute script when presenting slides to a panel:
1. *Slide 1 (Problem & AICTE Context - 45s):* Discuss accreditation mandates, student absenteeism, and the vulnerability of unverified paper logbooks.
2. *Slide 2 (Architecture & Tech Stack - 60s):* Explain the 3-tier model: Next.js frontend, Spring Boot monolith, PostgreSQL database, and Fastify ONNX AI microservice. Highlight why ML inference was decoupled into a sidecar to protect the JVM heap.
3. *Slide 3 (Attendance & Mathematics - 90s):* Walk through the live attendance workflow. Present the Haversine equation on the board ($R = 6,371,000$m). Explain the MediaPipe EAR equation ($"EAR" = (norm(p_2 - p_6) + norm(p_3 - p_5)) / (2 dot norm(p_1 - p_4))$) and why blink detection defeats photo presentation attacks.
4. *Slide 4 (Lifecycle, Reports & Security - 60s):* Explain the date-based internship state machine, the weekly report ceiling formula ($ceil("days" / 7)$), BCrypt cost factor 12, and JWT `token_version` revocation.
5. *Slide 5 (Impact, Results & Live Demo - 45s):* Conclude with zero paper consumption, sub-millisecond database queries via B-Tree composite indexes, and transition directly into the live software demonstration.

=== D. The 10-Minute In-Depth Viva Defense (Deep-Dive Technical Presentation)
*Structure:*
- *0:00 - 2:00:* Institutional Context, Problem Statement, and Core Requirements.
- *2:00 - 4:00:* System Architecture, End-to-End Request Lifecycle, and Data Flow Diagram.
- *4:00 - 6:30:* Deep-Dive into the Attendance Subsystem: Mathematical Derivation of Haversine, MediaPipe WASM Eye Aspect Ratio, Drew Noakes EXIF Metadata Extraction, 12:00 NOON Cron Job, and Cross-Dashboard Consistency.
- *6:30 - 8:00:* AI NLP Microservice: PDF text extraction, Hugging Face Tokenizer, ONNX Runtime, Cosine Similarity matching, and Canonical Skill Normalization.
- *8:00 - 9:00:* Database Design: 60 Flyway Migrations, 3NF Normalization, Composite Indexes, Elimination of N+1 queries.
- *9:00 - 10:00:* Live Demo and Viva Question Q&A.

---

== 2. Key Formulas and Algorithms Quick Reference Cheat Sheet

#table(
  columns: (1.2fr, 2fr, 1.8fr),
  fill: (col, row) => if row == 0 { rgb("#1e293b") } else if calc.even(row) { rgb("#f8fafc") } else { white },
  stroke: (col, row) => if row == 0 { none } else { 0.5pt + rgb("#cbd5e1") },
  inset: 7pt,
  table.header(
    [*Metric / Concept*], [*Mathematical Formula*], [*Code Implementation / Parameters*]
  ),
  [*Haversine Great-Circle Distance*],
  [$d = 2 R arcsin(sqrt(sin^2((Delta phi)/2) + cos(phi_1) cos(phi_2) sin^2((Delta lambda)/2)))$],
  [$R = 6,371,000$ meters \ Threshold: $d <= 200.0$m \ Reject if accuracy $> 200$m],

  [*Eye Aspect Ratio (EAR) Liveness*],
  [$"EAR" = (norm(p_2 - p_6) + norm(p_3 - p_5)) / (2 dot norm(p_1 - p_4))$],
  [MediaPipe 468 Landmarks \ Blink trigger: $"EAR" < 0.20$ \ Rebound: $> 0.25$ in $400$ms],

  [*Report Period Number*],
  [$"Report #" = ceil(("Elapsed Days" + 1) / 7)$],
  [Anchored to individual start date \ Week 1: Days 1–7 \ Odd start dates handled seamlessly],

  [*Attendance Percentage*],
  [$"Att %" = ("PRESENT" + 0.5 times "HALF_DAY") / "Expected Working Days" times 100$],
  [Denominator accounts for 5/6/7-day schedule minus company holidays plus extra workdays],

  [*Cosine Similarity (NLP)*],
  [$cos(theta) = (bold(u) dot bold(v)) / (norm(bold(u)) norm(bold(v))) = (sum u_i v_i) / (sqrt(sum u_i^2) sqrt(sum v_i^2))$],
  [`all-MiniLM-L6-v2` ONNX \ 384-dimensional dense vectors \ Score range: $[0.0, 1.0]$],

  [*Deterministic Skill Match*],
  [$"Match %" = (|S inter R|) / (|R|) times 100$],
  [$S$: Student canonical skills \ $R$: Opportunity mandatory skills \ Strict set intersection],

  [*BCrypt Work Factor*],
  [$"Iterations" = 2^"cost"$],
  [Cost factor 12 ($4,096$ rounds) \ Random 16-byte crypt salt \ Resistant to GPU rainbow tables]
)

---

== 3. Architecture and Technology Stack Quick Reference

#table(
  columns: (1fr, 1.5fr, 2.5fr),
  fill: (col, row) => if row == 0 { rgb("#1e293b") } else if calc.even(row) { rgb("#f8fafc") } else { white },
  stroke: (col, row) => if row == 0 { none } else { 0.5pt + rgb("#cbd5e1") },
  inset: 7pt,
  table.header(
    [*Layer*], [*Core Technologies*], [*Key Responsibilities*]
  ),
  [*Frontend*],
  [Next.js 16, React 19, TypeScript 5.8, Tailwind CSS 4.1],
  [App Router, Server & Client Components, Responsive UI, Dynamic Forms, SWR Caching],

  [*Client Hardware & Vision*],
  [HTML5 Geolocation, Leaflet 1.9, Google MediaPipe 1.0.1],
  [Browser GPS coordinates, Workplace geofence visualizer, WebAssembly Face Mesh blink tracking],

  [*Backend API*],
  [Spring Boot 3.4.5, Java 17 LTS, Spring Security 6],
  [RESTful APIs, Stateless JWT authentication, Business services, Scheduled cron jobs, PDFBox generation],

  [*Database & Persistence*],
  [PostgreSQL 15+, Hibernate 6 JPA, Flyway 10, HikariCP],
  [ACID transactions, 60 versioned SQL migrations, 3NF schema, Composite B-Tree indexes, Connection pooling],

  [*AI Microservice*],
  [Node.js 22, Fastify 5.6, ONNX Runtime, Hugging Face],
  [`oksomu/resume-ner` for skill extraction, `all-MiniLM-L6-v2` for 384d semantic vector matching]
)

---

== 4. Top 30 Rapid-Fire Viva Questions & Instant Answers

1. *What is the database migration tool?* \ Flyway, versioned from `V1` to `V60`.
2. *What is the mean radius of Earth in your Haversine code?* \ Exactly $6,371,000$ meters ($6,371$ km).
3. *What is the maximum allowable GPS distance?* \ 200.0 meters from the approved workplace center.
4. *What happens if GPS accuracy is 300 meters?* \ It is rejected because the uncertainty radius exceeds the 200m geofence.
5. *What is the daily attendance cutoff?* \ 12:00 NOON in the `Asia/Kolkata` timezone.
6. *What does the 12:00 NOON cron job do?* \ Automatically inserts `ABSENT` records for students who haven't marked attendance on working days.
7. *How does MediaPipe detect a live blink?* \ Eye Aspect Ratio (EAR) drops below $0.20$ and rebounds above $0.25$ within 400ms.
8. *How many landmarks in MediaPipe Face Mesh?* \ 468 3D facial landmarks.
9. *What library extracts image EXIF metadata in Java?* \ Drew Noakes `metadata-extractor 2.19.0`.
10. *How are stateless JWTs invalidated on logout?* \ The Token Version Pattern: incrementing `token_version` in the database.
11. *What password hashing algorithm is used?* \ BCrypt with cost factor 12 ($4,096$ iterations).
12. *How is the N+1 query problem solved?* \ Using JPA `@EntityGraph` and `JOIN FETCH` queries.
13. *Why is CSRF disabled in Spring Security?* \ Because the API is stateless and uses Bearer tokens in headers, not ambient cookies.
14. *What framework runs the AI microservice?* \ Fastify 5.6 on Node.js 22.
15. *What model extracts skills from resumes?* \ `oksomu/resume-ner` via Hugging Face Transformers.
16. *What model generates vector embeddings?* \ `onnx-community/all-MiniLM-L6-v2-ONNX`.
17. *How many dimensions in the embedding vector?* \ 384 dimensions.
18. *What metric compares job requirements with resumes?* \ Cosine Similarity and deterministic set intersection.
19. *What library generates PDF reports in the backend?* \ Apache PDFBox 2.0.32.
20. *What formula calculates weekly report numbers?* \ $ceil( ("Elapsed Days" + 1) / 7 )$.
21. *How are 5-day and 6-day workweeks handled?* \ Internship-specific `working_days_list` evaluated against local calendar weekdays.
22. *What table stores holidays and extra workdays?* \ `attendance_exceptions` (`COMPANY_HOLIDAY` vs `EXTRA_WORKDAY`).
23. *Can a student mark attendance on Sunday in a 5-day internship?* \ No, unless an `EXTRA_WORKDAY` exception has been approved.
24. *How does the system prevent two check-ins on one day?* \ PostgreSQL unique compound index on `(internship_id, attendance_date)`.
25. *Is an internship completed automatically or manually?* \ Automatically by date ($"Today" > "End Date"$); review is administrative.
26. *Why is Leaflet loaded dynamically in Next.js?* \ To prevent `window is not defined` errors during server-side rendering (SSR).
27. *What is the database connection pool?* \ HikariCP.
28. *How is SQL injection prevented?* \ JPA parameterized queries and JDBC `PreparedStatement`.
29. *How does IMS support NBA accreditation?* \ Fulfills Criterion 4 & 7 with verified attendance, rubrics, and automated dossiers.
30. *What Java LTS version is used?* \ Java 17 LTS (using Records, Pattern Matching, and Text Blocks).

---

== 5. Viva Presentation Traps & How to Avoid Them

=== Trap 1: "Anyone can spoof GPS on an Android phone using FakeGPS."
- *Wrong Response:* [No, my app blocks all spoofing.] (Examiner knows Android allows mock locations).
- *Correct Response:* [Examiner, that is a valid concern. In our client code, we check the `isMock` provider flag on supported browsers. But more importantly, IMS employs *Defense-in-Depth*: GPS cannot be submitted alone. It must be paired with either a live WebAssembly MediaPipe facial blink check with a randomized blink window, or a photo whose embedded EXIF hardware metadata and timestamps match. Furthermore, our backend checks for impossible velocity ($> 1000 " km/h"$) and stale location ages ($> 300 " s"$).]

=== Trap 2: "Why didn't you use Microservices for everything?"
- *Wrong Response:* [Monoliths are outdated; microservices are better.] (Shows lack of architectural maturity).
- *Correct Response:* [A distributed microservice architecture introduces significant distributed transaction overhead (Saga patterns, eventual consistency, network latency, operational complexity). For an institutional system of this scale, a *Modular Monolith* in Spring Boot 3 with ACID transactions in PostgreSQL provides the highest data integrity, lowest latency, and easiest deployment. We isolated *only* the AI inference into a sidecar microservice because ML tensor mathematics consumes heavy native memory that would degrade the JVM heap.]

=== Trap 3: "Why did you use Next.js instead of simple HTML/CSS/JavaScript?"
- *Wrong Response:* [Because React is trendy.]
- *Correct Response:* [Next.js 16 provides React Server Components, reducing the client JavaScript bundle size. It offers built-in nested layouts that preserve sidebar and header states across complex dashboards, route protection, TypeScript type safety matching our Java DTOs, and seamless integration with dynamic libraries like Leaflet and MediaPipe.]

=== Trap 4: "What if the student's company doesn't have an office (Remote / WFH)?"
- *Wrong Response:* [They cannot use the system.]
- *Correct Response:* [IMS natively supports Work-From-Home (WFH) internships. When approved by the III Cell, the internship is flagged as `REMOTE`. The system either pins the geofence to the student's approved residential address or switches the attendance verification pipeline to `GEOFENCE_EXEMPT` mode, validating presence solely via MediaPipe Edge AI and task logs.]

---

== 6. Psychological & Practical Viva Tips

1. *Admit What You Don't Know Gracefully:*
   If an examiner asks about a concept you are unfamiliar with (e.g., "Why didn't you use PostGIS ST_DWithin instead of Haversine in Java?"):
   - *Never bluff:* Examiners detect fabrications instantly.
   - *Say:* "That is an excellent point, sir/ma'am. PostGIS provides database-level spatial indexing (`R-Tree/GiST`) which is superior for querying millions of geographic points. In our current implementation, we computed Haversine in the Java application layer because we only evaluate a single point-to-point distance between the student and their registered workplace, avoiding the need to install native PostGIS extensions on our PostgreSQL server. However, migrating to PostGIS would be our exact next architectural step if scaling to city-wide queries."
2. *Keep the Codebase Open in Your IDE:*
   Have your IDE open with tabs set to:
   - `HaversineDistanceCalculator.java`
   - `AttendanceSubmissionService.java`
   - `StudentAttendanceDirectoryService.java`
   - `SecurityConfig.java`
   - `attendance/mark/page.tsx`
   Whenever an examiner challenges a claim, offer immediately: [I can show you the exact implementation in the source code right now.]
3. *Speak with Conviction on Data Integrity:*
   Emphasize that every feature was built with data accuracy in mind—60 Flyway migrations, single-source-of-truth service methods, and strict timezone boundaries.

*You are thoroughly prepared. You built an exceptional system. Deliver your presentation with confidence!*
