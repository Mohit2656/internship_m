export type AttendanceResult = "PRESENT" | "PENDING_MENTOR_REVIEW" | "ABSENT";
export type VerificationStatus = "UNVERIFIED" | "VERIFIED";
export type LivenessStatus = "VERIFIED" | "FAILED" | "NOT_PERFORMED" | "HISTORICAL" | "NOT_APPLICABLE";
export type AttendanceSubmissionType = "BASIC" | "PHYSICAL_CAPTURE" | "REMOTE_CAPTURE" | "AUTO_ABSENT";
export type LocationVerificationStatus = "VERIFIED" | "OUTSIDE_RADIUS" | "INSUFFICIENT_ACCURACY" | "LOCATION_UNAVAILABLE" | "WORKPLACE_NOT_APPROVED" | "STALE_LOCATION" | "NOT_APPLICABLE";
export type AttendanceLocationEvidence = {
  latitude: number | null; longitude: number | null; gpsAccuracyMeters?: number | null;
  locationCheckPassed?: boolean | null; expectedLatitude: number | null; expectedLongitude: number | null;
  distanceMeters: number | null; geofenceRadiusMeters: number | null; workplaceAddress: string | null;
  verificationReason: string | null; locationVerificationStatus?: LocationVerificationStatus | null;
  locationCapturedAt?: string | null; workplaceRevision?: number | null;
  photoLocationSource?: "EXIF" | "VISIBLE_GEOTAG_OCR" | null;
  ocrExtractedText?: string | null; ocrConfidence?: number | null;
  dailyWorkSummary?: string | null;
};

export type AttendanceReviewStatus = "PENDING" | "APPROVED" | "REJECTED" | "MANUAL_REVIEW" | "NOT_APPLICABLE";
export type AttendanceReview = { status: AttendanceReviewStatus; revision: number; reviewerId: number | null; reviewerName: string | null; reviewedAt: string | null; reason: string | null; approvalAllowed: boolean };
export type AttendanceReviewAudit = { revision: number; previousStatus: AttendanceReviewStatus; status: AttendanceReviewStatus; reviewerId: number; reviewerName: string; reviewedAt: string; reason: string | null };
export type AttendanceAcknowledgement = { mentorId: number; seenAt: string };
export const attendanceReviewLabel = (status?: AttendanceReviewStatus) => status === "APPROVED" ? "Approved" : status === "REJECTED" ? "Rejected" : status === "MANUAL_REVIEW" ? "Manual review required" : status === "NOT_APPLICABLE" ? "Not applicable" : "Pending mentor approval";

export function locationVerificationLabel(status?: LocationVerificationStatus | null) {
  const labels: Record<LocationVerificationStatus, string> = {
    VERIFIED: "Workplace location verified",
    OUTSIDE_RADIUS: "Outside permitted workplace radius",
    INSUFFICIENT_ACCURACY: "Insufficient GPS accuracy",
    LOCATION_UNAVAILABLE: "Location unavailable",
    WORKPLACE_NOT_APPROVED: "Workplace approval required",
    STALE_LOCATION: "GPS capture too old",
    NOT_APPLICABLE: "Not applicable",
  };
  return status ? labels[status] ?? "Not assessed" : "Not assessed";
}

export type Attendance = {
  id: number;
  internshipId: number;
  attendanceDate: string;
  attendanceResult: AttendanceResult;
  verificationStatus: VerificationStatus;
  livenessStatus: LivenessStatus;
  verificationBasis: "LEGACY" | "LIVENESS" | "AUTOMATIC";
  automaticAbsent?: boolean;
  submittedLate?: boolean;
  submissionType: AttendanceSubmissionType;
  serverSubmittedAt: string;
  submissionSlot?: number | null;
  evidence?: AttendanceLocationEvidence | null;
  review?: AttendanceReview | null;
  acknowledgement?: AttendanceAcknowledgement | null;
};

export function isMentorOverriddenAutoAbsence(attendance: Attendance) {
  return attendance.submissionType === "AUTO_ABSENT" && attendance.attendanceResult === "PRESENT";
}

export function attendanceLabel(attendance: Attendance) {
  if (attendance.attendanceResult === "PENDING_MENTOR_REVIEW") return "Pending mentor review";
  if (attendance.attendanceResult === "ABSENT") return "Absent";
  if (isMentorOverriddenAutoAbsence(attendance)) return "Present — Mentor override";
  return `Present — ${livenessLabel(attendance.livenessStatus)}`;
}

export function isAutomaticAbsence(attendance: Attendance) {
  return (
    attendance.attendanceResult === "ABSENT" &&
    (attendance.automaticAbsent === true || attendance.submissionType === "AUTO_ABSENT")
  );
}

export function isAttendanceChangedByMentor(attendance: Attendance): boolean {
  return Boolean(
    attendance.review &&
    attendance.review.reviewerId != null &&
    (attendance.review.status === "APPROVED" || attendance.review.status === "REJECTED" || (attendance.review.revision ?? 0) > 0)
  );
}

export function livenessLabel(status: LivenessStatus | undefined) {
  switch (status) {
    case "VERIFIED": return "Liveness verified";
    case "FAILED": return "Liveness not confirmed";
    case "NOT_PERFORMED": return "Liveness not performed";
    case "NOT_APPLICABLE": return "Not applicable — automatic absence";
    default: return "Historical attendance — liveness not reassessed";
  }
}

