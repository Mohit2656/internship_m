# Chapters 6 to 10 for IMS Complete Technical Handbook

def get_ch06_auth():
    return r"""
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
"""

def get_ch07_student_dashboard():
    return r"""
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
"""

def get_ch08_mentor_dashboard():
    return r"""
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
"""

def get_ch09_admin_dashboard():
    return r"""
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
"""

def get_ch10_lifecycle():
    return r"""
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
"""
