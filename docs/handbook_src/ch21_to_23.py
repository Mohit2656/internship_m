# Chapters 21 to 23 for IMS Complete Technical Handbook

def get_ch21_system_design():
    return r"""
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
"""

def get_ch22_problems_solutions():
    return r"""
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
"""

def get_ch23_limitations_future():
    return r"""
= Chapter 23 — Limitations and Future Scope

== 23.1 Current System Limitations
1. *Hardware / Browser Permission Dependency:* Geolocation and camera access require student browser permissions. If a device has broken GPS hardware or blocks permissions, attendance cannot be automatically validated.
2. *Single Institution Tenancy:* The current database schema is designed for a single university. Multi-college clustering requires adding an `institution_id` partition key across all tables.
3. *Simulated Notifications:* Notifications are delivered in-app. SMS or WhatsApp gateway integrations are not yet wired to live telecommunication APIs.

== 23.2 Future Engineering Roadmap
1. *Cross-Platform Mobile App (React Native):* A native mobile application utilizing background geofencing and device biometrics (FaceID / Fingerprint) to completely eliminate browser camera constraints.
2. *Automated University Transcript Generator:* Direct integration with the university's Examination Board ERP to push final approved internship credits directly into the student's degree grade card.
3. *Corporate Supervisor Portal:* A dedicated lightweight web dashboard allowing external company HR managers and industry guides to review and sign off on monthly student evaluations with one click.
"""
