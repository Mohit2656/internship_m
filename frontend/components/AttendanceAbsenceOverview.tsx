"use client";

import Link from "next/link";
import { Fragment, useEffect, useState } from "react";
import { api } from "@/lib/api";
import {
  Attendance,
  AttendanceExceptionSummary,
  attendanceLabel,
  groupAttendanceByDay,
  isAttendanceChangedByMentor,
  isAutomaticAbsence,
  livenessLabel,
} from "@/lib/attendance";
import { MentorRecordDelete } from "@/components/MentorRecordDelete";
import { AttendanceLocations } from "@/components/AttendanceLocations";
import { LocationVerificationResult } from "@/components/LocationVerificationResult";
import { AttendanceReviewPanel } from "@/components/AttendanceReviewPanel";
import { internshipDisplayLabel } from "@/lib/internship-label";
import { formatNumericUid } from "@/lib/uid-formatter";
import { useAcademicSessions } from "@/lib/academic-sessions";

export type AttendanceTotals = {
  submittedDays?: number;
  presentDays: number;
  absentDays: number;
  leaveDays?: number;
  halfDays?: number;
  holidays?: number;
  workingDays?: number;
  pendingDays?: number;
  totalDays: number;
  percentage: number | null;
  approvedHolidayDays?: number;
  approvedExtraWorkingDays?: number;
};
export type StudentAttendanceSummary = { studentUserId: number; internshipId: number | null; internshipNumber: number | null; uid: string | null; studentName: string | null; branch: string | null; facultyMentor: string | null; company: string | null; workflowStatus: string; attendance: AttendanceTotals; reviewSummary?: { submitted: number; gpsVerified: number; pending: number; approved: number; rejected: number; manualReview: number } };
export const formatAttendancePercentage = (value: number | null) => (value == null || isNaN(value)) ? "—" : `${value.toFixed(1)}%`;
export const formatAttendanceDays = (totals?: AttendanceTotals | null) => {
  if (!totals || totals.totalDays === 0) return "—";
  const submitted = totals.submittedDays != null ? totals.submittedDays : totals.presentDays;
  const present = totals.presentDays;
  const absent = totals.absentDays;
  const dayStr = (n: number) => n === 1 ? "1 Day" : `${n} Days`;
  if (absent > 0) {
    return `${submitted} Submitted (${present} Present, ${absent} Absent)`;
  }
  return `${dayStr(submitted)} (${present} Present)`;
};

