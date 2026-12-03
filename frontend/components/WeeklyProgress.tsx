"use client";

import Link from "next/link";
import { FormEvent, useEffect, useRef, useState } from "react";
import { AxiosError } from "axios";
import { ApiError, api } from "@/lib/api";
import { formatDate, formatDateTime, openPrivateFile, privateFileErrorMessage } from "@/lib/monthly-progress";
import { groupWeeklyStudents, InternshipWeek, WeeklyMonitoring, WeeklyOverview, WeeklyWarning, weeklyStatusLabel } from "@/lib/weekly-progress";
import { LoadingSpinner } from "@/components/LoadingSpinner";

type Scope = "student" | "mentor" | "admin";
const statusClass = (status: string) =>
  status === "APPROVED"
    ? "bg-emerald-50 text-emerald-700"
    : status === "REJECTED"
    ? "bg-red-50 text-red-700"
    : status === "PENDING_MENTOR_REVIEW"
    ? "bg-amber-50 text-amber-800"
    : status === "AVAILABLE"
    ? "bg-blue-50 text-blue-700"
    : "bg-slate-100 text-slate-700";
export function WeeklyProgress({ scope, internshipId, sessionId }: { scope: Scope; internshipId?: number; sessionId?: number | null }) {
  const [weeks, setWeeks] = useState<InternshipWeek[]>([]);
  const [overview, setOverview] = useState<WeeklyOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [selected, setSelected] = useState<{ week: InternshipWeek; action: "submit" | "reject" } | null>(null);
  const [description, setDescription] = useState("");
  const [reason, setReason] = useState("");
  const [reportPdf, setReportPdf] = useState<File | null>(null);
  const [photo1, setPhoto1] = useState<File | null>(null);
  const [photo2, setPhoto2] = useState<File | null>(null);
  const [busy, setBusy] = useState(false);
  const [downloadingReport, setDownloadingReport] = useState<number | null>(null);
  const [search, setSearch] = useState("");
  const [warnings, setWarnings] = useState<WeeklyWarning[]>([]);
  const [showSubmittedOnly, setShowSubmittedOnly] = useState(false);
  const [expandedWeekId, setExpandedWeekId] = useState<number | null>(null);
  const actionPending = useRef(new Set<string>());
  useEffect(() => {
    let active = true;
    setLoading(true);
    const params: Record<string, unknown> = {};
    if (internshipId) params.internshipId = internshipId;
    if (sessionId) params.sessionId = sessionId;
    api.get<WeeklyOverview | WeeklyMonitoring>(`/${scope}/weekly-progress`, { params: Object.keys(params).length ? params : undefined }).then(({ data }) => {
      if (!active) return;
      setWeeks(data.weeks);
      if ("totalWeeks" in data) setOverview(data); else setWarnings(data.warnings);
    }).catch((cause: AxiosError<ApiError>) => { if (active) setError(cause.response?.data?.message ?? "Unable to load weekly progress."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [scope, internshipId, sessionId]);

  useEffect(() => {
    if (!weeks.length || typeof window === "undefined") return;
    if (/^#week-\d+$/.test(window.location.hash)) {
      document.getElementById(window.location.hash.slice(1))?.scrollIntoView({ block: "start", behavior: "smooth" });
    }
  }, [weeks]);

  function open(week: InternshipWeek, action: "submit" | "reject") {
    setSelected({ week, action }); setDescription(week.workDescription ?? ""); setReason(""); setReportPdf(null); setPhoto1(null); setPhoto2(null); setError(""); setNotice("");
  }
  const hasRequiredPhotos = (week: InternshipWeek) =>
    Boolean((photo1 || (week.revision > 0 && week.photo1OriginalName)) && (photo2 || (week.revision > 0 && week.photo2OriginalName)));

  async function save(event?: FormEvent, approved?: InternshipWeek) {
    event?.preventDefault();
    const week = approved ?? selected?.week;
    if (!week || (!approved && selected?.action === "reject" && !reason.trim()) || (!approved && selected?.action === "submit" && !description.trim())) return;
    if (!approved && selected?.action === "submit" && !hasRequiredPhotos(week)) {
      setError("Please upload two photos (Photo 1 and Photo 2) with your weekly progress report.");
      return;
    }
    const action = approved ? "approve" : selected?.action;
    const actionKey = `weekly:${week.internshipId}:${week.id}:${action}`;
    if (actionPending.current.has(actionKey)) return;
    actionPending.current.add(actionKey); setBusy(true); setError(""); setNotice("");
    try {
      let body: FormData | Record<string, unknown>;
      if (action === "submit") {
        const form = new FormData(); form.append("workDescription", description.trim());
        if (week.revision) form.append("revision", String(week.revision));
        if (reportPdf) form.append("reportPdf", reportPdf);
        if (photo1) form.append("photo1", photo1);
        if (photo2) form.append("photo2", photo2);
        body = form;
      } else body = { revision: week.revision, ...(action === "reject" ? { reason: reason.trim() } : {}) };
      const response = await api.post<InternshipWeek>(
        action === "submit" ? `/student/weekly-progress/${week.id}` : `/mentor/weekly-progress/${week.id}/${action}`,
        body,
        action === "submit" ? { headers: { "Content-Type": "multipart/form-data" }, timeout: 120_000 } : undefined
      );
      setWeeks(current => current.map(item => item.id === week.id ? response.data : item));
      setSelected(null);
      setNotice(action === "submit" ? "Weekly report submitted to your faculty mentor for review." : action === "approve" ? "Weekly report approved." : "Weekly report rejected. The student can correct and resubmit it.");
    } catch (cause) { setError((cause as AxiosError<ApiError>).response?.data?.message ?? "The weekly report could not be saved. Refresh and try again."); }
    finally { actionPending.current.delete(actionKey); setBusy(false); }
  }
  async function attachment(week: InternshipWeek, download: boolean) {
    setDownloadingReport(week.id);
    setError("");
    try {
      await openPrivateFile(`/${scope}/weekly-progress/${week.id}/attachment${download ? "?download=true" : ""}`, download ? week.reportPdfOriginalName ?? "weekly-report.pdf" : undefined);
    } catch (cause) {
      setError(privateFileErrorMessage(cause, "pdf"));
    } finally {
      setDownloadingReport(null);
    }
  }
  async function viewPhoto(week: InternshipWeek, slot: 1 | 2, download = false) {
    setDownloadingReport(week.id);
    setError("");
    try {
      const name = slot === 1 ? week.photo1OriginalName : week.photo2OriginalName;
      await openPrivateFile(
        `/${scope}/weekly-progress/${week.id}/photo/${slot}${download ? "?download=true" : ""}`,
        download ? name ?? `week-${week.weekNumber}-photo-${slot}.jpg` : undefined
      );
    } catch (cause) {
      setError(privateFileErrorMessage(cause, "photo"));
    } finally {
      setDownloadingReport(null);
    }
  }
  async function downloadReport(week: InternshipWeek) {
    setDownloadingReport(week.id);
    setError("");
    try {
      await openPrivateFile(`/${scope}/weekly-progress/${week.id}/pdf`, `Weekly_Progress_${week.uid ?? "Student"}_Internship_${week.internshipNumber}_Week_${week.weekNumber}.pdf`);
    } catch (cause) {
      setError(privateFileErrorMessage(cause, "pdf"));
    } finally {
      setDownloadingReport(null);
    }
  }

  function record(week: InternshipWeek) {
    return <article id={`week-${week.id}`} key={week.id} className="rounded-xl border border-slate-200 bg-white p-5 shadow-xs dark:border-slate-800 dark:bg-slate-900">
      <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-3 dark:border-slate-800">
        <div>
          <h4 className="font-bold text-base text-slate-950 dark:text-slate-100">Week {week.weekNumber} Report</h4>
          <p className="mt-0.5 text-xs text-slate-500">{formatDate(week.periodStart)} – {formatDate(week.periodEnd)}</p>
        </div>
        <span className={`rounded-full px-3 py-1.5 text-xs font-bold ${statusClass(week.status)}`}>{weeklyStatusLabel(week.status)}</span>
      </div>
      {!week.active && <p className="mt-3 text-xs text-slate-500">Retained after the internship dates changed.</p>}
      <p className="mt-3 text-xs text-slate-500">Attendance: {week.attendanceSubmitted} submitted · {week.attendancePresent} present · {week.attendanceGpsVerified} GPS verified</p>
      {week.workDescription && (
        <div className="mt-3">
          <span className="text-xs font-bold text-slate-900 dark:text-slate-100">Report details:</span>
          <p className="mt-1 whitespace-pre-wrap rounded-lg bg-slate-50 p-3 text-xs leading-5 text-slate-800 dark:bg-slate-800/60 dark:text-slate-200">{week.workDescription}</p>
        </div>
      )}
      {week.submittedAt && (
        <p className="mt-3 text-xs text-slate-500">
          <span className="font-semibold text-slate-700 dark:text-slate-300">Submission date: </span>
          {formatDateTime(week.submittedAt)} · Revision {week.revision}
        </p>
      )}
      <p className="mt-2 text-xs text-slate-500">
        <span className="font-semibold text-slate-700 dark:text-slate-300">Mentor review: </span>
        {week.reviewedAt ? `Reviewed by ${week.reviewerEmail ?? "Faculty Mentor"} · ${formatDateTime(week.reviewedAt)}` : "Pending faculty mentor review"}
      </p>
      {week.rejectionReason && (
        <div className="mt-3 rounded-xl bg-red-50 p-3 text-xs text-red-700 dark:bg-red-950/40 dark:text-red-400">
          <span className="font-bold">Mentor feedback / Required corrections: </span>
          <p className="mt-1 whitespace-pre-wrap">{week.rejectionReason}</p>
        </div>
      )}
      <div className="mt-4 flex flex-wrap gap-3">
        {scope === "student" && week.active && (week.status === "AVAILABLE" || week.status === "REJECTED") && <button disabled={busy || downloadingReport === week.id} className="text-sm" onClick={() => open(week, "submit")}>{week.status === "REJECTED" ? "Correct and Resubmit" : "Submit Weekly Report"}</button>}
        {scope === "mentor" && week.status === "PENDING_MENTOR_REVIEW" && <><button disabled={busy || downloadingReport === week.id} className="text-sm" onClick={() => void save(undefined, week)}>Approve</button><button data-button-variant="outline" disabled={busy || downloadingReport === week.id} className="text-sm" onClick={() => open(week, "reject")}>Reject</button></>}
        {week.submittedAt && <button type="button" disabled={busy || downloadingReport === week.id} className="text-sm" onClick={() => void downloadReport(week)}>{downloadingReport === week.id ? <LoadingSpinner label="Preparing PDF…" /> : "Download Report"}</button>}
        {week.reportPdfOriginalName && <><button type="button" data-button-variant="outline" disabled={busy || downloadingReport === week.id} className="text-sm" onClick={() => void attachment(week, false)}>View Uploaded PDF</button><button type="button" data-button-variant="outline" disabled={busy || downloadingReport === week.id} className="text-sm" onClick={() => void attachment(week, true)}>Download Uploaded PDF</button></>}
        {week.photo1OriginalName && <><button type="button" data-button-variant="outline" disabled={busy || downloadingReport === week.id} className="text-sm" onClick={() => void viewPhoto(week, 1, false)}>View Photo 1</button><button type="button" data-button-variant="outline" disabled={busy || downloadingReport === week.id} className="text-sm" onClick={() => void viewPhoto(week, 1, true)}>Download Photo 1</button></>}
        {week.photo2OriginalName && <><button type="button" data-button-variant="outline" disabled={busy || downloadingReport === week.id} className="text-sm" onClick={() => void viewPhoto(week, 2, false)}>View Photo 2</button><button type="button" data-button-variant="outline" disabled={busy || downloadingReport === week.id} className="text-sm" onClick={() => void viewPhoto(week, 2, true)}>Download Photo 2</button></>}
      </div>
    </article>;
  }
  const visible = weeks.filter(week => (!internshipId || week.internshipId === internshipId) && `${week.studentName} ${week.uid ?? ""} ${week.companyName}`.toLowerCase().includes(search.toLowerCase()));
  return <section className="mt-7">
    {overview && <div className="rounded-2xl border border-blue-100 bg-blue-50 p-5"><h2 className="font-bold">{overview.companyName}</h2><p className="mt-2 text-sm text-slate-600">{formatDate(overview.internshipStart)} – {formatDate(overview.internshipEnd)}</p></div>}
    {notice && <p role="status" className="mt-5 text-sm text-emerald-700">{notice}</p>}
    {!!warnings.length && <div role="status" className="mt-5 space-y-3 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">{warnings.map(warning => <p key={warning.internshipId}><Link href={`/${scope}/students/${warning.studentUserId}`} className="font-bold underline">{warning.studentName}</Link>: {warning.message}</p>)}</div>}
    {error && !selected && <p role="alert" className="mt-5 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}
    {loading ? <p className="mt-6 text-sm text-slate-500"><LoadingSpinner label="Loading weekly records…" /></p> : !error && <>
      {scope !== "student" && (
        <div className="mt-5 flex flex-wrap gap-3">
          <label className="text-sm font-semibold w-full sm:max-w-md">
            Search student or company
            <input
              value={search}
              onChange={event => setSearch(event.target.value)}
              className="input mt-1 w-full"
              placeholder="Name, UID or company"
            />
          </label>
        </div>
      )}
      {!visible.length ? <p className="mt-5 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">{scope === "student" ? "No weekly records match this view." : "No submitted weekly reports yet."}</p> : scope === "student" ? (
        <div className="mt-6 space-y-5">
          <div className="flex flex-wrap items-center gap-4 border-b border-slate-200 pb-4">
            {(() => {
              const availableWeek = visible.find(w => w.active && (w.status === "AVAILABLE" || w.status === "REJECTED"));
              if (!availableWeek) return null;
              return (
                <button
                  type="button"
                  onClick={() => open(availableWeek, "submit")}
                  className="rounded-xl bg-blue-600 px-5 py-2.5 text-sm font-bold text-white shadow-sm hover:bg-blue-700 disabled:opacity-50"
                >
                  Submit Weekly Report
                </button>
              );
            })()}
            <button
              type="button"
              data-button-variant={showSubmittedOnly ? "primary" : "outline"}
              onClick={() => setShowSubmittedOnly(!showSubmittedOnly)}
              className="rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              {showSubmittedOnly ? "Show Available Weeks" : `View Previously Submitted Reports (${visible.filter(w => w.submittedAt).length})`}
            </button>
          </div>

          <div className="space-y-4">
            {showSubmittedOnly ? (
              visible.filter(w => w.submittedAt).length === 0 ? (
                <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center text-sm text-slate-500">
                  No submitted weekly reports yet.
                </div>
              ) : (
                visible.filter(w => w.submittedAt).map(record)
              )
            ) : (
              visible.filter(w => w.active).map(record)
            )}
          </div>
        </div>
      ) : (
        <div className="mt-5 space-y-4">
          {groupWeeklyStudents(visible).map(([studentId, entries]) => {
            const pendingCount = entries.filter(w => w.active && w.status === "PENDING_MENTOR_REVIEW").length;
            const internshipMap = new Map<number, InternshipWeek[]>();
            entries.forEach(w => {
              const list = internshipMap.get(w.internshipId) ?? [];
              list.push(w);
              internshipMap.set(w.internshipId, list);
            });
            const internshipGroups = Array.from(internshipMap.entries()).sort((a, b) => {
              const numA = a[1][0]?.internshipNumber ?? 1;
              const numB = b[1][0]?.internshipNumber ?? 1;
              return numA - numB;
            });

            return (
              <details key={studentId} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs dark:border-slate-800 dark:bg-slate-900">
                <summary className="cursor-pointer font-bold text-slate-900 select-none dark:text-slate-100">
                  <span className="text-base sm:text-lg">{entries[0].studentName}</span>{" "}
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
                    No weekly reports submitted.
                  </div>
                ) : (
                  <div className="mt-4 space-y-4">
                    {internshipGroups.map(([iId, iWeeks]) => {
                      const submitted = iWeeks
                        .filter(
                          w => w.id != null && w.id > 0 && (w.submittedAt != null || w.submissionStatus === "SUBMITTED" || w.status === "PENDING_MENTOR_REVIEW" || w.status === "APPROVED" || w.status === "REJECTED")
                        )
                        .sort((a, b) => a.weekNumber - b.weekNumber);
                      const iNum = iWeeks[0]?.internshipNumber ?? 1;
                      const comp = iWeeks[0]?.companyName ?? "Company";
                      const activeWeekId = expandedWeekId ?? (submitted.length === 1 ? submitted[0].id : null);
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
                              No weekly reports submitted.
                            </p>
                          ) : (
                            <div className="mt-3">
                              <div className="flex flex-wrap items-center gap-2">
                                {submitted.map((w) => {
                                  const isSelected = activeWeekId === w.id;
                                  return (
                                    <button
                                      key={w.id}
                                      type="button"
                                      onClick={() => setExpandedWeekId(activeWeekId === w.id ? -1 : w.id)}
                                      className={`rounded-lg px-3.5 py-1.5 text-xs font-bold transition-all shadow-xs ${
                                        isSelected
                                          ? "bg-blue-600 text-white ring-2 ring-blue-600 ring-offset-1"
                                          : "border border-slate-300 bg-white text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 dark:hover:bg-slate-700"
                                      }`}
                                    >
                                      Week {w.weekNumber}
                                    </button>
                                  );
                                })}
                              </div>

                              {submitted.filter((w) => activeWeekId === w.id).map((activeWeek) => (
                                <div key={activeWeek.id} className="mt-4">
                                  {record(activeWeek)}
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
    </>}
    {selected && <div className="fixed inset-0 z-50 overflow-y-auto bg-slate-950/50 p-4"><form onSubmit={event => void save(event)} className="mx-auto my-8 max-w-2xl rounded-2xl bg-white p-6 shadow-2xl"><h2 className="text-xl font-bold">{selected.action === "submit" ? "Weekly progress report" : "Reject weekly report"} · Week {selected.week.weekNumber}</h2><p className="mt-2 text-sm text-slate-500">{formatDate(selected.week.periodStart)} – {formatDate(selected.week.periodEnd)}</p>{selected.action === "submit" ? <><label className="mt-5 block text-sm font-semibold">Work performed during this week<textarea required maxLength={3000} rows={6} value={description} onChange={event => setDescription(event.target.value)} className="input mt-2"/></label><div className="mt-5 grid gap-4 sm:grid-cols-2"><label className="block text-sm font-semibold">Photo 1 <span className="text-rose-600">*</span><input type="file" accept="image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp" required={!(selected.week.revision > 0 && selected.week.photo1OriginalName)} onChange={event => { const file=event.target.files?.[0]??null; if(file&&file.size>10*1024*1024){event.target.value="";setPhoto1(null);setError("Photos must be 10 MiB or smaller.");}else{setPhoto1(file);setError("");} }} className="mt-2 block w-full rounded-xl border border-slate-300 p-3 text-xs"/></label><label className="block text-sm font-semibold">Photo 2 <span className="text-rose-600">*</span><input type="file" accept="image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp" required={!(selected.week.revision > 0 && selected.week.photo2OriginalName)} onChange={event => { const file=event.target.files?.[0]??null; if(file&&file.size>10*1024*1024){event.target.value="";setPhoto2(null);setError("Photos must be 10 MiB or smaller.");}else{setPhoto2(file);setError("");} }} className="mt-2 block w-full rounded-xl border border-slate-300 p-3 text-xs"/></label></div>{selected.week.photo1OriginalName && selected.week.photo2OriginalName && !photo1 && !photo2 && <p className="mt-2 text-xs text-slate-500">Existing photos (“{selected.week.photo1OriginalName}”, “{selected.week.photo2OriginalName}”) will be kept unless you choose replacements.</p>}<label className="mt-5 block text-sm font-semibold">Upload Report PDF <span className="font-normal text-slate-500">(optional)</span><input type="file" accept=".pdf,application/pdf" onChange={event => { const file=event.target.files?.[0]??null; if(file&&file.size>10*1024*1024){event.target.value="";setReportPdf(null);setError("Report PDFs must be 10 MiB or smaller.");}else{setReportPdf(file);setError("");} }} className="mt-2 block w-full rounded-xl border border-slate-300 p-3 text-sm"/></label>{selected.week.reportPdfOriginalName && !reportPdf && <p className="mt-2 text-xs text-slate-500">Existing PDF “{selected.week.reportPdfOriginalName}” will be kept unless you choose a replacement.</p>}</> : <label className="mt-5 block text-sm font-semibold">Rejection reason<textarea required maxLength={1000} rows={4} value={reason} onChange={event => setReason(event.target.value)} className="input mt-2"/></label>}{error && <p role="alert" className="mt-4 text-sm text-red-700">{error}</p>}<div className="mt-5 flex gap-3"><button disabled={busy || !(selected.action === "submit" ? (description.trim() && hasRequiredPhotos(selected.week)) : reason.trim())} className="text-sm">{busy ? <LoadingSpinner label="Saving…"/> : selected.action === "submit" ? "Send for Review" : "Confirm Rejection"}</button><button type="button" data-button-variant="outline" disabled={busy} className="text-sm" onClick={() => setSelected(null)}>Cancel</button></div></form></div>}
  </section>;
}
