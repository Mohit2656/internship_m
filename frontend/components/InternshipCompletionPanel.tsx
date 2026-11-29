"use client";
import { useEffect, useRef, useState } from "react";
import { api } from "@/lib/api";
import { completionLabel, InternshipCompletion } from "@/lib/internship-completion";
import { formatDateTime } from "@/lib/monthly-progress";
import { LoadingSpinner } from "@/components/LoadingSpinner";
import { internshipDisplayLabel } from "@/lib/internship-label";

function Confirmation({ completion, reopening, busy, onClose, onConfirm }: { completion: InternshipCompletion; reopening: boolean; busy: boolean; onClose: () => void; onConfirm: (remarks: string) => void }) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [remarks, setRemarks] = useState("");
  useEffect(() => { dialog.current?.showModal(); }, []);
  return <dialog ref={dialog} onCancel={e => { if (busy) e.preventDefault(); }} onClose={onClose} aria-labelledby="completion-confirm-title" className="m-auto w-[min(95vw,34rem)] rounded-2xl border border-slate-200 bg-white p-6 text-slate-900 shadow-xl backdrop:bg-slate-950/50">
    <form onSubmit={e => { e.preventDefault(); if (!busy && (!reopening || remarks.trim().length >= 5)) onConfirm(remarks.trim()); }}>
      <h3 id="completion-confirm-title" className="text-xl font-bold">{reopening ? "Reopen internship?" : "Mark internship as completed?"}</h3>
      <p className="mt-4 font-semibold">{completion.studentName} · {completion.uid ?? "UID unavailable"}</p><p className="mt-1 text-sm">{completion.companyName} · {completion.startDate} to {completion.endDate}</p>
      <p className="mt-4 text-sm text-slate-600">{reopening ? "The official completion will be reopened. The previous approval remains in history and the student will be notified." : "This internship will be officially marked COMPLETED. The student will be notified and internship details will be locked until IIIC reopens it."}</p>
      <label className="mt-4 block text-sm font-semibold">{reopening ? "Reopening reason (required)" : "Remarks (optional)"}<textarea autoFocus value={remarks} onChange={e => setRemarks(e.target.value)} required={reopening} minLength={reopening ? 5 : undefined} maxLength={1000} disabled={busy} className="mt-2 w-full rounded-xl border border-slate-300 p-3 font-normal" /></label>
      <div className="mt-5 flex flex-wrap gap-3"><button disabled={busy || (reopening && remarks.trim().length < 5)}>{busy ? <LoadingSpinner label={reopening ? "Reopening…" : "Completing…"}/> : reopening ? "Confirm Reopening" : "Confirm Completion"}</button><button type="button" data-button-variant="outline" disabled={busy} onClick={onClose}>Cancel</button></div>
    </form>
  </dialog>;
}

