"use client";
import Link from "next/link";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import { formatDateTime } from "@/lib/monthly-progress";
import { AppNotification, NotificationInbox, NotificationRole, notificationRolePath, syncNotificationCount } from "@/lib/notifications";

const eventLabels: Record<string, string> = {
  RESUME_UPLOADED: "Resume uploaded", RESUME_UPDATED: "Resume updated", RESUME_CORRECTED: "Resume corrected", RESUME_PARSED: "Resume analysis complete",
  INTERNSHIP_COMPLETED: "Internship completed", INTERNSHIP_REOPENED: "Internship reopened",
  INTERNSHIP_DETAILS_SUBMITTED: "Internship details submitted", INTERNSHIP_DETAILS_UPDATED: "Internship details updated",
  OPPORTUNITY_MATCH: "Opportunity recommendation", ATTENDANCE_APPROVED: "Attendance approved", ATTENDANCE_REJECTED: "Attendance rejected", ATTENDANCE_MANUAL_REVIEW: "Attendance review requested",
  WEEKLY_REPORT_SUBMITTED: "Weekly report submitted", WEEKLY_REPORT_APPROVED: "Weekly report approved", WEEKLY_REPORT_REJECTED: "Weekly report rejected", WEEKLY_REPORT_REVIEWED: "Weekly report reviewed", WORKPLACE_REJECTED: "Workplace feedback", REPORT_APPROVED: "Report approved", REPORT_SUBMITTED: "Report submitted",
  INDUSTRY_DIRECT_MESSAGE: "Direct message", INDUSTRY_FEEDBACK_SUBMITTED: "Industry mentor feedback", INDUSTRY_FEEDBACK_ACKNOWLEDGED: "Feedback acknowledged", INDUSTRY_FEEDBACK_REPLIED: "Feedback response",
};
const internshipApprovalTypes = new Set(["INTERNSHIP_MENTOR_APPROVED", "INTERNSHIP_IIIC_APPROVED"]);
const internshipSubmissionTypes = new Set(["INTERNSHIP_DETAILS_SUBMITTED", "INTERNSHIP_DETAILS_UPDATED"]);

export function RecentNotifications({ role = "ADMIN", sessionId }: { role?: NotificationRole; sessionId?: number | null }) {
  const rolePath = notificationRolePath(role);
  const path = `${rolePath}/notifications`;
  const [inbox, setInbox] = useState<NotificationInbox | null>(null);
  const [error, setError] = useState("");
  const [refresh, setRefresh] = useState(0);
  useEffect(() => {
    const abort = new AbortController();
    const params = sessionId ? { sessionId, academicSessionId: sessionId } : undefined;
    api.get<NotificationInbox>(path, { params, signal: abort.signal }).then(({ data }) => {
      if (!abort.signal.aborted) { setInbox(data); setError(""); }
    }).catch(() => { if (!abort.signal.aborted) setError("Recent activity could not be loaded."); });
    return () => abort.abort();
  }, [path, refresh, sessionId]);
  return <section className="mt-6 rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <h2 className="text-lg font-bold">Recent activity{inbox ? ` · ${inbox.unreadCount} unread` : ""}</h2>
      <div className="flex flex-wrap items-center gap-2" role="group" aria-label="Recent activity actions">
        <button type="button" data-button-variant="text" className="ui-button" onClick={() => setRefresh(value => value + 1)}>Refresh activity</button>
        <Link href={path} data-button-variant="text" className="ui-button">All notifications</Link>
      </div>
    </div>
    {error ? <p role="alert" className="mt-4 text-sm text-red-700">{error}</p> : !inbox ? <p className="mt-4 text-sm text-slate-500">Loading activity...</p> : inbox.content.length === 0 ? <p className="mt-4 text-sm text-slate-500">No activity yet. Student resume updates will appear here.</p> : <ul className="mt-4 divide-y divide-slate-100">{inbox.content.slice(0, 3).map(item => <li key={item.id} className="py-3"><div className="flex flex-wrap justify-between gap-2"><Link href={item.actionUrl.startsWith(`/${role.toLowerCase()}/`) ? item.actionUrl : path} className="text-sm font-semibold text-blue-700 hover:underline">{item.title}</Link><span className="text-xs text-slate-500">{item.readAt ? "Read" : "Unread"} · <time dateTime={item.createdAt}>{formatDateTime(item.createdAt)}</time></span></div><p className="mt-2 text-sm text-slate-600">{item.message}</p></li>)}</ul>}
  </section>;
}

