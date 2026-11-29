# 1. Expand ch01_to_05.py with all 60 Flyway migrations table
flyway_table = r"""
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
"""

with open('docs/handbook_src/ch01_to_05.py', 'r', encoding='utf-8') as f:
    c = f.read()

# Replace the brief 5.3 section with the full 60 migrations table
old_sec = "== 5.3 Flyway Database Evolution (60 Migrations)"
if old_sec in c:
    idx = c.find(old_sec)
    end_idx = c.find("== 5.4 Soft Deletion and Data Preservation")
    c = c[:idx] + flyway_table + "\n" + c[end_idx:]
    with open('docs/handbook_src/ch01_to_05.py', 'w', encoding='utf-8') as f:
        f.write(c)
    print("ch01_to_05.py updated with full 60-migration catalog.")