export type InternshipSummary = { id: number; internshipNumber: number; companyName: string | null; internshipMode: string | null };
type History = {
  studentUserId: number;
  attendanceZone: string;
  totals: AttendanceTotals;
  records: Attendance[];
  internships?: InternshipSummary[];
  selectedInternshipId?: number | null;
  workingDays?: string | null;
  exceptions?: AttendanceExceptionSummary[];
};
export function StudentAttendanceHistory({ role, studentId, initialInternshipId, name, onBack, onChanged, id }: { role: "ADMIN" | "MENTOR"; studentId: number; initialInternshipId?: number | null; name: string; onBack: () => void; onChanged?: () => void; id?: string }) {
  const [history, setHistory] = useState<History | null>(null);
  const [selectedInternshipId, setSelectedInternshipId] = useState<number | null>(initialInternshipId ?? null);
  const [error, setError] = useState("");
  const [revision, setRevision] = useState(0);
  const [filter, setFilter] = useState<"ALL" | "PRESENT" | "ABSENT" | "PENDING">("ALL");
  const [dateSearch, setDateSearch] = useState("");

  useEffect(() => {
    const abort = new AbortController(); setError("");
    const params = selectedInternshipId ? { internshipId: selectedInternshipId } : undefined;
    api.get<History>(`/${role.toLowerCase()}/attendance/students/${studentId}`, { signal: abort.signal, params })
      .then(({ data }) => {
        if (!abort.signal.aborted) {
          setHistory(data);
          if (data.selectedInternshipId && selectedInternshipId !== data.selectedInternshipId) {
            setSelectedInternshipId(data.selectedInternshipId);
          }
        }
      })
      .catch(() => { if (!abort.signal.aborted) setError("Attendance history could not be loaded. Access may have changed."); });
    return () => abort.abort();
  }, [role, studentId, selectedInternshipId, revision]);

  const activeId = history?.selectedInternshipId ?? selectedInternshipId ?? (history?.internships?.[0]?.id ?? null);
  const activeInternship = history?.internships?.find(i => i.id === activeId);

  const dayGroups = groupAttendanceByDay(history?.records ?? [], history?.exceptions ?? [], history?.workingDays);

  const totalRecordedDays = dayGroups.length;
  const presentDaysCount = dayGroups.filter(g => g.hasPresent).length;
  const absentDaysCount = dayGroups.filter(g => g.hasAbsent).length;
  const pendingDaysCount = dayGroups.filter(g => g.hasPending).length;

  const q = dateSearch.trim().toLowerCase();
  const filteredDays = dayGroups.filter(day => {
    if (q && !day.date.toLowerCase().includes(q) && !day.weekday.toLowerCase().includes(q)) return false;
    if (filter === "PRESENT") return day.hasPresent;
    if (filter === "ABSENT") return day.hasAbsent;
    if (filter === "PENDING") return day.hasPending;
    return true;
  });

  return <section id={id} className="mt-5 w-full max-w-full overflow-hidden rounded-xl border border-slate-200 bg-white p-5" aria-label={`Attendance history for ${name}`}>
    <button type="button" data-button-variant="outline" onClick={onBack} className="text-sm">Back to student list</button>
    <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
      <h3 className="text-lg font-bold text-slate-950">
        Attendance history: {name}
        {activeInternship && history?.internships && history.internships.length > 1 && (
          <span className="ml-2 text-sm font-semibold text-blue-700">
            (Internship {activeInternship.internshipNumber}{activeInternship.companyName ? ` — ${activeInternship.companyName}` : ""})
          </span>
        )}
      </h3>
    </div>

    {history?.internships && history.internships.length > 1 && (
      <div className="mt-4 flex flex-wrap gap-2 border-b border-slate-200 pb-3" role="tablist" aria-label="Internship tabs">
        {history.internships.map(internship => {
          const active = internship.id === activeId;
          return (
            <button
              key={internship.id}
              type="button"
              role="tab"
              aria-selected={active}
              onClick={() => setSelectedInternshipId(internship.id)}
              className={`rounded-lg px-4 py-2 text-sm font-semibold transition-colors ${active
                ? "border border-blue-300 bg-blue-50 text-blue-900 shadow-sm"
                : "border border-transparent bg-slate-100 text-slate-700 hover:bg-slate-200 hover:text-slate-900"
                }`}
            >
              Internship {internship.internshipNumber}{internship.companyName ? ` — ${internship.companyName}` : ""}
            </button>
          );
        })}
      </div>
    )}

    {error ? <p role="alert" className="mt-4 text-red-700">{error}</p> : !history ? <p role="status" className="mt-4 text-slate-500">Loading attendance history...</p> : <>
      <p className="mt-3 font-semibold text-slate-900">
        {history.totals.presentDays} present{history.totals.absentDays > 0 ? ` · ${history.totals.absentDays} absent` : ""}
        {(history.totals.pendingDays ?? 0) > 0 ? ` · ${history.totals.pendingDays} pending review` : ""}
        {history.totals.workingDays != null && history.totals.workingDays > 0 ? ` · ${history.totals.workingDays * 2} expected submissions (${history.totals.workingDays} working days)` : ""}
        {history.totals.percentage != null ? ` (${history.totals.percentage.toFixed(1)}%)` : ""}
        {history.totals.approvedHolidayDays != null && history.totals.approvedHolidayDays > 0 ? ` · ${history.totals.approvedHolidayDays} Approved Holidays` : ""}
        {history.totals.approvedExtraWorkingDays != null && history.totals.approvedExtraWorkingDays > 0 ? ` · ${history.totals.approvedExtraWorkingDays} Extra Workdays` : ""}
      </p>
      <p className="mt-2 text-xs text-slate-500">Totals are calculated against registered company working schedules, excluding approved holidays and unscheduled days. Times use {history.attendanceZone}.</p>

      {/* Filters & Date Search */}
      <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            aria-pressed={filter === "ALL"}
            onClick={() => setFilter("ALL")}
            className={`compact-btn rounded-xl px-3 py-1.5 text-xs font-semibold transition-colors ${
              filter === "ALL" ? "bg-slate-900 text-white" : "bg-slate-100 text-slate-700 hover:bg-slate-200"
            }`}
          >
            All ({totalRecordedDays})
          </button>
          <button
            type="button"
            aria-pressed={filter === "PRESENT"}
            onClick={() => setFilter("PRESENT")}
            className={`compact-btn rounded-xl px-3 py-1.5 text-xs font-semibold transition-colors ${
              filter === "PRESENT" ? "bg-emerald-700 text-white" : "bg-emerald-50 text-emerald-800 hover:bg-emerald-100"
            }`}
          >
            Present ({presentDaysCount})
          </button>
          <button
            type="button"
            aria-pressed={filter === "ABSENT"}
            onClick={() => setFilter("ABSENT")}
            className={`compact-btn rounded-xl px-3 py-1.5 text-xs font-semibold transition-colors ${
              filter === "ABSENT" ? "bg-red-700 text-white" : "bg-red-50 text-red-800 hover:bg-red-100"
            }`}
          >
            Absent ({absentDaysCount})
          </button>
          {pendingDaysCount > 0 && (
            <button
              type="button"
              aria-pressed={filter === "PENDING"}
              onClick={() => setFilter("PENDING")}
              className={`compact-btn rounded-xl px-3 py-1.5 text-xs font-semibold transition-colors ${
                filter === "PENDING" ? "bg-amber-600 text-white" : "bg-amber-50 text-amber-800 hover:bg-amber-100"
              }`}
            >
              Pending Review ({pendingDaysCount})
            </button>
          )}
        </div>

        <div className="flex w-full items-center gap-2 sm:w-auto">
          <label className="sr-only" htmlFor={`history-date-filter-${studentId}`}>Filter by date</label>
          <input
            id={`history-date-filter-${studentId}`}
            type="text"
            placeholder="Filter by date (YYYY-MM)"
            value={dateSearch}
            onChange={e => setDateSearch(e.target.value)}
            className="w-full rounded-xl border border-slate-300 px-3 py-1.5 text-xs outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100 sm:w-56"
          />
          {dateSearch && (
            <button type="button" onClick={() => setDateSearch("")} className="text-xs text-slate-500 hover:text-slate-800">
              Clear
            </button>
          )}
        </div>
      </div>

      {filteredDays.length === 0 ? (
        <p className="mt-4 py-6 text-center text-sm text-slate-500">
          {dateSearch || filter !== "ALL" ? "No attendance records match the current filter." : "No attendance records yet."}
        </p>
      ) : (
        <div className="mt-4 w-full overflow-x-auto">
          <table className="w-full min-w-[950px] border-collapse text-left text-sm text-slate-900">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50/75 text-xs font-bold uppercase tracking-wider text-slate-500">
                <th className="p-3 whitespace-nowrap">Date</th>
                <th className="p-3 whitespace-nowrap">Slot</th>
                <th className="p-3">Status &amp; Verification</th>
                <th className="p-3 whitespace-nowrap">Submission Time</th>
                <th className="p-3">Location &amp; Liveness</th>
                <th className="p-3 whitespace-nowrap">Mentor Approval</th>
                {role === "MENTOR" && <th className="p-3 whitespace-nowrap">Actions</th>}
              </tr>
            </thead>
            {filteredDays.map(day => {
              const daySummaryBadge = day.isHoliday ? (
                <span className={`inline-block rounded-full border px-2 py-0.5 text-[11px] font-bold ${
                  day.holidayStatus === "APPROVED"
                    ? "border-purple-200 bg-purple-50 text-purple-700"
                    : "border-blue-200 bg-blue-50 text-blue-700"
                }`}>
                  {day.holidayStatus === "APPROVED" ? "Holiday (Approved)" : "Holiday Declared"}
                </span>
              ) : day.isOffDay ? (
                <span className="inline-block rounded-full border border-slate-200 bg-slate-100 px-2 py-0.5 text-[11px] font-bold text-slate-700">
                  Scheduled Off
                </span>
              ) : day.allPresent ? (
                <span className="inline-block rounded-full border border-emerald-200 bg-emerald-50 px-2 py-0.5 text-[11px] font-bold text-emerald-700">
                  {day.records.length > 1 ? "2/2 Present" : "Present"}
                </span>
              ) : day.hasPresent && day.hasAbsent ? (
                <span className="inline-block rounded-full border border-amber-200 bg-amber-50 px-2 py-0.5 text-[11px] font-bold text-amber-700">
                  1/2 Present
                </span>
              ) : day.hasPending ? (
                <span className="inline-block rounded-full border border-amber-200 bg-amber-50 px-2 py-0.5 text-[11px] font-bold text-amber-700">
                  Pending
                </span>
              ) : (
                <span className="inline-block rounded-full border border-red-200 bg-red-50 px-2 py-0.5 text-[11px] font-bold text-red-700">
                  Absent
                </span>
              );

              return (
                <tbody key={day.date} className="border-b border-slate-200 transition-colors hover:bg-slate-50/40">
                  {day.isHoliday ? (
                    <tr className="align-top">
                      <td className="border-r border-slate-100 bg-slate-50/30 p-3 align-top font-semibold text-slate-900 whitespace-nowrap">
                        <div className="text-sm font-bold text-slate-900">{day.date}</div>
                        <div className="text-xs font-medium text-slate-500">{day.weekday}</div>
                        <div className="mt-1.5">{daySummaryBadge}</div>
                      </td>
                      <td className="p-3 whitespace-nowrap">
                        <span className="inline-flex items-center gap-1 rounded border border-purple-200 bg-purple-50 px-2 py-0.5 text-xs font-semibold text-purple-700">
                          Full Day
                        </span>
                      </td>
                      <td className="p-3">
                        <span className="inline-block rounded-full border border-purple-200 bg-purple-100 px-2.5 py-0.5 text-xs font-bold text-purple-800">
                          Company Holiday
                        </span>
                        {day.holidayReason && (
                          <p className="mt-1 text-xs font-medium text-slate-700">Reason: {day.holidayReason}</p>
                        )}
                        <p className="mt-0.5 text-[11px] text-slate-500">Excused — No attendance submission required</p>
                      </td>
                      <td className="p-3 text-xs text-slate-600 whitespace-nowrap">
                        <span className="block font-medium text-slate-800">Holiday declared</span>
                        <span className="mt-0.5 block text-[11px] text-slate-500">Excused day</span>
                      </td>
                      <td className="p-3 text-xs text-slate-600">
                        <span className="font-medium text-slate-500">Not required — Excused</span>
                      </td>
                      <td className="p-3 text-xs whitespace-nowrap">
                        <span className={`font-semibold ${day.holidayStatus === "APPROVED" ? "text-emerald-700" : "text-amber-700"}`}>
                          {day.holidayStatus === "APPROVED" ? "Approved by Mentor" : "Pending Mentor Verification"}
                        </span>
                      </td>
                      {role === "MENTOR" && <td className="p-3 text-xs text-slate-400">—</td>}
                    </tr>
                  ) : day.isOffDay ? (
                    <tr className="align-top">
                      <td className="border-r border-slate-100 bg-slate-50/30 p-3 align-top font-semibold text-slate-900 whitespace-nowrap">
                        <div className="text-sm font-bold text-slate-900">{day.date}</div>
                        <div className="text-xs font-medium text-slate-500">{day.weekday}</div>
                        <div className="mt-1.5">{daySummaryBadge}</div>
                      </td>
                      <td className="p-3 whitespace-nowrap">
                        <span className="inline-flex items-center gap-1 rounded border border-slate-200 bg-slate-100 px-2 py-0.5 text-xs font-semibold text-slate-600">
                          Non-working
                        </span>
                      </td>
                      <td className="p-3">
                        <span className="inline-block rounded-full border border-slate-200 bg-slate-100 px-2.5 py-0.5 text-xs font-bold text-slate-700">
                          Scheduled Day Off
                        </span>
                        <p className="mt-0.5 text-[11px] text-slate-500">Non-working schedule day — Excused</p>
                      </td>
                      <td className="p-3 text-xs text-slate-500 whitespace-nowrap">—</td>
                      <td className="p-3 text-xs text-slate-500">Not applicable</td>
                      <td className="p-3 text-xs font-medium text-slate-600 whitespace-nowrap">Excused</td>
                      {role === "MENTOR" && <td className="p-3 text-xs text-slate-400">—</td>}
                    </tr>
                  ) : (
                    day.records.map((record, idx) => {
                      const isAbsent = record.attendanceResult === "ABSENT" || isAutomaticAbsence(record);
                      const isPending = record.attendanceResult === "PENDING_MENTOR_REVIEW";
                      const isChangedByMentor = isAttendanceChangedByMentor(record);
                      const submittedAtText =
                        !isAutomaticAbsence(record) && record.serverSubmittedAt
                          ? new Intl.DateTimeFormat("en-IN", {
                              dateStyle: "medium",
                              timeStyle: "short",
                              timeZone: history.attendanceZone,
                            }).format(new Date(record.serverSubmittedAt))
                          : null;
                      const isFirst = idx === 0;

                      return (
                        <tr key={record.id} className={`align-top ${!isFirst ? "border-t border-slate-100" : ""}`}>
                          {isFirst && (
                            <td
                              rowSpan={day.records.length}
                              className="border-r border-slate-100 bg-slate-50/30 p-3 align-top font-semibold text-slate-900 whitespace-nowrap"
                            >
                              <div className="text-sm font-bold text-slate-900">{day.date}</div>
                              <div className="text-xs font-medium text-slate-500">{day.weekday}</div>
                              <div className="mt-1.5">{daySummaryBadge}</div>
                            </td>
                          )}
                          <td className="p-3 whitespace-nowrap">
                            <span
                              className={`inline-flex items-center gap-1 rounded border px-2 py-0.5 text-xs font-semibold ${
                                (record.submissionSlot ?? idx + 1) === 1
                                  ? "border-blue-200 bg-blue-50 text-blue-700"
                                  : "border-indigo-200 bg-indigo-50 text-indigo-700"
                              }`}
                            >
                              Slot #{record.submissionSlot ?? idx + 1}
                            </span>
                          </td>
                          <td className="p-3">
                            {isChangedByMentor ? (
                              <div>
                                <span
                                  className={`inline-block rounded-full border px-2.5 py-0.5 text-xs font-bold ${
                                    record.attendanceResult === "PRESENT"
                                      ? "border-emerald-300 bg-emerald-100 text-emerald-800"
                                      : "border-red-300 bg-red-100 text-red-800"
                                  }`}
                                >
                                  {record.attendanceResult === "PRESENT" ? "Present" : "Absent"}
                                </span>
                                <span
                                  className={`mt-0.5 block text-[11px] font-medium ${
                                    record.attendanceResult === "PRESENT" ? "text-emerald-700" : "text-red-700"
                                  }`}
                                >
                                  (changed by mentor)
                                </span>
                              </div>
                            ) : (
                              <span
                                className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-bold ${
                                  isAbsent
                                    ? "bg-red-50 text-red-700"
                                    : isPending
                                    ? "bg-amber-50 text-amber-800"
                                    : "bg-emerald-50 text-emerald-800"
                                }`}
                              >
                                {attendanceLabel(record)}
                              </span>
                            )}
                            {record.attendanceResult === "PRESENT" && (
                              <div className="mt-1">
                                <LocationVerificationResult evidence={record.evidence} />
                              </div>
                            )}
                            {record.evidence?.dailyWorkSummary && (
                              <p className="mt-2 max-w-sm whitespace-pre-wrap text-xs italic text-slate-600">
                                &ldquo;{record.evidence.dailyWorkSummary}&rdquo;
                              </p>
                            )}
                          </td>
                          <td className="p-3 text-xs text-slate-600 whitespace-nowrap">
                            {isAutomaticAbsence(record) ? (
                              <span>Automatic — day elapsed</span>
                            ) : (
                              <>
                                <span className="block font-medium text-slate-800">
                                  {submittedAtText ?? "Submitted"}
                                </span>
                                <span className="mt-0.5 block text-[11px] text-slate-500">
                                  {record.submittedLate ? "Late · mentor permission" : "Student submission"}
                                </span>
                              </>
                            )}
                          </td>
                          <td className="p-3 text-xs text-slate-600">
                            <span className="font-medium text-slate-700">{livenessLabel(record.livenessStatus)}</span>
                            {record.evidence && (
                              <div className="mt-1">
                                <AttendanceLocations evidence={record.evidence} />
                              </div>
                            )}
                          </td>
                          <td className="p-3 text-xs text-slate-900">
                            <AttendanceReviewPanel
                              record={record}
                              role={role}
                              onChanged={() => {
                                setRevision(value => value + 1);
                                onChanged?.();
                              }}
                            />
                          </td>
                          {role === "MENTOR" && (
                            <td className="p-3 text-slate-900">
                              <MentorRecordDelete
                                kind="attendance"
                                id={record.id}
                                description={`${name} · ${record.attendanceDate}`}
                                onDeleted={() => {
                                  setRevision(value => value + 1);
                                  onChanged?.();
                                }}
                              />
                            </td>
                          )}
                        </tr>
                      );
                    })
                  )}
                </tbody>
              );
            })}
          </table>
        </div>
      )}
    </>}
  </section>;
}

export function AttendanceAbsenceOverview({ role, sessionId }: { role: "ADMIN" | "MENTOR"; sessionId?: number | null }) {
  const [rows, setRows] = useState<StudentAttendanceSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<"ALL" | "SECURED" | "NOT_SECURED">("ALL");
  const [uidSortOrder, setUidSortOrder] = useState<"ASC" | "DESC">("ASC");
  const [selected, setSelected] = useState<StudentAttendanceSummary | null>(null);
  const [revision, setRevision] = useState(0);
  const session = useAcademicSessions();
  useEffect(() => {
    const abort = new AbortController();
    setError("");
    const params = sessionId ? { sessionId, academicSessionId: sessionId } : undefined;
    api.get<StudentAttendanceSummary[]>(`/${role.toLowerCase()}/attendance/students`, { params, signal: abort.signal })
      .then(({ data }) => { if (!abort.signal.aborted) setRows(data); })
      .catch(() => { if (!abort.signal.aborted) setError("Student attendance summaries could not be loaded."); })
      .finally(() => { if (!abort.signal.aborted) setLoading(false); });
    return () => abort.abort();
  }, [role, revision, sessionId]);

  const query = search.trim().toLowerCase();

  const filtered = rows.filter(row => {
    const isSecured = row.workflowStatus !== "NOT_SECURED" && row.internshipId !== null;
    if (statusFilter === "SECURED" && !isSecured) return false;
    if (statusFilter === "NOT_SECURED" && isSecured) return false;

    if (query) {
      const text = `${row.studentName ?? ""} ${row.uid ?? ""} ${row.company ?? ""} ${row.facultyMentor ?? ""}`.toLowerCase();
      if (!text.includes(query)) return false;
    }
    return true;
  });

  const sortedAndFiltered = [...filtered].sort((a, b) => {
    const uidA = (a.uid || "").trim();
    const uidB = (b.uid || "").trim();
    const comparison = uidA.localeCompare(uidB, undefined, { numeric: true, sensitivity: "base" });
    if (comparison !== 0) {
      return uidSortOrder === "ASC" ? comparison : -comparison;
    }
    const nameComp = (a.studentName || "").localeCompare(b.studentName || "");
    if (nameComp !== 0) return nameComp;
    return (a.internshipNumber ?? 0) - (b.internshipNumber ?? 0);
  });

  const dualInternshipStudents = new Set(rows.filter(row => row.internshipNumber === 2).map(row => row.studentUserId));
  const headers = role === "MENTOR"
    ? ["", "UID", "Student Name", "Branch", "Company", "Attendance"]
    : ["", "UID", "Student Name", "Branch", "Faculty Mentor", "Company", "Attendance", "Mentor Review", "Workflow Status"];
  return <section className="mt-6 rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
    <h2 className="text-xl font-bold text-slate-950 dark:text-slate-100">{role === "MENTOR" ? "Assigned Students" : "Student Attendance"}</h2>
    <p className="mt-2 text-sm text-slate-600 dark:text-slate-400">Click the chevron next to a student to expand or collapse attendance history. Attendance displays submitted and present days on applicable working days.</p>
    
    {/* Search & Filters Toolbar */}
    <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4 items-end">
      <div className="lg:col-span-2">
        <label htmlFor="attendance-search" className="block text-xs font-bold uppercase text-slate-500 dark:text-slate-400 mb-1">
          Search
        </label>
        <input
          id="attendance-search"
          type="search"
          placeholder="Search name, UID, company…"
          value={search}
          onChange={event => setSearch(event.target.value)}
          className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100"
        />
      </div>

      <div>
        <label htmlFor="attendance-status-filter" className="block text-xs font-bold uppercase text-slate-500 dark:text-slate-400 mb-1">
          Internship Status
        </label>
        <select
          id="attendance-status-filter"
          aria-label="Internship Status"
          value={statusFilter}
          onChange={event => setStatusFilter(event.target.value as "ALL" | "SECURED" | "NOT_SECURED")}
          className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100"
        >
          <option value="ALL">All</option>
          <option value="SECURED">Secured</option>
          <option value="NOT_SECURED">Not Secured</option>
        </select>
      </div>

      <div>
        <label htmlFor="attendance-uid-sort" className="block text-xs font-bold uppercase text-slate-500 dark:text-slate-400 mb-1">
          UID Sorting
        </label>
        <select
          id="attendance-uid-sort"
          aria-label="UID Sorting"
          value={uidSortOrder}
          onChange={event => setUidSortOrder(event.target.value as "ASC" | "DESC")}
          className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-600 focus:outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100"
        >
          <option value="ASC">Ascending</option>
          <option value="DESC">Descending</option>
        </select>
      </div>
    </div>

    <div className="mt-3 flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
      <span>{sortedAndFiltered.length} student record{sortedAndFiltered.length === 1 ? "" : "s"} shown</span>
      {(search || statusFilter !== "ALL" || uidSortOrder !== "ASC") && (
        <button
          type="button"
          onClick={() => {
            setSearch("");
            setStatusFilter("ALL");
            setUidSortOrder("ASC");
          }}
          className="font-semibold text-blue-600 hover:underline dark:text-blue-400"
        >
          Reset filters
        </button>
      )}
    </div>

    {error && <p role="alert" className="mt-4 text-red-700 dark:text-red-400">{error}</p>}
    {loading ? <p role="status" className="mt-4 text-slate-500 dark:text-slate-400">Loading students...</p> : (!error || rows.length > 0) && <div className="mt-4 w-full overflow-x-auto"><table className="w-full min-w-[760px] text-left text-sm text-slate-900 dark:text-slate-100"><thead><tr className="border-b border-slate-200 text-xs font-semibold uppercase tracking-wider text-slate-600 dark:border-slate-800 dark:text-slate-400">{headers.map((label, idx) => <th key={label || `col-${idx}`} className={`break-words p-3 ${idx === 0 ? "w-10 text-center" : ""}`}>{label}</th>)}</tr></thead>
      <tbody className="divide-y divide-slate-100 dark:divide-slate-800">{sortedAndFiltered.map(row => {
        const isNotSecured = row.workflowStatus === "NOT_SECURED" || !row.internshipId;
        const expanded = !isNotSecured && selected?.studentUserId === row.studentUserId && selected?.internshipId === row.internshipId;
        const historyId = `attendance-history-${role.toLowerCase()}-${row.studentUserId}-${row.internshipId ?? "none"}`;
        const displayUid = formatNumericUid(row.uid);
        const displayMentor = row.facultyMentor && row.facultyMentor.trim() ? row.facultyMentor.trim() : "Not assigned";

        return <Fragment key={`${row.studentUserId}-${row.internshipId ?? "none"}`}>
          <tr className="transition-colors hover:bg-slate-50/70 dark:hover:bg-slate-800/50 align-middle">
            <td className="p-3 text-center w-10">
              {isNotSecured ? (
                <span className="text-slate-300 dark:text-slate-600 select-none">—</span>
              ) : (
                <button
                  type="button"
                  aria-expanded={expanded}
                  aria-controls={historyId}
                  aria-label={`${expanded ? "Collapse" : "Expand"} attendance history for ${row.studentName?.trim() || displayUid || "Student"}`}
                  className="chevron-btn"
                  onClick={() => setSelected(current => current?.studentUserId === row.studentUserId && current?.internshipId === row.internshipId ? null : row)}
                >
                  <span aria-hidden="true">{expanded ? "▾" : "▸"}</span>
                </button>
              )}
            </td>
            <td className="break-words p-3 font-medium text-slate-900 dark:text-slate-200">{displayUid}</td>
            <td className="break-words p-3 font-semibold">
              <Link
                href={`/${role.toLowerCase()}/students/${row.studentUserId}${role === "ADMIN" ? "?from=attendance" : ""}`}
                className="text-slate-950 hover:text-blue-700 hover:underline dark:text-slate-100 dark:hover:text-blue-400 inline-flex items-center gap-2 flex-wrap"
              >
                <span>{row.studentName?.trim() || "Name unavailable"}</span>
                {dualInternshipStudents.has(row.studentUserId) && row.internshipNumber ? (
                  <span className="rounded-md bg-blue-50 px-2 py-0.5 text-[11px] font-semibold text-blue-700 border border-blue-200 dark:bg-blue-950/60 dark:text-blue-300 dark:border-blue-800">
                    Internship {row.internshipNumber}
                  </span>
                ) : null}
              </Link>
            </td>
            <td className="break-words p-3 text-slate-600 dark:text-slate-400">{row.branch || "—"}</td>
            {role === "MENTOR" ? (
              <>
                <td className="break-words p-3 text-slate-600 dark:text-slate-400">{row.company || "—"}</td>
                <td className="p-3 whitespace-nowrap">
                  {isNotSecured ? (
                    <span className="inline-flex items-center rounded-md bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-800 dark:bg-amber-950/40 dark:text-amber-400">
                      Not Secured
                    </span>
                  ) : (
                    <span className="font-semibold text-slate-900 dark:text-slate-100">
                      {formatAttendanceDays(row.attendance)}
                    </span>
                  )}
                </td>
              </>
            ) : (
              <>
                <td className="break-words p-3 text-slate-700 dark:text-slate-300">{displayMentor}</td>
                <td className="break-words p-3 text-slate-600 dark:text-slate-400">{row.company || "—"}</td>
                <td className="p-3 whitespace-nowrap">
                  {isNotSecured ? (
                    <span className="inline-flex items-center rounded-md bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-800 dark:bg-amber-950/40 dark:text-amber-400">
                      Not Secured
                    </span>
                  ) : (
                    <span className="font-semibold text-slate-900 dark:text-slate-100">
                      {formatAttendanceDays(row.attendance)}
                    </span>
                  )}
                </td>
                <td className="p-3 text-xs align-middle">
                  {isNotSecured ? (
                    <span className="text-slate-400 dark:text-slate-500">—</span>
                  ) : row.reviewSummary ? (
                    <div className="space-y-1">
                      <div className="font-medium">
                        {row.reviewSummary.pending > 0 ? (
                          <span className="font-semibold text-amber-700 dark:text-amber-400">
                            {row.reviewSummary.gpsVerified > 0 ? `${row.reviewSummary.gpsVerified} Verified · ` : ""}
                            {row.reviewSummary.pending} Pending {row.reviewSummary.pending === 1 ? "Review" : "Reviews"}
                          </span>
                        ) : row.reviewSummary.submitted === 0 ? (
                          <span className="text-slate-500 dark:text-slate-400">No submissions</span>
                        ) : row.reviewSummary.approved === 0 && row.reviewSummary.rejected === 0 ? (
                          <span className="text-emerald-700 dark:text-emerald-400 font-semibold">
                            {row.reviewSummary.gpsVerified > 0
                              ? `${row.reviewSummary.gpsVerified} Verified`
                              : row.reviewSummary.manualReview > 0
                                ? `${row.reviewSummary.manualReview} Manual Review`
                                : `${row.reviewSummary.submitted} Finalized`}
                          </span>
                        ) : (
                          <span className="text-emerald-700 dark:text-emerald-400 font-semibold">
                            {row.reviewSummary.approved} Approved
                            {row.reviewSummary.rejected > 0 ? ` · ${row.reviewSummary.rejected} Rejected` : ""}
                          </span>
                        )}
                      </div>
                      <details className="group relative inline-block">
                        <summary className="cursor-pointer text-[11px] font-semibold text-blue-700 hover:underline dark:text-blue-400 list-none inline-flex items-center gap-0.5">
                          <span>View Details</span>
                          <span className="text-[9px] transition-transform group-open:rotate-180">▾</span>
                        </summary>
                        <div className="absolute left-0 top-full z-30 mt-1.5 w-64 rounded-xl border border-slate-200 bg-white p-3 shadow-xl dark:border-slate-700 dark:bg-slate-800">
                          <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-2">Review Breakdown</p>
                          <div className="space-y-1.5 text-xs text-slate-700 dark:text-slate-300">
                            <div className="flex justify-between items-center py-0.5 border-b border-slate-100 dark:border-slate-700/60">
                              <span className="text-slate-600 dark:text-slate-400">Submitted Records</span>
                              <span className="font-semibold text-slate-900 dark:text-slate-100">{row.reviewSummary.submitted}</span>
                            </div>
                            <div className="flex justify-between items-center py-0.5 border-b border-slate-100 dark:border-slate-700/60">
                              <span className="text-slate-600 dark:text-slate-400">GPS Verified</span>
                              <span className="font-semibold text-blue-700 dark:text-blue-400">{row.reviewSummary.gpsVerified}</span>
                            </div>
                            <div className="flex justify-between items-center py-0.5 border-b border-slate-100 dark:border-slate-700/60">
                              <span className="text-slate-600 dark:text-slate-400">Pending Reviews</span>
                              <span className="font-semibold text-amber-700 dark:text-amber-400">{row.reviewSummary.pending}</span>
                            </div>
                            <div className="flex justify-between items-center py-0.5 border-b border-slate-100 dark:border-slate-700/60">
                              <span className="text-slate-600 dark:text-slate-400">Manual Reviews</span>
                              <span className="font-semibold text-slate-700 dark:text-slate-300">{row.reviewSummary.manualReview}</span>
                            </div>
                            <div className="flex justify-between items-center py-0.5 border-b border-slate-100 dark:border-slate-700/60">
                              <span className="text-slate-600 dark:text-slate-400">Approved Records</span>
                              <span className="font-semibold text-emerald-700 dark:text-emerald-400">{row.reviewSummary.approved}</span>
                            </div>
                            <div className="flex justify-between items-center py-0.5">
                              <span className="text-slate-600 dark:text-slate-400">Rejected Records</span>
                              <span className="font-semibold text-red-600 dark:text-red-400">{row.reviewSummary.rejected}</span>
                            </div>
                          </div>
                        </div>
                      </details>
                    </div>
                  ) : (
                    <span className="text-slate-400">Not available</span>
                  )}
                </td>
                <td className="break-words p-3 text-slate-700 dark:text-slate-300">{row.workflowStatus.replaceAll("_", " ")}</td>
              </>
            )}
          </tr>
        </Fragment>;
      })}</tbody>
    </table>{!sortedAndFiltered.length && <p className="p-3 text-slate-500 dark:text-slate-400">No matching students.</p>}</div>}
    {selected && !(selected.workflowStatus === "NOT_SECURED" || !selected.internshipId) && (
      <StudentAttendanceHistory
        key={`${selected.studentUserId}-${selected.internshipId}`}
        id={`attendance-history-${role.toLowerCase()}-${selected.studentUserId}-${selected.internshipId ?? "none"}`}
        role={role}
        studentId={selected.studentUserId}
        initialInternshipId={selected.internshipId}
        name={selected.studentName?.trim() || formatNumericUid(selected.uid)}
        onBack={() => setSelected(null)}
        onChanged={() => setRevision(value => value + 1)}
      />
    )}
  </section>;
}