export function InternshipCompletionPanel({ studentId }: { studentId: number }) {
  const [completions, setCompletions] = useState<InternshipCompletion[]>([]);
  const [completion, setCompletion] = useState<InternshipCompletion | null>(null);
  const [error, setError] = useState("");
  const [action, setAction] = useState<"complete" | "reopen" | null>(null);
  const [saving, setSaving] = useState(false);
  const actionPending = useRef(new Set<string>());
  const [success, setSuccess] = useState("");
  useEffect(() => { const controller = new AbortController(); setCompletion(null); api.get<InternshipCompletion[]>(`/admin/students/${studentId}/internship-completions`, { signal: controller.signal }).then(r => { setCompletions(r.data); setCompletion(r.data[0] ?? null); }).catch(() => { if (!controller.signal.aborted) setError("Completion requirements could not be loaded."); }); return () => controller.abort(); }, [studentId]);
  async function decide(remarks: string) {
    if (!completion || !action) return;
    const selectedAction = action; const key = `completion:${completion.internshipId}:${selectedAction}`;
    if (actionPending.current.has(key)) return;
    actionPending.current.add(key); setSaving(true);
    setError(""); setSuccess("");
    try { const { data } = await api.post<InternshipCompletion>(`/admin/students/${studentId}/internship-completion/${selectedAction}`, { revision: completion.revision, remarks }, { params: { internshipId: completion.internshipId } }); setCompletion(data); setCompletions(items => items.map(item => item.internshipId === data.internshipId ? data : item)); setSuccess(selectedAction === "complete" ? "Internship officially completed. The student has been notified." : "Internship reopened. The reason and previous approval are retained in history."); setAction(null); }
    catch (failure) { setError((failure as { response?: { data?: { message?: string } } }).response?.data?.message || "The action could not be saved. Refresh the record and try again."); }
    finally { actionPending.current.delete(key); setSaving(false); }
  }
  const completionInProgress = completion?.status === "IN_PROGRESS" || completion?.status === "NOT_STARTED";
  return <section id="internship-completion" className="rounded-2xl border border-slate-200 bg-white p-6"><h2 className="text-lg font-bold">Internship Completion</h2>
    {error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}{success && <p role="status" className="mt-3 text-sm text-emerald-700">{success}</p>}
    {completions.length > 1 && <label className="mt-4 block text-sm font-semibold">Selected internship<select className="input mt-1" value={completion?.internshipId ?? ""} onChange={event => setCompletion(completions.find(item => item.internshipId === Number(event.target.value)) ?? null)}>{completions.map(item => <option key={item.internshipId} value={item.internshipId}>Internship {item.internshipNumber} — {item.companyName}</option>)}</select></label>}
    {!completion ? <p className="mt-4 text-sm text-slate-500">{error ? "Reload this student record to retry." : "Checking mandatory reports and mentor reviews…"}</p> : <>
      <p className="mt-3 font-semibold">{completion.studentName} · {completion.uid ?? "UID unavailable"}</p><p className="mt-1 text-sm text-slate-600">{completion.companyName} · {completion.startDate} to {completion.endDate} · {completion.totalWeeks} weeks · Session {completion.sessionName ?? "Unassigned"}</p>
      {completionInProgress ? <div className="mt-4 flex items-center gap-3 rounded-xl bg-blue-50 px-4 py-3"><span className="h-2.5 w-2.5 rounded-full bg-blue-600" aria-hidden="true"/><p className="text-sm font-semibold text-blue-900">{completion.status === "NOT_STARTED" ? "Not Started" : "In Progress"}</p></div> : <>
        <p className="mt-4 inline-block rounded-full bg-blue-50 px-3 py-1 text-xs font-bold">{completionLabel(completion.status)}</p>
        <dl className="mt-5 grid gap-4 text-sm sm:grid-cols-2 lg:grid-cols-4">{[["Required reports", `${completion.requiredReports} (${completion.weeklyRequired} weekly + ${completion.monthlyRequired} monthly)`], ["Reports submitted", completion.submittedReports], ["Reports pending", completion.pendingReports], ["Mentor-approved reports", `${completion.approvedReports} / ${completion.requiredReports}`], ["Mentor approval", completion.mentorApprovalStatus], ...(completion.status === "COMPLETED" ? [["Completion date", completion.completedAt ? formatDateTime(completion.completedAt) : "Unavailable"], ["Completed by", completion.reviewer ?? "Unavailable"]] : [])].map(([label, value]) => <div key={label}><dt className="text-xs text-slate-500">{label}</dt><dd className="mt-1 font-semibold">{value}</dd></div>)}</dl>
        {completion.remarks && <p className="mt-4 text-sm">Remarks: {completion.remarks}</p>}
        {completion.status !== "COMPLETED" && <><p className="mt-5 text-sm font-semibold">{completion.eligible ? "All completion requirements are satisfied." : "Completion requirements outstanding"}</p>{completion.blockers.length > 0 && <ul className="mt-2 list-inside list-disc text-sm text-amber-800">{completion.blockers.map(b => <li key={b}>{b}</li>)}</ul>}{completion.eligible && <button className="mt-4 text-sm" disabled={saving} onClick={() => setAction("complete")}>Mark Internship as Completed</button>}</>}
        {completion.status === "COMPLETED" && <button data-button-variant="outline" className="mt-5 text-sm" disabled={saving} onClick={() => setAction("reopen")}>Reopen Internship</button>}
        {completion.history.length > 0 && <details className="mt-5 border-t border-slate-200 pt-4"><summary className="cursor-pointer text-sm font-semibold">Completion audit history ({completion.history.length})</summary>{completion.history.map(event => <div key={event.revision} className="mt-3 rounded-xl bg-slate-50 p-3 text-sm"><p className="font-semibold">{completionLabel(event.previousStatus)} → {completionLabel(event.finalStatus)}</p><p>{event.reviewer} · {formatDateTime(event.performedAt)}</p>{event.remarks && <p className="mt-1">{event.remarks}</p>}</div>)}</details>}
      </>}
      {action && <Confirmation completion={completion} reopening={action === "reopen"} busy={saving} onClose={() => setAction(null)} onConfirm={decide} />}
    </>}
  </section>;
}

