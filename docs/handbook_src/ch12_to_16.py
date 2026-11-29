# Chapters 12 to 16 for IMS Complete Technical Handbook

def get_ch12_progress_reports():
    return r"""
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
"""

def get_ch13_opportunities():
    return r"""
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
"""

def get_ch14_ai_service():
    return r"""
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
"""

def get_ch15_reports_analytics():
    return r"""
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
"""

def get_ch16_notifications():
    return r"""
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
"""