export function NotificationsContent({ role = "STUDENT", sessionId, embedded = false }: { role?: NotificationRole; sessionId?: number | null; embedded?: boolean } = {}) {
  const router = useRouter();
  const rolePath = notificationRolePath(role);
  const notificationsPath = `${rolePath}/notifications`;
  const [inbox, setInbox] = useState<NotificationInbox | null>(null);
  const [page, setPage] = useState(0);
  const [revision, setRevision] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  useEffect(() => {
    const abort = new AbortController(); setLoading(true); setError("");
    const params = { page, ...(sessionId ? { sessionId, academicSessionId: sessionId } : {}) };
    const refresh = () => { void api.get<NotificationInbox>(notificationsPath, { params, signal: abort.signal })
      .then(({ data }) => { if (!abort.signal.aborted) { setInbox(data); syncNotificationCount(); } })
      .catch(() => { if (!abort.signal.aborted) setError("Notifications could not be loaded. Please try again."); })
      .finally(() => { if (!abort.signal.aborted) setLoading(false); }); };
    refresh(); const timer = window.setInterval(refresh, 30_000); window.addEventListener("focus", refresh);
    return () => { abort.abort(); window.clearInterval(timer); window.removeEventListener("focus", refresh); };
  }, [notificationsPath, page, revision, sessionId]);
  async function markRead(notification?: AppNotification, open = false) {
    if (notification?.readAt) {
      setInbox(current => current ? { ...current, content: current.content.filter(item => item.id !== notification.id) } : current);
      if (open && notification.actionUrl.startsWith(`${rolePath}/`)) router.push(notification.actionUrl);
      return;
    }
    if (busy) return; setBusy(true); setError("");
    try {
      const { data } = await api.patch<{ unreadCount: number }>(notification ? `${notificationsPath}/${notification.id}/read` : `${notificationsPath}/read-all`);
      setInbox(current => {
        if (!current) return current;
        const unreadCount = data?.unreadCount ?? Math.max(0, current.unreadCount - (notification ? 1 : current.unreadCount));
        if (!notification) return { ...current, content: [], totalElements: 0, totalPages: 0, unreadCount };
        const content = current.content.filter(item => item.id !== notification.id);
        const totalElements = Math.max(0, (current.totalElements ?? current.content.length) - (content.length === current.content.length ? 0 : 1));
        return { ...current, content, totalElements, totalPages: Math.ceil(totalElements / 30), unreadCount };
      });
      syncNotificationCount();
      if (open && notification && notification.actionUrl.startsWith(`${rolePath}/`)) router.push(notification.actionUrl);
    } catch { setError("Notifications could not be updated. Please try again."); }
    finally { setBusy(false); }
  }

  const content = (
    <div className={embedded ? "w-full" : ""}>
      {!embedded && (
        <>
          <Link href={`${rolePath}/dashboard`} className="back-pill" aria-label="Back to Dashboard">
            <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" className="h-4 w-4 shrink-0">
              <path strokeLinecap="round" strokeLinejoin="round" d="M15 19l-7-7 7-7" />
            </svg>
            <span>Back to Dashboard</span>
          </Link>
          <div className="mt-6 flex flex-wrap items-center justify-between gap-4">
            <div>
              <h1 className="text-3xl font-bold tracking-tight text-slate-950">Notifications</h1>
              <p className="mt-2 text-sm leading-6 text-slate-600">{role === "ADMIN" ? "Student resume updates and review activity in one place." : role === "MENTOR" ? "Attendance and progress submissions from your assigned students in one place." : role === "INDUSTRY_MENTOR" ? "Direct messages, feedback acknowledgements, and responses in one place." : "Internship approvals, new opportunities, report feedback, and deadline reminders in one place."}</p>
            </div>
            <button type="button" data-button-variant="outline" disabled={loading || busy || !inbox?.unreadCount} onClick={() => void markRead()} className="text-sm">Mark all as read</button>
          </div>
        </>
      )}
      {embedded && (
        <div className="flex items-center justify-between gap-3 mb-4">
          <p role="status" className="text-sm font-semibold text-blue-700">
            {inbox ? `${inbox.unreadCount} unread notification${inbox.unreadCount === 1 ? "" : "s"}` : "Activity"}
          </p>
          <button type="button" data-button-variant="outline" disabled={loading || busy || !inbox?.unreadCount} onClick={() => void markRead()} className="text-xs">
            Mark all as read
          </button>
        </div>
      )}
      {error && <p role="alert" className="mt-5 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}<button type="button" data-button-variant="text" onClick={() => setRevision(value => value + 1)} className="ml-3">Retry</button></p>}
      {loading ? <p role="status" className="mt-6 rounded-2xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">Loading notifications...</p> : inbox && <>
        {!embedded && <p role="status" className="mt-5 text-sm font-semibold text-blue-700">{inbox.unreadCount} unread</p>}
        {inbox.content.length === 0 ? <section className="mt-5 rounded-2xl border border-slate-200 bg-white px-6 py-12 text-center"><h2 className="font-semibold text-slate-900">No notifications yet</h2><p className="mx-auto mt-2 max-w-md text-sm leading-6 text-slate-500">{role === "ADMIN" ? "Student resume updates and review activity will appear here." : role === "MENTOR" ? "Attendance and progress submissions from your assigned students will appear here." : role === "INDUSTRY_MENTOR" ? "Direct messages, feedback acknowledgements, and responses will appear here." : "Internship approvals, new opportunities, report feedback, and deadline reminders will appear here."}</p>{role !== "INDUSTRY_MENTOR" && <Link href={role === "ADMIN" ? "/admin/students" : role === "MENTOR" ? "/mentor/attendance" : "/student/opportunities"} className="ui-button mt-5 text-sm">{role === "ADMIN" ? "View students" : role === "MENTOR" ? "View attendance" : "Browse opportunities"}</Link>}</section> : <div className="mt-4 space-y-3" aria-busy={busy}>{inbox.content.map(item => <article key={item.id} className={`rounded-xl border p-4 sm:p-5 ${item.readAt ? "border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900" : "border-blue-200 bg-blue-50/60 dark:border-blue-900/40 dark:bg-blue-950/20"}`}>
          <p className="mb-1 text-xs font-semibold uppercase tracking-wide text-blue-700">{item.type === "INTERNSHIP_MENTOR_APPROVED" ? "Faculty mentor approval" : item.type === "INTERNSHIP_IIIC_APPROVED" ? "IIIC coordinator approval" : item.type === "ATTENDANCE_SUBMITTED" ? "Attendance submitted" : item.type === "OPPORTUNITY_PUBLISHED" ? "New opportunity" : item.type === "REPORT_REJECTED" ? "Report feedback" : eventLabels[item.type] ?? item.type.replaceAll("_", " ").toLowerCase()}</p>
          <div className="flex flex-wrap items-start justify-between gap-3"><h2 className="min-w-0 break-words text-base sm:text-lg font-bold text-slate-950 dark:text-slate-100">{item.title}</h2><span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${item.readAt ? "bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300" : "bg-blue-700 text-white"}`}>{item.readAt ? "Read" : "Unread"}</span></div>
          <p className="mt-2 whitespace-pre-wrap break-words text-sm leading-6 text-slate-700 dark:text-slate-300">{item.message}</p>
          {item.rejectionReason && <div className="mt-3 rounded-xl border border-red-100 bg-red-50 p-3 text-sm text-red-800 dark:border-red-900/40 dark:bg-red-950/20 dark:text-red-300"><p className="font-bold">Rejection reason</p><p className="mt-1 whitespace-pre-wrap break-words">{item.rejectionReason}</p></div>}
          <p className="mt-3 text-xs leading-5 text-slate-500 dark:text-slate-400">{internshipApprovalTypes.has(item.type) ? "Approved: " : item.type === "ATTENDANCE_SUBMITTED" ? "Submitted: " : item.type === "OPPORTUNITY_PUBLISHED" ? "Published: " : item.type === "REPORT_REJECTED" ? "Rejected: " : "Notified: "}<time dateTime={item.createdAt}>{formatDateTime(item.createdAt)}</time>{item.mentorName && <> · Faculty mentor: {item.mentorName}</>}</p>
          <div className="mt-3 flex flex-wrap gap-2"><button type="button" disabled={busy} onClick={() => void markRead(item, true)} className="compact-btn border border-[#1d4ed8] bg-[#114f87] text-white hover:border-[#1e40af] hover:bg-[#1e40af] active:border-[#1e3a8a] active:bg-[#1e3a8a] disabled:cursor-not-allowed disabled:opacity-60 dark:border-[#60a5fa] dark:bg-[#1d4ed8] dark:hover:border-[#3b82f6] dark:hover:bg-[#1e40af]">{internshipApprovalTypes.has(item.type) ? "View internship" : internshipSubmissionTypes.has(item.type) ? "Review internship" : item.type === "ATTENDANCE_SUBMITTED" ? "View attendance" : item.type === "OPPORTUNITY_PUBLISHED" ? "View opportunity" : item.type === "REPORT_REJECTED" ? "Open report" : item.type === "INDUSTRY_DIRECT_MESSAGE" ? "Open message" : item.type.startsWith("INDUSTRY_FEEDBACK_") ? "Open feedback" : "Open task"}</button>{!item.readAt && <button type="button" data-button-variant="outline" disabled={busy} onClick={() => void markRead(item)} className="compact-btn border border-[#1d4ed8] bg-[#eff6ff] text-[#1d4ed8] hover:border-[#1d4ed8] hover:bg-[#dbeafe] hover:text-[#1e3a8a] disabled:cursor-not-allowed disabled:opacity-60 dark:border-[#80b7ff] dark:bg-[#182c48] dark:text-[#80b7ff] dark:hover:bg-[#243f62] dark:hover:text-[#dbeafe]">Mark as read</button>}</div>
        </article>)}</div>}
        {inbox.totalPages > 1 && <div className="mt-6 flex items-center justify-between gap-3 text-sm"><button type="button" data-button-variant="outline" disabled={page === 0 || busy} onClick={() => setPage(value => value - 1)}>Previous</button><span>Page {page + 1} of {inbox.totalPages}</span><button type="button" data-button-variant="outline" disabled={page + 1 >= inbox.totalPages || busy} onClick={() => setPage(value => value + 1)}>Next</button></div>}
      </>}
    </div>
  );

  if (embedded) return content;
  return <main className="mx-auto max-w-4xl px-4 py-6 sm:px-8 sm:py-10">{content}</main>;
}
