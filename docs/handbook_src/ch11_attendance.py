# Chapter 11: The Attendance Subsystem (Complete Authoritative Guide)

def get_ch11_attendance():
    return r"""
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
"""
