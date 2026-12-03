"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { AxiosError } from "axios";
import { ApiError, api } from "@/lib/api";
import { MentorRecordDelete } from "@/components/MentorRecordDelete";
import { LastStudentUpdate } from "@/components/LastStudentUpdate";
import { LoadingSpinner } from "@/components/LoadingSpinner";
import {
  formatDate,
  formatDateTime,
  monthlyStatusLabel,
  monthlyStatusClass,
  MonthlyProgressReport,
  openPrivateFile,
  privateFileErrorMessage,
} from "@/lib/monthly-progress";

export function MonthlyProgressReportList({
  scope,
  internshipId,
  sessionId,
}: {
  scope: "mentor" | "admin";
  internshipId?: number;
  sessionId?: number | null;
}) {
  const [reports, setReports] = useState<MonthlyProgressReport[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState("");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [search, setSearch] = useState("");
  const [rejecting, setRejecting] = useState<MonthlyProgressReport | null>(null);
  const [reason, setReason] = useState("");
  const [expandedReportId, setExpandedReportId] = useState<number | null>(null);
  const actionPending = useRef(new Set<string>());

  useEffect(() => {
    const params = {
      ...(internshipId ? { internshipId } : {}),
      ...(sessionId ? { sessionId, academicSessionId: sessionId } : {}),
    };
    api
      .get<MonthlyProgressReport[]>(`/${scope}/monthly-progress`, {
        params: Object.keys(params).length ? params : undefined,
      })
      .then((response) =>
        setReports(internshipId ? response.data.filter((r) => r.internshipId === internshipId) : response.data)
      )
      .catch((cause: AxiosError<ApiError>) =>
        setError(cause.response?.data?.message ?? "Unable to load monthly progress reports.")
      )
      .finally(() => setLoading(false));
  }, [scope, internshipId, sessionId]);

  async function file(report: MonthlyProgressReport, kind: "photo" | "pdf", downloadPhoto = false) {
    const key = `${report.id}-${kind}${downloadPhoto ? "-download" : ""}`;
    setBusy(key);
    setError("");
    try {
      await openPrivateFile(
        `/${scope}/monthly-progress/${report.id}/${kind}${kind === "photo" && downloadPhoto ? "?download=true" : ""}`,
        kind === "pdf"
          ? `Monthly_Progress_${report.uid ?? "Student"}_Internship_${report.internshipNumber}_Month_${report.reportMonthNumber}.pdf`
          : downloadPhoto ? report.photoOriginalName : undefined
      );
    } catch (cause) {
      setError(privateFileErrorMessage(cause, kind));
    } finally {
      setBusy("");
    }
  }

  async function attachment(report: MonthlyProgressReport, download: boolean) {
    const key = `${report.id}-attachment-${download ? "download" : "view"}`;
    setBusy(key);
    setError("");
    try {
      await openPrivateFile(
        `/${scope}/monthly-progress/${report.id}/attachment${download ? "?download=true" : ""}`,
        download ? report.reportPdfOriginalName ?? "monthly-report.pdf" : undefined
      );
    } catch (cause) {
      setError(privateFileErrorMessage(cause, "pdf"));
    } finally {
      setBusy("");
    }
  }

  async function review(report: MonthlyProgressReport, approved: boolean) {
    if (!approved && !reason.trim()) {
      setError("A rejection reason is required.");
      return;
    }
    if (
      approved &&
      !window.confirm(
        `Approve Month ${report.reportMonthNumber} for ${report.studentName ?? "this student"}? This records your faculty mentor approval.`
      )
    ) {
      return;
    }
    const actionKey = `monthly:${report.internshipId}:${report.id}:review`;
    if (actionPending.current.has(actionKey)) return;
    actionPending.current.add(actionKey);
    setBusy(`${report.id}-review`);
    setError("");
    setNotice("");
    try {
      const response = await api.post<MonthlyProgressReport>(
        `/mentor/monthly-progress/${report.id}/${approved ? "approve" : "reject"}`,
        { revision: report.revision, ...(!approved ? { reason: reason.trim() } : {}) }
      );
      setReports((items) => items.map((item) => (item.id === report.id ? response.data : item)));
      setRejecting(null);
      setReason("");
      setNotice(approved ? "Report approved." : "Report rejected. The student can correct and resubmit it.");
    } catch (cause) {
      setError(
        (cause as AxiosError<ApiError>).response?.data?.message ??
          "The review could not be saved. Refresh the report and try again."
      );
    } finally {
      actionPending.current.delete(actionKey);
      setBusy("");
    }
  }

  function renderReportCard(report: MonthlyProgressReport) {
    return (
      <article key={report.id} className="rounded-xl border border-slate-200 bg-white p-5 sm:p-6 shadow-xs">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p className="text-xs font-bold uppercase tracking-[0.16em] text-blue-700">
              Month {report.reportMonthNumber}
            </p>
            <h3 className="mt-1 text-lg font-bold text-slate-950">
              {report.studentName ?? "Student profile incomplete"}
            </h3>
            <p className="mt-0.5 text-xs text-slate-500">
              {report.uid ? `UID ${report.uid}` : "UID unavailable"} · {report.companyName}
            </p>
          </div>
          <span className={`rounded-full px-3 py-1.5 text-xs font-bold ${monthlyStatusClass(report.status)}`}>
            {monthlyStatusLabel(report.status)}
          </span>
        </div>

        {report.status === "PENDING_MENTOR_REVIEW" && (
          <p className="mt-3 text-xs text-amber-800">
            Uploaded and awaiting faculty mentor approval. This report is not yet approved.
          </p>
        )}
        {report.rejectionReason && (
          <p className="mt-3 rounded-xl bg-red-50 p-3 text-xs text-red-700">
            Rejection reason: {report.rejectionReason}
          </p>
        )}

        <dl className="report-document mt-4 grid gap-3 rounded-xl bg-slate-50 p-3 text-xs sm:grid-cols-2 lg:grid-cols-3">
          <div>
            <dt className="text-slate-500">Reporting period</dt>
            <dd className="mt-0.5 font-semibold">
              {formatDate(report.periodStart)} – {formatDate(report.periodEnd)}
            </dd>
          </div>
          <div>
            <dt className="text-slate-500">Submitted</dt>
            <dd className="mt-0.5 font-semibold">{formatDateTime(report.submittedAt)}</dd>
          </div>
          <div>
            <dt className="text-slate-500">Mentor decision</dt>
            <dd className="mt-0.5 font-semibold">
              {report.reviewedAt
                ? `${report.reviewerEmail ?? "Faculty Mentor"} · ${formatDateTime(report.reviewedAt)}`
                : "Awaiting review"}
            </dd>
          </div>
        </dl>

        <LastStudentUpdate value={report.submittedAt} />

        <div className="report-document mt-4">
          <h4 className="text-xs font-bold text-slate-900">Work performed during the month</h4>
          <p className="mt-1 whitespace-pre-wrap text-xs leading-5 text-slate-700">{report.workDescription}</p>
        </div>

        <div className="mt-5 flex flex-wrap gap-2.5">
          {scope === "mentor" && report.status === "PENDING_MENTOR_REVIEW" && (
            <>
              <button disabled={!!busy} onClick={() => void review(report, true)} className="text-xs">
                Approve
              </button>
              <button
                data-button-variant="outline"
                disabled={!!busy}
                onClick={() => {
                  setRejecting(report);
                  setReason("");
                  setError("");
                }}
                className="text-xs"
              >
                Reject
              </button>
            </>
          )}
          {scope === "mentor" && (
            <MentorRecordDelete
              kind="monthly-progress"
              id={report.id}
              description={`${report.studentName ?? "Student"} (${report.uid ?? report.studentUserId}) - month ${report.reportMonthNumber}`}
              onDeleted={async () => {
                setNotice("Monthly progress report deleted.");
                const params = {
                  ...(internshipId ? { internshipId } : {}),
                  ...(sessionId ? { sessionId, academicSessionId: sessionId } : {}),
                };
                const res = await api.get<MonthlyProgressReport[]>(`/${scope}/monthly-progress`, {
                  params: Object.keys(params).length ? params : undefined,
                });
                setReports(internshipId ? res.data.filter((r) => r.internshipId === internshipId) : res.data);
              }}
            />
          )}
          <button
            data-button-variant="outline"
            onClick={() => file(report, "photo")}
            disabled={busy === `${report.id}-photo`}
            className="text-xs"
          >
            {busy === `${report.id}-photo` ? "Opening…" : "View Photograph"}
          </button>
          <button
            data-button-variant="outline"
            onClick={() => file(report, "photo", true)}
            disabled={busy === `${report.id}-photo-download`}
            className="text-xs"
          >
            {busy === `${report.id}-photo-download` ? "Downloading…" : "Download Photograph"}
          </button>
          <button
            onClick={() => file(report, "pdf")}
            disabled={busy === `${report.id}-pdf`}
            className="text-xs"
          >
            {busy === `${report.id}-pdf` ? <LoadingSpinner label="Preparing PDF…" /> : "Download Report"}
          </button>
          {report.reportPdfOriginalName && (
            <>
              <button
                data-button-variant="outline"
                onClick={() => void attachment(report, false)}
                disabled={busy === `${report.id}-attachment-view`}
                className="text-xs"
              >
                {busy === `${report.id}-attachment-view` ? "Opening…" : "View Uploaded PDF"}
              </button>
              <button
                data-button-variant="outline"
                onClick={() => void attachment(report, true)}
                disabled={busy === `${report.id}-attachment-download`}
                className="text-xs"
              >
                {busy === `${report.id}-attachment-download` ? "Preparing…" : "Download Uploaded PDF"}
              </button>
            </>
          )}
        </div>
      </article>
    );
  }

  if (loading) {
    return (
      <p className="mt-8 text-sm text-slate-500">
        <LoadingSpinner label="Loading monthly progress reports…" />
      </p>
    );
  }

  const query = search.trim().toLowerCase();
  const visible = reports.filter(
    (report) =>
      (!internshipId || report.internshipId === internshipId) &&
      `${report.studentName ?? ""} ${report.uid ?? ""} ${report.companyName ?? ""}`.toLowerCase().includes(query)
  );

  // Group by student
  const studentMap = new Map<number, MonthlyProgressReport[]>();
  visible.forEach((r) => {
    const list = studentMap.get(r.studentUserId) ?? [];
    list.push(r);
    studentMap.set(r.studentUserId, list);
  });
  const studentGroups = Array.from(studentMap.entries()).sort((a, b) => {
    const nameA = a[1][0]?.studentName ?? "";
    const nameB = b[1][0]?.studentName ?? "";
    return nameA.localeCompare(nameB);
  });

  return (
    <section className="mt-6">
      {notice && <p role="status" className="mb-4 text-sm text-emerald-700">{notice}</p>}
      {error && <p role="alert" className="mb-4 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}

      <div className="mb-5 flex flex-wrap gap-3">
        <label className="text-sm font-semibold w-full sm:max-w-md">
          Search student or company
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="input mt-1 w-full rounded-xl border border-slate-300 p-2.5 text-sm"
            placeholder="Name, UID or company"
          />
        </label>
      </div>

      {!studentGroups.length ? (
        <div className="rounded-2xl border border-slate-200 bg-white p-8 text-sm text-slate-500">
          No monthly progress reports have been submitted yet.
        </div>
      ) : (
        <div className="space-y-4">
          {studentGroups.map(([studentId, entries]) => {
            const pendingCount = entries.filter((r) => r.status === "PENDING_MENTOR_REVIEW").length;
            const internshipMap = new Map<number, MonthlyProgressReport[]>();
            entries.forEach((r) => {
              const list = internshipMap.get(r.internshipId) ?? [];
              list.push(r);
              internshipMap.set(r.internshipId, list);
            });
            const internshipGroups = Array.from(internshipMap.entries()).sort((a, b) => {
              const numA = a[1][0]?.internshipNumber ?? 1;
              const numB = b[1][0]?.internshipNumber ?? 1;
              return numA - numB;
            });

            const allSubmitted = entries.filter((r) => r.id > 0 && r.reportMonthNumber > 0 && r.submittedAt != null);

            return (
              <details key={studentId} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs dark:border-slate-800 dark:bg-slate-900">
                <summary className="cursor-pointer font-bold text-slate-900 select-none dark:text-slate-100">
                  <span className="text-base sm:text-lg">{entries[0].studentName ?? "Student"}</span>{" "}
                  <span className="ml-2 text-sm font-normal text-slate-500">
                    {entries[0].uid ? `UID ${entries[0].uid}` : "UID unavailable"} ·{" "}
                    <span className={pendingCount > 0 ? "font-semibold text-amber-700 dark:text-amber-400" : "text-slate-500"}>
                      {pendingCount} pending review
                    </span>
                  </span>
                </summary>
                <div className="mt-3 flex items-center justify-between border-b border-slate-100 pb-3 text-sm dark:border-slate-800">
                  <Link
                    href={`/${scope}/students/${studentId}`}
                    className="font-semibold text-blue-700 hover:underline dark:text-blue-400"
                  >
                    View student profile →
                  </Link>
                  <span className="text-xs text-slate-400">
                    {internshipGroups.length} registered {internshipGroups.length === 1 ? "internship" : "internships"}
                  </span>
                </div>

                {internshipGroups.length === 0 ? (
                  <div className="mt-4 rounded-xl border border-dashed border-slate-200 bg-slate-50/70 p-4 text-sm font-medium text-slate-500 dark:border-slate-800 dark:bg-slate-800/50 dark:text-slate-400">
                    No monthly reports submitted.
                  </div>
                ) : (
                  <div className="mt-4 space-y-4">
                    {internshipGroups.map(([iId, iReports]) => {
                      const submitted = iReports
                        .filter((r) => r.id > 0 && r.reportMonthNumber > 0 && r.submittedAt != null)
                        .sort((a, b) => a.reportMonthNumber - b.reportMonthNumber);
                      const iNum = iReports[0]?.internshipNumber ?? 1;
                      const comp = iReports[0]?.companyName ?? "Company";
                      const activeReportId = expandedReportId ?? (submitted.length === 1 ? submitted[0].id : null);
                      return (
                        <div key={iId} className="rounded-xl border border-slate-200 bg-slate-50/70 p-4 dark:border-slate-800 dark:bg-slate-800/40">
                          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200/80 pb-3 dark:border-slate-700">
                            <h4 className="font-bold text-slate-900 dark:text-slate-100">
                              Internship {iNum} — {comp}
                            </h4>
                            <span className="text-xs font-medium text-slate-500">
                              {submitted.length} {submitted.length === 1 ? "report" : "reports"} submitted
                            </span>
                          </div>
                          {submitted.length === 0 ? (
                            <p className="mt-3 text-xs text-slate-500 dark:text-slate-400">
                              No monthly reports submitted.
                            </p>
                          ) : (
                            <div className="mt-3">
                              <div className="flex flex-wrap items-center gap-2">
                                {submitted.map((r) => {
                                  const isSelected = activeReportId === r.id;
                                  return (
                                    <button
                                      key={r.id}
                                      type="button"
                                      onClick={() => setExpandedReportId(activeReportId === r.id ? -1 : r.id)}
                                      className={`rounded-lg px-3.5 py-1.5 text-xs font-bold transition-all shadow-xs ${
                                        isSelected
                                          ? "bg-blue-600 text-white ring-2 ring-blue-600 ring-offset-1"
                                          : "border border-slate-300 bg-white text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 dark:hover:bg-slate-700"
                                      }`}
                                    >
                                      Month {r.reportMonthNumber}
                                    </button>
                                  );
                                })}
                              </div>

                              {submitted.filter((r) => activeReportId === r.id).map((activeReport) => (
                                <div key={activeReport.id} className="mt-4">
                                  {renderReportCard(activeReport)}
                                </div>
                              ))}
                            </div>
                          )}
                        </div>
                      );
                    })}
                  </div>
                )}
              </details>
            );
          })}
        </div>
      )}

      {rejecting && (
        <div className="fixed inset-0 z-50 bg-slate-950/50 p-4">
          <form
            onSubmit={(event) => {
              event.preventDefault();
              void review(rejecting, false);
            }}
            className="mx-auto my-8 max-w-xl rounded-2xl bg-white p-6 shadow-2xl"
          >
            <h2 className="text-xl font-bold">
              Reject Month {rejecting.reportMonthNumber} — {rejecting.studentName ?? "Student"}
            </h2>
            <p className="mt-2 text-sm text-slate-600">
              Explain the required corrections. The student will see this reason.
            </p>
            <label className="mt-5 block text-sm font-semibold">
              Rejection reason
              <textarea
                required
                maxLength={1000}
                value={reason}
                onChange={(event) => setReason(event.target.value)}
                rows={4}
                className="mt-2 w-full rounded-xl border border-slate-300 p-3"
              />
            </label>
            {error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}
            <div className="mt-5 flex gap-3">
              <button disabled={!!busy || !reason.trim()} className="text-sm">
                {busy ? <LoadingSpinner label="Saving…" /> : "Confirm Rejection"}
              </button>
              <button
                data-button-variant="outline"
                type="button"
                disabled={!!busy}
                onClick={() => setRejecting(null)}
                className="text-sm"
              >
                Cancel
              </button>
            </div>
          </form>
        </div>
      )}
    </section>
  );
}
