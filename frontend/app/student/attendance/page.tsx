"use client";

import axios from "axios";
import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { BackButton } from "@/components/BackButton";
import { StudentCompletionGate } from "@/components/StudentCompletionGate";
import { api } from "@/lib/api";
import {
  Attendance,
  attendanceLabel,
  isAutomaticAbsence,
  isAttendanceChangedByMentor,
  livenessLabel,
} from "@/lib/attendance";
import type { AttendanceTotals } from "@/components/AttendanceAbsenceOverview";
import { LocationVerificationResult } from "@/components/LocationVerificationResult";
import { AttendanceReviewFeedback } from "@/components/AttendanceReviewPanel";
import { AttendanceLocations } from "@/components/AttendanceLocations";
import { InternshipDetails } from "@/lib/internship-details";
import { InternshipOnboarding } from "@/lib/internship-onboarding";
import {
  getStatusBadgeClass,
  deriveInternshipStatus,
  InternshipStatusBadge,
} from "@/lib/internship-selection";

function formatWeekday(dateStr: string): string {
  try {
    const [y, m, d] = dateStr.split("-").map(Number);
    if (!y || !m || !d) return "";
    const date = new Date(Date.UTC(y, m - 1, d));
    return new Intl.DateTimeFormat("en-IN", { weekday: "short", timeZone: "UTC" }).format(date);
  } catch {
    return "";
  }
}

interface AttendanceExceptionItem {
  id: number;
  internshipId: number;
  exceptionDate: string;
  exceptionType: string;
  reason: string;
  status: string;
  reviewedByName?: string;
  reviewedAt?: string;
  reviewRemarks?: string;
  createdAt?: string;
}

interface InternshipAttendanceSectionProps {
  internshipNumber: 1 | 2;
  details: InternshipDetails | null;
  onboarding: InternshipOnboarding | null;
}