export type TodayAttendance = {
  attendanceDate: string;
  attendance: Attendance | null;
  submissionDeadlineAt?: string;
  submissionOpen?: boolean;
  attendanceZone?: string;
  latePermissionEnabled?: boolean;
  lifecycleStatus?: string;
  todaySubmissions?: Attendance[];
  submissionsCount?: number;
  maxDailySubmissions?: number;
};

export function attendanceSubmissionOpen(today: TodayAttendance | null, now = Date.now()) {
  if (today?.submissionOpen === false) return false;
  const maxDaily = today?.maxDailySubmissions ?? 2;
  const count = today?.submissionsCount ?? (today?.todaySubmissions?.length ?? (today?.attendance && !isAutomaticAbsence(today.attendance) ? 1 : 0));
  if (count >= maxDaily) return false;
  return !today?.submissionDeadlineAt || now < Date.parse(today.submissionDeadlineAt);
}

export type LateAttendancePermission = {
  studentUserId: number;
  internshipId?: number;
  internshipNumber?: number;
  companyName?: string | null;
  studentName: string | null;
  uid: string | null;
  attendanceDate: string;
  enabled: boolean;
  authorizedBy: number | null;
  authorizedAt: string | null;
  attendanceZone: string;
};

export type MentorStudentAttendance = {
  studentUserId: number;
  internshipId: number;
  internshipNumber: number;
  name: string | null;
  uid: string | null;
  branchLabel: string | null;
  semester: number | null;
  companyName: string | null;
  internshipMode: string | null;
  internshipModeLabel: string | null;
  todayWorkMode: HybridWorkMode | null;
  todayAttendance: Attendance | null;
};

export type HybridWorkMode = "OFFICE" | "REMOTE";
export type AttendanceVerificationMethod = "PHYSICAL" | "REMOTE" | "BASIC" | "UNAVAILABLE";

export type AttendancePolicy = {
  internshipMode: "OFFICE_REPORTING" | "HYBRID" | "ONLINE" | "COLLEGE_REPORTING";
  todayWorkMode: HybridWorkMode | null;
  verificationMethod: AttendanceVerificationMethod;
  attendanceAlreadySubmitted: boolean;
  configurationReady: boolean;
  workplaceStatus: "NOT_REQUIRED" | "DECLARATION_REQUIRED" | "AWAITING_MENTOR_APPROVAL" | "APPROVED";
  lifecycleStatus: "NOT_STARTED" | "ACTIVE" | "ENDED" | "COMPLETED" | "TERMINATED_EARLY";
  internshipStartDate: string;
  internshipEndDate: string;
  attendanceTrackingActive: boolean;
  serverDate: string;
  maxGpsAccuracyMeters: number;
  scheduledWorkingDay?: boolean;
  scheduledDayOff?: boolean;
  approvedHoliday?: boolean;
  pendingHoliday?: boolean;
  approvedExtraWorkday?: boolean;
  workingDaysPerWeek?: number;
  workingDays?: string[];
};

export type AttendanceException = {
  id: number;
  internshipId: number;
  internshipNumber: number;
  companyName: string | null;
  studentUserId: number;
  studentName: string | null;
  uid: string | null;
  exceptionDate: string;
  exceptionType: "COMPANY_HOLIDAY" | "EXTRA_WORKDAY";
  reason: string;
  status: "PENDING" | "APPROVED" | "REJECTED";
  reviewedByName: string | null;
  reviewedAt: string | null;
  reviewRemarks: string | null;
  createdAt: string;
};

export type HybridScheduleEntry = { dayOfWeek: string; workMode: HybridWorkMode };
export type HybridSchedule = { internshipId: number; entries: HybridScheduleEntry[] };

export type AiChallenge = "BLINK" | "TURN_HEAD_LEFT" | "TURN_HEAD_RIGHT";
export type AiVerificationSession = {
  sessionId: string;
  challenge: AiChallenge;
  expiresAt: string;
};
export type AiVerificationEvidence = {
  sessionId: string;
  challenge: AiChallenge;
  faceCount: number;
  qualityPassed: boolean;
  livenessPassed: boolean;
  modelVersion: string;
};

export type InternshipLocationStatus = "PENDING" | "PENDING_MENTOR_APPROVAL" | "CONFIRMED" | "APPROVED" | "REJECTED";

export type InternshipLocation = {
  id: number;
  internshipId: number;
  latitude: number;
  longitude: number;
  geofenceRadiusMeters: number;
  status: InternshipLocationStatus;
  createdAt: string;
  updatedAt: string;
  confirmedAt: string | null;
  confirmedBy: number | null;
  placeId: string | null;
  workplaceAddress: string | null;
  workplaceName: string | null;
  companyName: string;
  revision: number; mentorDecision: "APPROVE" | "REJECT" | null; mentorReviewerId: number | null; mentorReviewedAt: string | null; mentorRemarks: string | null; iiicDecision: "APPROVE" | "REJECT" | null; iiicRemarks: string | null;
  coordinatesLocked: boolean;
};
