"use client";

import axios from "axios";
import Link from "next/link";
import { useEffect, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { BackButton } from "@/components/BackButton";
import { StudentCompletionGate } from "@/components/StudentCompletionGate";
import { api } from "@/lib/api";
import {
  Attendance,
  attendanceLabel,
  isAutomaticAbsence,
  livenessLabel,
} from "@/lib/attendance";
import type { AttendanceTotals } from "@/components/AttendanceAbsenceOverview";
import { LocationVerificationResult } from "@/components/LocationVerificationResult";
import { AttendanceReviewFeedback } from "@/components/AttendanceReviewPanel";
import { AttendanceLocations } from "@/components/AttendanceLocations";
import { InternshipDetails } from "@/lib/internship-details";
import {
  getSelectedInternship,
  setSelectedInternship,
  getStatusBadgeClass,
  deriveInternshipStatus,
  InternshipStatusBadge,
} from "@/lib/internship-selection";

export default function StudentAttendancePage() {
  const [activeTab, setActiveTab] = useState<1 | 2>(1);
  const [internships, setInternships] = useState<InternshipDetails[]>([]);
  const [records, setRecords] = useState<Attendance[]>([]);
  const [summary, setSummary] = useState<AttendanceTotals | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [filter, setFilter] = useState<"ALL" | "PRESENT" | "ABSENT" | "PENDING">("ALL");
  const [dateSearch, setDateSearch] = useState("");

  const details1 = internships.find((i) => i.internshipNumber === 1) ?? null;
  const details2 = internships.find((i) => i.internshipNumber === 2) ?? null;

  const status1: InternshipStatusBadge = deriveInternshipStatus(details1);
  const status2: InternshipStatusBadge = deriveInternshipStatus(details2);

  // Load available internships on mount
  useEffect(() => {
    const requestedId =
      typeof window !== "undefined"
        ? new URLSearchParams(window.location.search).get("internshipId")
        : null;
    setActiveTab(getSelectedInternship());
    api
      .get<InternshipDetails[]>("/student/internship/all")
      .then(({ data }) => {
        setInternships(data);
        if (requestedId) {
          const matched = data.find((i) => String(i.id) === requestedId);
          if (matched && (matched.internshipNumber === 1 || matched.internshipNumber === 2)) {
            setActiveTab(matched.internshipNumber);
            setSelectedInternship(matched.internshipNumber);
          }
        }
      })
      .catch(() => {});
  }, []);

  // Fetch attendance records whenever activeTab or internships list changes
  useEffect(() => {
    const abort = new AbortController();
    setLoading(true);
    setError("");

    const targetInternship = activeTab === 1 ? details1 : details2;

    if (!targetInternship) {
      setRecords([]);
      setSummary(null);
      setLoading(false);
      return;
    }

    Promise.all([
      api
        .get<{ totals: AttendanceTotals }>("/student/attendance/summary", {
          params: { internshipId: targetInternship.id },
          signal: abort.signal,
        })
        .then(({ data }) => data.totals)
        .catch(() => null),
      api
        .get<Attendance[]>("/student/attendance", {
          params: { internshipId: targetInternship.id },
          signal: abort.signal,
        })
        .then(({ data }) => data),
    ])
      .then(([totals, data]) => {
        if (abort.signal.aborted) return;
        setSummary(totals);
        setRecords(
          [...data].sort(
            (a, b) =>
              b.attendanceDate.localeCompare(a.attendanceDate) ||
              (b.submissionSlot ?? 1) - (a.submissionSlot ?? 1) ||
              b.id - a.id
          )
        );
      })
      .catch((cause) => {
        if (!abort.signal.aborted) {
          if (axios.isAxiosError(cause) && (cause.response?.status === 409 || cause.response?.status === 404)) {
            setRecords([]);
            setSummary(null);
          } else {
            setError("Attendance history could not be loaded. Please try again.");
          }
        }
      })
      .finally(() => {
        if (!abort.signal.aborted) setLoading(false);
      });

    return () => abort.abort();
  }, [activeTab, details1?.id, details2?.id]);

  function handleTabChange(tab: 1 | 2) {
    setActiveTab(tab);
    setSelectedInternship(tab);
    setFilter("ALL");
    setDateSearch("");
  }

  const totalRecordedDays = records.length;
  const presentRecordCount = records.filter((r) => r.attendanceResult === "PRESENT").length;
  const absentRecordCount = records.filter(
    (r) => r.attendanceResult === "ABSENT" || isAutomaticAbsence(r)
  ).length;
  const pendingRecordCount = records.filter(
    (r) => r.attendanceResult === "PENDING_MENTOR_REVIEW"
  ).length;

  // Attendance summary counts - each daily submission counts individually (up to 2 per working day)
  const presentCount = summary?.presentDays ?? presentRecordCount;
  const absentCount = summary?.absentDays ?? absentRecordCount;
  const pendingCount = summary?.pendingDays ?? pendingRecordCount;

  const filtered = records.filter((record) => {
    if (filter === "PRESENT" && record.attendanceResult !== "PRESENT") return false;
    if (
      filter === "ABSENT" &&
      record.attendanceResult !== "ABSENT" &&
      !isAutomaticAbsence(record)
    )
      return false;
    if (
      filter === "PENDING" &&
      record.attendanceResult !== "PENDING_MENTOR_REVIEW"
    )
      return false;
    if (dateSearch.trim() && !record.attendanceDate.includes(dateSearch.trim())) {
      return false;
    }
    return true;
  });

  const activeInternship = activeTab === 1 ? details1 : details2;

  return (
    <ProtectedRoute role="STUDENT">
      <AppFrame>
        <StudentCompletionGate mode="all" sectionTitle="Attendance History">
          <main className="p-4 sm:p-6 lg:p-8 max-w-7xl mx-auto">
          <div className="mb-4">
            <BackButton fallbackHref="/student/dashboard" fallbackLabel="Back to Dashboard" fixedFallback />
          </div>

          {/* Page Header */}
          <div>
            <p className="text-sm font-semibold text-blue-700">Daily verification</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-950">
              Attendance History
            </h1>
            <p className="mt-2 text-sm text-slate-600 max-w-2xl">
              Review your complete daily attendance log, liveness checks, workplace GPS verification,
              and mentor approval history.
            </p>
          </div>

          {/* Internship Tabs */}
          {details2 && (
            <div className="mt-6">
              <div className="inline-flex items-center gap-1 rounded-lg bg-slate-100/90 p-1 border border-slate-200/80 shadow-xs" role="tablist" aria-label="Internship attendance tabs">
                <button
                  id="tab-attendance-slot-1"
                  role="tab"
                  aria-selected={activeTab === 1}
                  onClick={() => handleTabChange(1)}
                  className={`segmented-tab flex items-center gap-2 rounded-md px-3.5 py-1.5 text-xs sm:text-sm transition-all focus:outline-none focus:ring-2 focus:ring-blue-600 focus:ring-offset-1 ${
                    activeTab === 1
                      ? "bg-blue-50 text-blue-700 font-semibold border border-blue-200/90 shadow-xs"
                      : "bg-transparent text-slate-600 hover:text-slate-900 hover:bg-slate-200/50 border border-transparent font-medium"
                  }`}
                >
                  <span>Internship 1</span>
                  {details1 && (
                    <span className={`rounded-full border px-2 py-0.5 text-[10px] font-semibold ${
                      activeTab === 1 ? "border-blue-200 bg-blue-100 text-blue-800" : getStatusBadgeClass(status1)
                    }`}>
                      {status1}
                    </span>
                  )}
                </button>
                <button
                  id="tab-attendance-slot-2"
                  role="tab"
                  aria-selected={activeTab === 2}
                  onClick={() => handleTabChange(2)}
                  className={`segmented-tab flex items-center gap-2 rounded-md px-3.5 py-1.5 text-xs sm:text-sm transition-all focus:outline-none focus:ring-2 focus:ring-blue-600 focus:ring-offset-1 ${
                    activeTab === 2
                      ? "bg-blue-50 text-blue-700 font-semibold border border-blue-200/90 shadow-xs"
                      : "bg-transparent text-slate-600 hover:text-slate-900 hover:bg-slate-200/50 border border-transparent font-medium"
                  }`}
                >
                  <span>Internship 2</span>
                  <span className={`rounded-full border px-2 py-0.5 text-[10px] font-semibold ${
                    activeTab === 2 ? "border-blue-200 bg-blue-100 text-blue-800" : getStatusBadgeClass(status2)
                  }`}>
                    {status2}
                  </span>
                </button>
              </div>
            </div>
          )}

          {/* Active Internship Info banner */}
          {activeInternship && (
            <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl bg-slate-50 p-3 text-xs text-slate-600 border border-slate-200">
              <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
                <span className="font-semibold text-slate-900">{activeInternship.companyName}</span>
                <span className="text-slate-300">•</span>
                <span>{activeInternship.internshipModeLabel}</span>
                <span className="text-slate-300">•</span>
                <span>{activeInternship.startDate} to {activeInternship.endDate}</span>
                {summary?.workingDays != null && (
                  <>
                    <span className="text-slate-300">•</span>
                    <span className="font-semibold text-slate-700">
                      {summary.workingDays * 2} Expected Submissions ({summary.workingDays} {summary.workingDays === 1 ? "Working Day" : "Working Days"})
                      {summary.percentage != null ? ` · ${summary.percentage.toFixed(1)}% Present` : ""}
                    </span>
                  </>
                )}
              </div>
              <span className="font-medium text-slate-500">Internship ID: {activeInternship.id}</span>
            </div>
          )}

          {/* Attendance Stats Cards */}
          <div className="mt-6 grid grid-cols-1 gap-3 sm:grid-cols-3 sm:gap-4">
            <div className="flex flex-col justify-between rounded-2xl border border-emerald-200/80 bg-emerald-50/40 p-4 sm:p-5">
              <p className="text-[11px] font-semibold uppercase tracking-wide text-emerald-800 sm:text-xs">
                Present Entries
              </p>
              <div className="mt-3">
                <p className="text-2xl font-bold tabular-nums text-emerald-700">{presentCount}</p>
                <p className="mt-1 text-xs text-emerald-600">Verified submissions (2/day)</p>
              </div>
            </div>
            <div className="flex flex-col justify-between rounded-2xl border border-red-200/80 bg-red-50/40 p-4 sm:p-5">
              <p className="text-[11px] font-semibold uppercase tracking-wide text-red-800 sm:text-xs">
                Absent Entries
              </p>
              <div className="mt-3">
                <p className="text-2xl font-bold tabular-nums text-red-700">{absentCount}</p>
                <p className="mt-1 text-xs text-red-600">Missed or rejected (2/day)</p>
              </div>
            </div>
            <div className="flex flex-col justify-between rounded-2xl border border-amber-200/80 bg-amber-50/40 p-4 sm:p-5">
              <p className="text-[11px] font-semibold uppercase tracking-wide text-amber-800 sm:text-xs">
                Pending Review
              </p>
              <div className="mt-3">
                <p className="text-2xl font-bold tabular-nums text-amber-700">{pendingCount}</p>
                <p className="mt-1 text-xs text-amber-600">Awaiting mentor</p>
              </div>
            </div>
          </div>

          {/* Main Attendance Table Section */}
          <section
            id="daily-attendance"
            className="mt-6 rounded-2xl border border-slate-200 bg-white p-6 sm:p-7 shadow-sm"
          >
            {/* Filter Bar */}
            <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-100 pb-5">
              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  aria-pressed={filter === "ALL"}
                  onClick={() => setFilter("ALL")}
                  className={`compact-btn transition-colors ${
                    filter === "ALL"
                      ? "bg-slate-900 text-white"
                      : "bg-slate-100 text-slate-700 hover:bg-slate-200"
                  }`}
                >
                  All ({totalRecordedDays})
                </button>
                <button
                  type="button"
                  aria-pressed={filter === "PRESENT"}
                  onClick={() => setFilter("PRESENT")}
                  className={`compact-btn transition-colors ${
                    filter === "PRESENT"
                      ? "bg-emerald-700 text-white"
                      : "bg-emerald-50 text-emerald-800 hover:bg-emerald-100"
                  }`}
                >
                  Present ({presentRecordCount})
                </button>
                <button
                  type="button"
                  aria-pressed={filter === "ABSENT"}
                  onClick={() => setFilter("ABSENT")}
                  className={`compact-btn transition-colors ${
                    filter === "ABSENT"
                      ? "bg-red-700 text-white"
                      : "bg-red-50 text-red-800 hover:bg-red-100"
                  }`}
                >
                  Absent ({absentRecordCount})
                </button>
                {pendingRecordCount > 0 && (
                  <button
                    type="button"
                    aria-pressed={filter === "PENDING"}
                    onClick={() => setFilter("PENDING")}
                    className={`compact-btn transition-colors ${
                      filter === "PENDING"
                        ? "bg-amber-600 text-white"
                        : "bg-amber-50 text-amber-800 hover:bg-amber-100"
                    }`}
                  >
                    Pending Review ({pendingRecordCount})
                  </button>
                )}
              </div>

              <div className="flex w-full items-center gap-2 sm:w-auto">
                <label className="sr-only" htmlFor="date-filter-input">
                  Filter by date
                </label>
                <input
                  id="date-filter-input"
                  type="text"
                  placeholder="Filter by date (YYYY-MM)"
                  value={dateSearch}
                  onChange={(e) => setDateSearch(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 px-3 py-1.5 text-xs outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100 sm:w-56"
                />
                {dateSearch && (
                  <button
                    type="button"
                    onClick={() => setDateSearch("")}
                    className="text-xs text-slate-500 hover:text-slate-800"
                  >
                    Clear
                  </button>
                )}
              </div>
            </div>

            {/* Error & Loading States */}
            {error && (
              <p role="alert" className="mt-4 rounded-xl bg-red-50 p-4 text-sm text-red-700">
                {error}
              </p>
            )}

            {loading ? (
              <p className="mt-6 text-sm text-slate-500">Loading attendance history…</p>
            ) : !activeInternship ? (
              <div className="py-12 text-center">
                <p className="text-sm font-semibold text-slate-700">
                  Internship {activeTab} Details Not Configured
                </p>
                <p className="mt-1 text-xs text-slate-500">
                  Attendance records will become available once Internship {activeTab} details are submitted and approved.
                </p>
                <Link
                  href={`/student/internship/details${activeTab === 2 ? "?tab=2" : ""}`}
                  className="ui-button mt-4 inline-block text-xs"
                >
                  Go to Internship Details
                </Link>
              </div>
            ) : filtered.length === 0 ? (
              <div className="py-12 text-center">
                <p className="text-sm font-semibold text-slate-700">No attendance records found</p>
                <p className="mt-1 text-xs text-slate-500">
                  {dateSearch || filter !== "ALL"
                    ? "Try adjusting your filter or search query."
                    : `Daily records for ${activeInternship.companyName} will appear as your attendance is logged.`}
                </p>
              </div>
            ) : (
              /* Horizontally scrollable attendance table */
              <div className="mt-5 w-full overflow-x-auto">
                <table className="w-full min-w-[800px] text-left text-sm text-slate-900 border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 text-xs font-bold uppercase tracking-wider text-slate-500">
                      <th className="p-3 whitespace-nowrap">Date &amp; Slot</th>
                      <th className="p-3">Status &amp; Verification</th>
                      <th className="p-3 whitespace-nowrap">Submission Time</th>
                      <th className="p-3">Location &amp; Liveness</th>
                      <th className="p-3 whitespace-nowrap">Mentor Approval</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {filtered.map((record) => {
                      const isAbsent =
                        record.attendanceResult === "ABSENT" || isAutomaticAbsence(record);
                      const isPending =
                        record.attendanceResult === "PENDING_MENTOR_REVIEW";
                      const submittedAtText =
                        !isAutomaticAbsence(record) && record.serverSubmittedAt
                          ? new Intl.DateTimeFormat("en-IN", {
                              dateStyle: "medium",
                              timeStyle: "short",
                              timeZone: "Asia/Kolkata",
                            }).format(new Date(record.serverSubmittedAt))
                          : null;

                      return (
                        <tr
                          key={record.id}
                          className="hover:bg-slate-50/50 transition-colors align-top"
                        >
                          <td className="p-3 font-semibold text-slate-900 whitespace-nowrap">
                            <span>{record.attendanceDate}</span>
                            <span className="ml-2 inline-block rounded bg-slate-100 px-1.5 py-0.5 text-[11px] font-medium text-slate-600">
                              #{record.submissionSlot ?? 1}
                            </span>
                          </td>
                          <td className="p-3">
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
                            {record.attendanceResult === "PRESENT" && (
                              <div className="mt-1">
                                <LocationVerificationResult evidence={record.evidence} />
                              </div>
                            )}
                            {record.evidence?.dailyWorkSummary && (
                              <p className="mt-2 max-w-sm whitespace-pre-wrap text-xs text-slate-600 italic">
                                &ldquo;{record.evidence.dailyWorkSummary}&rdquo;
                              </p>
                            )}
                          </td>
                          <td className="p-3 text-xs text-slate-600 whitespace-nowrap">
                            {isAutomaticAbsence(record) ? (
                              <span>Automatic — day elapsed</span>
                            ) : record.submissionType === "AUTO_ABSENT" && record.attendanceResult === "PRESENT" ? (
                              <span>Mentor override (no submission)</span>
                            ) : (
                              <>
                                <span className="block font-medium text-slate-800">
                                  {submittedAtText ?? "Submitted"}
                                </span>
                                <span className="mt-0.5 block text-[11px] text-slate-500">
                                  Student submission
                                </span>
                              </>
                            )}
                          </td>
                          <td className="p-3 text-xs text-slate-600">
                            <span className="font-medium text-slate-700">
                              {record.submissionType === "AUTO_ABSENT" && record.attendanceResult === "PRESENT"
                                ? "Not applicable — mentor override"
                                : livenessLabel(record.livenessStatus)}
                            </span>
                            {record.evidence && (
                              <div className="mt-1">
                                <AttendanceLocations evidence={record.evidence} />
                              </div>
                            )}
                          </td>
                          <td className="p-3 text-xs whitespace-nowrap">
                            <AttendanceReviewFeedback record={record} />
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </section>
          </main>
        </StudentCompletionGate>
      </AppFrame>
    </ProtectedRoute>
  );
}