function InternshipAttendanceSection({
  internshipNumber,
  details,
  onboarding,
}: InternshipAttendanceSectionProps) {
  const [records, setRecords] = useState<Attendance[]>([]);
  const [exceptions, setExceptions] = useState<AttendanceExceptionItem[]>([]);
  const [summary, setSummary] = useState<AttendanceTotals | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [filter, setFilter] = useState<"ALL" | "PRESENT" | "ABSENT" | "PENDING">("ALL");
  const [dateSearch, setDateSearch] = useState("");

  const status: InternshipStatusBadge = deriveInternshipStatus(details);

  useEffect(() => {
    if (!details?.id) {
      setRecords([]);
      setExceptions([]);
      setSummary(null);
      return;
    }

    const abort = new AbortController();
    setLoading(true);
    setError("");

    Promise.all([
      api
        .get<{ totals: AttendanceTotals }>("/student/attendance/summary", {
          params: { internshipId: details.id },
          signal: abort.signal,
        })
        .then(({ data }) => data.totals)
        .catch(() => null),
      api
        .get<Attendance[]>("/student/attendance", {
          params: { internshipId: details.id },
          signal: abort.signal,
        })
        .then(({ data }) => data),
      api
        .get<AttendanceExceptionItem[]>("/student/attendance/exceptions", {
          params: { internshipId: details.id },
          signal: abort.signal,
        })
        .then(({ data }) => data)
        .catch(() => []),
    ])
      .then(([totals, data, excList]) => {
        if (abort.signal.aborted) return;
        setSummary(totals);
        setExceptions(excList);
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
          if (
            axios.isAxiosError(cause) &&
            (cause.response?.status === 409 || cause.response?.status === 404)
          ) {
            setRecords([]);
            setExceptions([]);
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
  }, [details?.id]);

  interface DayGroup {
    date: string;
    weekday: string;
    records: Attendance[];
    allPresent: boolean;
    hasPresent: boolean;
    hasAbsent: boolean;
    hasPending: boolean;
    isHoliday?: boolean;
    holidayStatus?: string;
    holidayReason?: string;
    isOffDay?: boolean;
  }

  const dayGroups = useMemo<DayGroup[]>(() => {
    const map = new Map<string, Attendance[]>();
    for (const record of records) {
      const date = record.attendanceDate;
      const list = map.get(date) ?? [];
      list.push(record);
      map.set(date, list);
    }

    // Ensure any declared company holiday appears on history even if no attendance record exists yet
    for (const ex of exceptions) {
      if (ex.exceptionType === "COMPANY_HOLIDAY" && ex.status !== "REJECTED" && !map.has(ex.exceptionDate)) {
        map.set(ex.exceptionDate, []);
      }
    }

    const groups: DayGroup[] = [];
    for (const [date, list] of map.entries()) {
      // Sort slot 1 first, then slot 2
      list.sort(
        (a, b) =>
          (a.submissionSlot ?? 1) - (b.submissionSlot ?? 1) || a.id - b.id
      );

      const holidayEx = exceptions.find(
        (e) => e.exceptionDate === date && e.exceptionType === "COMPANY_HOLIDAY" && e.status !== "REJECTED"
      );

      const weekday = formatWeekday(date);

      // Check if scheduled working day
      let isScheduledWorkDay = true;
      if (details?.workingDays && details.workingDays.length > 0) {
        try {
          const dObj = new Date(date + "T00:00:00Z");
          const fullDayName = new Intl.DateTimeFormat("en-US", { weekday: "long", timeZone: "UTC" }).format(dObj).toUpperCase();
          isScheduledWorkDay = details.workingDays.includes(fullDayName);
        } catch {
          isScheduledWorkDay = weekday !== "Sat" && weekday !== "Sun";
        }
      } else {
        isScheduledWorkDay = weekday !== "Sat" && weekday !== "Sun";
      }

      const isHoliday = Boolean(holidayEx);
      const isOffDay = !isHoliday && !isScheduledWorkDay && (list.length === 0 || list.every(r => isAutomaticAbsence(r)));

      if (isHoliday) {
        groups.push({
          date,
          weekday,
          records: list,
          allPresent: false,
          hasPresent: false,
          hasAbsent: false,
          hasPending: false,
          isHoliday: true,
          holidayStatus: holidayEx?.status,
          holidayReason: holidayEx?.reason,
        });
      } else if (isOffDay) {
        groups.push({
          date,
          weekday,
          records: list,
          allPresent: false,
          hasPresent: false,
          hasAbsent: false,
          hasPending: false,
          isOffDay: true,
        });
      } else {
        const allPresent = list.length > 0 && list.every((r) => r.attendanceResult === "PRESENT");
        const hasPresent = list.some((r) => r.attendanceResult === "PRESENT");
        const hasAbsent = list.some(
          (r) => r.attendanceResult === "ABSENT" || isAutomaticAbsence(r)
        );
        const hasPending = list.some(
          (r) => r.attendanceResult === "PENDING_MENTOR_REVIEW"
        );

        groups.push({
          date,
          weekday,
          records: list,
          allPresent,
          hasPresent,
          hasAbsent,
          hasPending,
        });
      }
    }

    // Sort descending by date
    groups.sort((a, b) => b.date.localeCompare(a.date));
    return groups;
  }, [records, exceptions, details?.workingDays]);

  const totalRecordedDays = dayGroups.length;
  const presentDaysCount = dayGroups.filter((g) => g.hasPresent).length;
  const absentDaysCount = dayGroups.filter((g) => g.hasAbsent).length;
  const pendingDaysCount = dayGroups.filter((g) => g.hasPending).length;

  const presentCount = summary?.presentDays ?? presentDaysCount;
  const absentCount = summary?.absentDays ?? absentDaysCount;
  const pendingCount = summary?.pendingDays ?? pendingDaysCount;

  const filteredDays = useMemo(() => {
    return dayGroups.filter((group) => {
      if (filter === "PRESENT" && !group.hasPresent) return false;
      if (filter === "ABSENT" && !group.hasAbsent) return false;
      if (filter === "PENDING" && !group.hasPending) return false;
      if (dateSearch.trim() && !group.date.includes(dateSearch.trim())) return false;
      return true;
    });
  }, [dayGroups, filter, dateSearch]);

  return (
    <section
      id={`internship-section-${internshipNumber}`}
      aria-labelledby={`internship-heading-${internshipNumber}`}
      className="mt-8 rounded-2xl border border-slate-200 bg-white p-5 sm:p-7 shadow-xs"
    >
      {/* Section Header */}
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-4">
        <div className="flex items-center gap-3">
          <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-blue-100 text-blue-800 font-bold text-xs">
            #{internshipNumber}
          </span>
          <div>
            <h2
              id={`internship-heading-${internshipNumber}`}
              className="text-lg sm:text-xl font-bold text-slate-900"
            >
              Internship {internshipNumber}
              {details?.companyName ? ` — ${details.companyName}` : ""}
            </h2>
          </div>
        </div>

        <span
          className={`rounded-full border px-3 py-0.5 text-xs font-semibold ${getStatusBadgeClass(
            status
          )}`}
        >
          {status}
        </span>
      </div>

      {/* When details exist: Info banner, Stats cards, Filter bar & Table */}
      {details ? (
        <>
          {/* Active Internship Info banner */}
          <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl bg-slate-50 p-3 text-xs text-slate-600 border border-slate-200">
            <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
              <span className="font-semibold text-slate-900">{details.companyName}</span>
              <span className="text-slate-300">•</span>
              <span>{details.internshipModeLabel}</span>
              <span className="text-slate-300">•</span>
              <span>
                {details.startDate} to {details.endDate}
              </span>
              {summary?.workingDays != null && (
                <>
                  <span className="text-slate-300">•</span>
                  <span className="font-semibold text-slate-700">
                    {summary.workingDays}{" "}
                    {summary.workingDays === 1 ? "Working Day" : "Working Days"}
                    {summary.percentage != null
                      ? ` (${summary.percentage.toFixed(1)}% Present)`
                      : ""}
                  </span>
                </>
              )}
            </div>
            <span className="font-medium text-slate-500">Internship ID: {details.id}</span>
          </div>

          {/* Attendance Stats Cards */}
          <div className="mt-5 grid grid-cols-1 gap-3 sm:grid-cols-3 sm:gap-4">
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

          {/* Filter Bar */}
          <div className="mt-6 flex flex-wrap items-center justify-between gap-4 border-b border-slate-100 pb-4">
            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                aria-pressed={filter === "ALL"}
                onClick={() => setFilter("ALL")}
                className={`compact-btn rounded-xl px-3 py-1.5 text-xs font-semibold transition-colors ${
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
                className={`compact-btn rounded-xl px-3 py-1.5 text-xs font-semibold transition-colors ${
                  filter === "PRESENT"
                    ? "bg-emerald-700 text-white"
                    : "bg-emerald-50 text-emerald-800 hover:bg-emerald-100"
                }`}
              >
                Present ({presentCount})
              </button>
              <button
                type="button"
                aria-pressed={filter === "ABSENT"}
                onClick={() => setFilter("ABSENT")}
                className={`compact-btn rounded-xl px-3 py-1.5 text-xs font-semibold transition-colors ${
                  filter === "ABSENT"
                    ? "bg-red-700 text-white"
                    : "bg-red-50 text-red-800 hover:bg-red-100"
                }`}
              >
                Absent ({absentCount})
              </button>
              {pendingCount > 0 && (
                <button
                  type="button"
                  aria-pressed={filter === "PENDING"}
                  onClick={() => setFilter("PENDING")}
                  className={`compact-btn rounded-xl px-3 py-1.5 text-xs font-semibold transition-colors ${
                    filter === "PENDING"
                      ? "bg-amber-600 text-white"
                      : "bg-amber-50 text-amber-800 hover:bg-amber-100"
                  }`}
                >
                  Pending Review ({pendingCount})
                </button>
              )}
            </div>

            <div className="flex w-full items-center gap-2 sm:w-auto">
              <label className="sr-only" htmlFor={`date-filter-input-${internshipNumber}`}>
                Filter by date
              </label>
              <input
                id={`date-filter-input-${internshipNumber}`}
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
          ) : filteredDays.length === 0 ? (
            <div className="py-10 text-center">
              <p className="text-sm font-semibold text-slate-700">No attendance records found</p>
              <p className="mt-1 text-xs text-slate-500">
                {dateSearch || filter !== "ALL"
                  ? "Try adjusting your filter or search query."
                  : `Daily records for ${details.companyName} will appear as your attendance is logged.`}
              </p>
            </div>
          ) : (
            /* Horizontally scrollable attendance table */
            <div className="mt-4 w-full overflow-x-auto">
              <table className="w-full min-w-[800px] text-left text-sm text-slate-900 border-collapse">
                <thead>
                  <tr className="border-b border-slate-200 text-xs font-bold uppercase tracking-wider text-slate-500 bg-slate-50/75">
                    <th className="p-3 whitespace-nowrap">Date</th>
                    <th className="p-3 whitespace-nowrap">Slot</th>
                    <th className="p-3">Status &amp; Verification</th>
                    <th className="p-3 whitespace-nowrap">Submission Time</th>
                    <th className="p-3">Location &amp; Liveness</th>
                    <th className="p-3 whitespace-nowrap">Mentor Approval</th>
                  </tr>
                </thead>
                {filteredDays.map((day) => {
                  const daySummaryBadge = day.isHoliday ? (
                    <span className={`inline-block rounded-full px-2 py-0.5 text-[11px] font-bold border ${
                      day.holidayStatus === "APPROVED"
                        ? "bg-purple-50 text-purple-700 border-purple-200"
                        : "bg-blue-50 text-blue-700 border-blue-200"
                    }`}>
                      {day.holidayStatus === "APPROVED" ? "Holiday (Approved)" : "Holiday Declared"}
                    </span>
                  ) : day.isOffDay ? (
                    <span className="inline-block rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-bold text-slate-700 border border-slate-200">
                      Scheduled Off
                    </span>
                  ) : day.allPresent ? (
                    <span className="inline-block rounded-full bg-emerald-50 px-2 py-0.5 text-[11px] font-bold text-emerald-700 border border-emerald-200">
                      {day.records.length > 1 ? "2/2 Present" : "Present"}
                    </span>
                  ) : day.hasPresent && day.hasAbsent ? (
                    <span className="inline-block rounded-full bg-amber-50 px-2 py-0.5 text-[11px] font-bold text-amber-700 border border-amber-200">
                      1/2 Present
                    </span>
                  ) : day.hasPending ? (
                    <span className="inline-block rounded-full bg-amber-50 px-2 py-0.5 text-[11px] font-bold text-amber-700 border border-amber-200">
                      Pending
                    </span>
                  ) : (
                    <span className="inline-block rounded-full bg-red-50 px-2 py-0.5 text-[11px] font-bold text-red-700 border border-red-200">
                      Absent
                    </span>
                  );

                  return (
                    <tbody
                      key={day.date}
                      className="border-b border-slate-200 hover:bg-slate-50/40 transition-colors"
                    >
                      {day.isHoliday ? (
                        <tr className="align-top">
                          <td className="p-3 font-semibold text-slate-900 whitespace-nowrap align-top border-r border-slate-100 bg-slate-50/30">
                            <div className="text-sm font-bold text-slate-900">{day.date}</div>
                            <div className="text-xs text-slate-500 font-medium">{day.weekday}</div>
                            <div className="mt-1.5">{daySummaryBadge}</div>
                          </td>
                          <td className="p-3 whitespace-nowrap">
                            <span className="inline-flex items-center gap-1 rounded px-2 py-0.5 text-xs font-semibold bg-purple-50 text-purple-700 border border-purple-200">
                              Full Day
                            </span>
                          </td>
                          <td className="p-3">
                            <span className="inline-block rounded-full px-2.5 py-0.5 text-xs font-bold bg-purple-100 text-purple-800 border border-purple-200">
                              Company Holiday
                            </span>
                            {day.holidayReason && (
                              <p className="mt-1 text-xs text-slate-700 font-medium">Reason: {day.holidayReason}</p>
                            )}
                            <p className="text-[11px] text-slate-500 mt-0.5">Excused — No attendance submission required</p>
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
                        </tr>
                      ) : day.isOffDay ? (
                        <tr className="align-top">
                          <td className="p-3 font-semibold text-slate-900 whitespace-nowrap align-top border-r border-slate-100 bg-slate-50/30">
                            <div className="text-sm font-bold text-slate-900">{day.date}</div>
                            <div className="text-xs text-slate-500 font-medium">{day.weekday}</div>
                            <div className="mt-1.5">{daySummaryBadge}</div>
                          </td>
                          <td className="p-3 whitespace-nowrap">
                            <span className="inline-flex items-center gap-1 rounded px-2 py-0.5 text-xs font-semibold bg-slate-100 text-slate-600 border border-slate-200">
                              Non-working
                            </span>
                          </td>
                          <td className="p-3">
                            <span className="inline-block rounded-full px-2.5 py-0.5 text-xs font-bold bg-slate-100 text-slate-700 border border-slate-200">
                              Scheduled Day Off
                            </span>
                            <p className="text-[11px] text-slate-500 mt-0.5">Non-working schedule day — Excused</p>
                          </td>
                          <td className="p-3 text-xs text-slate-600 whitespace-nowrap">
                            <span className="text-slate-500">—</span>
                          </td>
                          <td className="p-3 text-xs text-slate-600">
                            <span className="text-slate-500">Not applicable</span>
                          </td>
                          <td className="p-3 text-xs whitespace-nowrap">
                            <span className="text-slate-600 font-medium">Excused</span>
                          </td>
                        </tr>
                      ) : (
                        day.records.map((record, idx) => {
                        const isAbsent =
                          record.attendanceResult === "ABSENT" || isAutomaticAbsence(record);
                        const isPending = record.attendanceResult === "PENDING_MENTOR_REVIEW";
                        const isChangedByMentor = isAttendanceChangedByMentor(record);

                        const submittedAtText =
                          !isAutomaticAbsence(record) && record.serverSubmittedAt
                            ? new Intl.DateTimeFormat("en-IN", {
                                dateStyle: "medium",
                                timeStyle: "short",
                                timeZone: "Asia/Kolkata",
                              }).format(new Date(record.serverSubmittedAt))
                            : null;

                        const isFirst = idx === 0;

                        return (
                          <tr
                            key={record.id}
                            className={`align-top ${!isFirst ? "border-t border-slate-100" : ""}`}
                          >
                            {isFirst && (
                              <td
                                rowSpan={day.records.length}
                                className="p-3 font-semibold text-slate-900 whitespace-nowrap align-top border-r border-slate-100 bg-slate-50/30"
                              >
                                <div className="text-sm font-bold text-slate-900">{day.date}</div>
                                <div className="text-xs text-slate-500 font-medium">{day.weekday}</div>
                                <div className="mt-1.5">{daySummaryBadge}</div>
                              </td>
                            )}
                            <td className="p-3 whitespace-nowrap">
                              <span
                                className={`inline-flex items-center gap-1 rounded px-2 py-0.5 text-xs font-semibold border ${
                                  (record.submissionSlot ?? (idx + 1)) === 1
                                    ? "bg-blue-50 text-blue-700 border-blue-200"
                                    : "bg-indigo-50 text-indigo-700 border-indigo-200"
                                }`}
                              >
                                Slot #{record.submissionSlot ?? (idx + 1)}
                              </span>
                            </td>
                            <td className="p-3">
                              {/* Present/Absent Badge with Mentor Change Indicator */}
                              {isChangedByMentor ? (
                                <div>
                                  <span
                                    className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-bold border ${
                                      record.attendanceResult === "PRESENT"
                                        ? "bg-emerald-100 text-emerald-800 border-emerald-300"
                                        : "bg-red-100 text-red-800 border-red-300"
                                    }`}
                                  >
                                    {record.attendanceResult === "PRESENT" ? "Present" : "Absent"}
                                  </span>
                                  <span
                                    className={`block text-[11px] font-medium mt-0.5 ${
                                      record.attendanceResult === "PRESENT"
                                        ? "text-emerald-700"
                                        : "text-red-700"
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
                                <p className="mt-2 max-w-sm whitespace-pre-wrap text-xs text-slate-600 italic">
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
                                    Student submission
                                  </span>
                                </>
                              )}
                            </td>
                            <td className="p-3 text-xs text-slate-600">
                              <span className="font-medium text-slate-700">
                                {livenessLabel(record.livenessStatus)}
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
                      }))}
                    </tbody>
                  );
                })}
              </table>
            </div>
          )}
        </>
      ) : (
        /* When details are pending: informative card */
        <div className="mt-4 rounded-xl bg-slate-50 p-6 text-center border border-slate-200">
          <p className="text-sm font-semibold text-slate-800">
            Internship {internshipNumber} Details Pending
          </p>
          <p className="mt-1 text-xs text-slate-500 max-w-md mx-auto">
            {onboarding
              ? `Your Internship ${internshipNumber} onboarding status is currently "${onboarding.workflowStatus.replace(
                  /_/g,
                  " "
                )}". Daily attendance tracking will be activated once internship details are submitted.`
              : `Attendance records will become available once Internship ${internshipNumber} details are finalized.`}
          </p>
          <div className="mt-4">
            <Link
              href={
                internshipNumber === 2
                  ? "/student/internship/second"
                  : "/student/internship/details"
              }
              className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-700 transition-colors"
            >
              <span>Provide Internship {internshipNumber} Details</span>
              <span aria-hidden="true">→</span>
            </Link>
          </div>
        </div>
      )}
    </section>
  );
}

export default function StudentAttendancePage() {
  const [internships, setInternships] = useState<InternshipDetails[]>([]);
  const [onboarding1, setOnboarding1] = useState<InternshipOnboarding | null>(null);
  const [onboarding2, setOnboarding2] = useState<InternshipOnboarding | null>(null);
  const [loadingInitial, setLoadingInitial] = useState(true);

  // Load available internships & onboarding records on mount
  useEffect(() => {
    Promise.all([
      api
        .get<InternshipDetails[]>("/student/internship/all")
        .then(({ data }) => setInternships(data))
        .catch(() => {}),
      api
        .get<InternshipOnboarding>("/student/internship-onboarding", {
          params: { internshipNumber: 1 },
        })
        .then(({ data }) => setOnboarding1(data))
        .catch(() => null),
      api
        .get<InternshipOnboarding>("/student/internship-onboarding", {
          params: { internshipNumber: 2 },
        })
        .then(({ data }) => setOnboarding2(data))
        .catch(() => null),
    ]).finally(() => setLoadingInitial(false));
  }, []);

  const details1 = internships.find((i) => i.internshipNumber === 1) ?? null;
  const details2 = internships.find((i) => i.internshipNumber === 2) ?? null;

  const hasDualInternship = Boolean(
    details2 || (onboarding2 && onboarding2.workflowStatus !== "NOT_SECURED")
  );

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

            {/* Quick jump navigation for dual internship students */}
            {hasDualInternship && (
              <div className="mt-5 flex flex-wrap items-center gap-2">
                <span className="text-xs font-semibold text-slate-500">Jump to section:</span>
                <a
                  href="#internship-section-1"
                  className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 shadow-xs hover:bg-slate-50 hover:text-blue-700 transition-colors"
                >
                  <span>Internship 1</span>
                  {details1?.companyName ? ` (${details1.companyName})` : ""}
                  <span className="text-slate-400">↓</span>
                </a>
                <a
                  href="#internship-section-2"
                  className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 shadow-xs hover:bg-slate-50 hover:text-blue-700 transition-colors"
                >
                  <span>Internship 2</span>
                  {details2?.companyName ? ` (${details2.companyName})` : ""}
                  <span className="text-slate-400">↓</span>
                </a>
              </div>
            )}

            {loadingInitial ? (
              <p className="mt-8 text-sm text-slate-500">Loading internship history…</p>
            ) : (
              <div className="space-y-8">
                {/* SECTION 1: Internship 1 */}
                <InternshipAttendanceSection
                  internshipNumber={1}
                  details={details1}
                  onboarding={onboarding1}
                />

                {/* SECTION 2: Internship 2 (rendered if dual internship student) */}
                {hasDualInternship && (
                  <InternshipAttendanceSection
                    internshipNumber={2}
                    details={details2}
                    onboarding={onboarding2}
                  />
                )}
              </div>
            )}
          </main>
        </StudentCompletionGate>
      </AppFrame>
    </ProtectedRoute>
  );
}