export function StudentCompletionStatus() {
  const [completions, setCompletions] = useState<InternshipCompletion[]>([]);
  const [completion, setCompletion] = useState<InternshipCompletion | null>(null);
  const [error, setError] = useState("");
  useEffect(() => { const controller = new AbortController(); api.get<InternshipCompletion[]>("/student/internship-completions", { signal: controller.signal }).then(r => { setCompletions(r.data); setCompletion(r.data[0] ?? null); }).catch(failure => { if (!controller.signal.aborted && failure.response?.status !== 404) setError("Internship completion status could not be loaded."); }); return () => controller.abort(); }, []);
  if (!completion && !error) return null;

  const status = completion?.status ?? "";
  const isCompleted = status === "COMPLETED";
  const isTerminated = status === "TERMINATED_EARLY";
  const isPendingCompletion = status === "COMPLETION_PENDING";
  const badgeStyle = isCompleted
    ? "border-emerald-200 bg-emerald-50 text-emerald-800"
    : isTerminated
    ? "border-red-200 bg-red-50 text-red-800"
    : isPendingCompletion
    ? "border-amber-200 bg-amber-50 text-amber-800"
    : status === "NOT_STARTED"
    ? "border-slate-200 bg-slate-100 text-slate-700"
    : "border-blue-200 bg-blue-50 text-blue-800";
  const required = completion?.requiredReports ?? 0;
  const approved = completion?.approvedReports ?? 0;
  const pct = required > 0 ? Math.min(100, Math.round((approved / required) * 100)) : 0;
  const lastReopened = completion?.history?.at(-1);

  return (
    <section
      id="internship-completion"
      className={`mt-6 rounded-2xl border bg-white p-5 sm:p-6 ${isCompleted ? "border-emerald-200" : "border-slate-200"}`}
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-xs font-bold uppercase tracking-[0.14em] text-blue-700">Academic Milestone</p>
          <h2 className="mt-1 text-lg font-bold text-slate-950">Internship Completion</h2>
        </div>
        {completion && (
          <span className={`rounded-full border px-3 py-1 text-xs font-bold whitespace-nowrap ${badgeStyle}`}>
            {completionLabel(completion.status)}
          </span>
        )}
      </div>

      {error && <p role="alert" className="mt-3 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}

      {completions.length > 1 && (
        <label className="mt-4 block text-sm font-semibold text-slate-800">
          Selected internship
          <select
            className="input mt-1.5"
            value={completion?.internshipId ?? ""}
            onChange={event => setCompletion(completions.find(item => item.internshipId === Number(event.target.value)) ?? null)}
          >
            {completions.map(item => (
              <option key={item.internshipId} value={item.internshipId}>
                Internship {item.internshipNumber} — {item.companyName}
              </option>
            ))}
          </select>
        </label>
      )}

      {completion && (
        <div className="mt-4 space-y-4">
          <div className="flex flex-wrap items-center gap-x-2 gap-y-1 text-sm text-slate-700">
            <span className="font-semibold text-slate-900">
              {internshipDisplayLabel(completion.internshipNumber, completions.length > 1)}
            </span>
            <span aria-hidden="true" className="text-slate-400">·</span>
            <span className="font-medium">{completion.companyName}</span>
            {completion.startDate && completion.endDate && (
              <>
                <span aria-hidden="true" className="text-slate-400">·</span>
                <span className="text-slate-600">{completion.startDate} to {completion.endDate}</span>
              </>
            )}
            <span aria-hidden="true" className="text-slate-400">·</span>
            <span className="text-slate-600">Session: {completion.sessionName ?? "Unassigned"}</span>
          </div>

          <div className="rounded-xl border border-slate-200/80 bg-slate-50/80 p-4">
            <div className="flex items-center justify-between gap-2 text-xs font-semibold text-slate-700">
              <span>Mandatory report approvals</span>
              <span>{approved} / {required} ({pct}%)</span>
            </div>
            <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-slate-200" aria-hidden="true">
              <div
                className={`h-full rounded-full transition-all ${isCompleted ? "bg-emerald-600" : "bg-blue-600"}`}
                style={{ width: `${pct}%` }}
              />
            </div>
            <dl className="mt-3 grid grid-cols-2 gap-3 text-xs sm:grid-cols-4">
              <div>
                <dt className="text-slate-500">Weekly Required</dt>
                <dd className="mt-0.5 font-semibold text-slate-900">{completion.weeklyRequired ?? 0}</dd>
              </div>
              <div>
                <dt className="text-slate-500">Monthly Required</dt>
                <dd className="mt-0.5 font-semibold text-slate-900">{completion.monthlyRequired ?? 0}</dd>
              </div>
              <div>
                <dt className="text-slate-500">Submitted / Remaining</dt>
                <dd className="mt-0.5 font-semibold text-slate-900">{completion.submittedReports ?? 0} / {completion.pendingReports ?? 0}</dd>
              </div>
              <div>
                <dt className="text-slate-500">Mentor Report Approval</dt>
                <dd className="mt-0.5 font-semibold text-slate-900">{completion.mentorApprovalStatus === "APPROVED" ? "Approved" : "Pending"}</dd>
              </div>
            </dl>
          </div>

          {completion.completedAt ? (
            <p className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-900">
              Officially completed on {formatDateTime(completion.completedAt)}
            </p>
          ) : (
            <div className="flex flex-col gap-3 rounded-xl bg-slate-50 px-4 py-3 text-sm text-slate-600 sm:flex-row sm:items-center sm:justify-between">
              <p>
                {approved}/{required} mandatory reports approved. Official completion requires IIIC approval.
              </p>
              {!isTerminated && required > approved && (
                <a
                  href="/student/progress-reports"
                  data-button-variant="outline"
                  className="ui-button shrink-0 text-xs sm:text-sm"
                >
                  Open Progress Reports
                </a>
              )}
            </div>
          )}

          {lastReopened?.finalStatus === "IN_PROGRESS" && (
            <p className="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
              Reopened: {lastReopened.remarks}
            </p>
          )}
        </div>
      )}
    </section>
  );
}
