"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import FeedbackAcknowledgementSummary from "@/components/FeedbackAcknowledgementSummary";
import { LoadingSpinner } from "@/components/LoadingSpinner";
import { api } from "@/lib/api";
import { IndustryMentorFeedback } from "@/lib/industry-mentor-accounts";

type StudentFeedbackGroup = {
  studentUserId: number;
  studentName: string;
  studentUid: string | null;
  studentEmail: string;
  companyName: string;
  industryMentorName: string;
  entries: IndustryMentorFeedback[];
  hasPending: boolean;
};

export function FeedbackDirectory({
  role,
  sessionId,
}: {
  role: "MENTOR" | "ADMIN";
  sessionId?: number | null;
}) {
  const [items, setItems] = useState<IndustryMentorFeedback[]>([]);
  const [selectedStudentId, setSelectedStudentId] = useState<number | null>(null);
  const [loading, setLoading] = useState(true);
  const [ackingId, setAckingId] = useState<number | null>(null);
  const ackingInFlight = useRef<Set<number>>(new Set());
  const [replyOpenId, setReplyOpenId] = useState<number | null>(null);
  const [replyTextById, setReplyTextById] = useState<Record<number, string>>({});
  const [replyingId, setReplyingId] = useState<number | null>(null);
  const [error, setError] = useState("");

  const basePath =
    role === "ADMIN" ? "/admin/industry-updates/feedback" : "/mentor/industry-updates/feedback";

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = role === "ADMIN" && sessionId ? { academicSessionId: sessionId } : undefined;
      const { data } = await api.get<IndustryMentorFeedback[]>(basePath, { params });
      setItems(data);
    } catch {
      setError("Unable to load industry mentor feedback.");
    } finally {
      setLoading(false);
    }
  }, [basePath, role, sessionId]);

  useEffect(() => {
    void load();
  }, [load]);

  async function acknowledge(feedbackId: number) {
    if (ackingInFlight.current.has(feedbackId)) return;
    ackingInFlight.current.add(feedbackId);
    setAckingId(feedbackId);
    setError("");
    try {
      const { data } = await api.post<IndustryMentorFeedback>(
        `${basePath}/${feedbackId}/acknowledge`
      );
      setItems((prev) => prev.map((it) => (it.id === feedbackId ? data : it)));
    } catch {
      setError("Could not acknowledge feedback.");
    } finally {
      ackingInFlight.current.delete(feedbackId);
      setAckingId(null);
    }
  }

  async function sendReply(feedbackId: number) {
    const text = (replyTextById[feedbackId] ?? "").trim();
    if (!text) return;
    setReplyingId(feedbackId);
    setError("");
    try {
      const { data } = await api.post<IndustryMentorFeedback>(
        `${basePath}/${feedbackId}/reply`,
        { replyText: text }
      );
      setItems((prev) => prev.map((it) => (it.id === feedbackId ? data : it)));
      setReplyTextById((prev) => ({ ...prev, [feedbackId]: "" }));
      setReplyOpenId(null);
    } catch {
      setError("Could not send reply.");
    } finally {
      setReplyingId(null);
    }
  }

  const totalFeedback = items.length;
  const acknowledgedCount = items.filter((f) => f.acknowledged).length;
  const pendingCount = totalFeedback - acknowledgedCount;

  const studentGroups = useMemo<StudentFeedbackGroup[]>(() => {
    const map = new Map<number, StudentFeedbackGroup>();
    const sorted = [...items].sort(
      (a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    );
    for (const f of sorted) {
      let g = map.get(f.studentUserId);
      if (!g) {
        g = {
          studentUserId: f.studentUserId,
          studentName: f.studentName,
          studentUid: f.studentUid,
          studentEmail: f.studentEmail,
          companyName: f.internshipCompanyName || f.companyName || "—",
          industryMentorName: f.industryMentorName,
          entries: [],
          hasPending: false,
        };
        map.set(f.studentUserId, g);
      }
      g.entries.push(f);
      if (!f.acknowledged) g.hasPending = true;
    }
    for (const g of map.values()) {
      const companies = Array.from(
        new Set(g.entries.map((e) => e.internshipCompanyName || e.companyName).filter(Boolean))
      );
      const mentors = Array.from(
        new Set(g.entries.map((e) => e.industryMentorName).filter(Boolean))
      );
      g.companyName = companies.length > 0 ? companies.join(", ") : "—";
      g.industryMentorName = mentors.length > 0 ? mentors.join(", ") : "—";
    }
    return Array.from(map.values()).sort((a, b) => a.studentName.localeCompare(b.studentName));
  }, [items]);

  const activeGroup =
    studentGroups.find((g) => g.studentUserId === selectedStudentId) ?? null;

  const activeInternshipGroups = useMemo(() => {
    if (!activeGroup) return [];
    const byNum = new Map<number, IndustryMentorFeedback[]>();
    for (const entry of activeGroup.entries) {
      const num = entry.internshipNumber ?? 1;
      const list = byNum.get(num) ?? [];
      list.push(entry);
      byNum.set(num, list);
    }
    return Array.from(byNum.entries())
      .sort(([a], [b]) => a - b)
      .map(([internshipNumber, entries]) => {
        const companies = Array.from(
          new Set(entries.map((e) => e.internshipCompanyName || e.companyName).filter(Boolean))
        );
        const mentors = Array.from(
          new Set(entries.map((e) => e.industryMentorName).filter(Boolean))
        );
        const acked = entries.filter((e) => e.acknowledged).length;
        return {
          internshipNumber,
          companyName: companies.length > 0 ? companies.join(", ") : "—",
          industryMentorName: mentors.length > 0 ? mentors.join(", ") : "—",
          entries,
          ackedCount: acked,
          pendingCount: entries.length - acked,
        };
      });
  }, [activeGroup]);

  return (
    <div className="space-y-6">
      {/* Summary Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="text-xs font-semibold uppercase tracking-wide text-slate-500">
            Total Feedback Received
          </div>
          <div className="mt-2 text-3xl font-bold text-slate-900">{totalFeedback}</div>
        </div>
        <div className="rounded-2xl border border-amber-200 bg-amber-50/40 p-5">
          <div className="text-xs font-semibold uppercase tracking-wide text-amber-800">
            Pending Acknowledgements
          </div>
          <div className="mt-2 text-3xl font-bold text-amber-700">{pendingCount}</div>
        </div>
        <div className="rounded-2xl border border-emerald-200 bg-emerald-50/40 p-5">
          <div className="text-xs font-semibold uppercase tracking-wide text-emerald-800">
            Acknowledged Feedback
          </div>
          <div className="mt-2 text-3xl font-bold text-emerald-700">{acknowledgedCount}</div>
        </div>
      </div>

      {error && (
        <p role="alert" className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-xs text-rose-700">
          {error}
        </p>
      )}

      {/* Students Table */}
      <section className="rounded-2xl border border-slate-200 bg-white p-6">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-lg font-bold text-slate-950">
              Students with Industry Mentor Feedback ({studentGroups.length})
            </h2>
            <p className="mt-0.5 text-xs text-slate-500">
              Click a student&apos;s name to view their feedback history and acknowledge pending feedback.
            </p>
          </div>
        </div>

        {loading ? (
          <p className="mt-5 text-sm text-slate-500">Loading feedback…</p>
        ) : studentGroups.length === 0 ? (
          <p className="mt-5 text-sm text-slate-500">
            No Industry Mentor feedback has been submitted yet.
          </p>
        ) : (
          <div className="mt-4 overflow-x-auto rounded-xl border border-slate-200">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-blue-50/70 text-xs font-semibold text-slate-700">
                <tr>
                  <th className="px-4 py-3">Student Name</th>
                  <th className="px-4 py-3">UID</th>
                  <th className="px-4 py-3">Company Name</th>
                  <th className="px-4 py-3">Industry Mentor</th>
                  <th className="px-4 py-3">Feedback Count</th>
                  <th className="px-4 py-3">Acknowledgement Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 bg-white">
                {studentGroups.map((group) => {
                  const selected = group.studentUserId === selectedStudentId;
                  return (
                    <tr
                      key={group.studentUserId}
                      className={selected ? "bg-purple-50/50" : "hover:bg-slate-50/80"}
                    >
                      <td className="px-4 py-3">
                        <button
                          type="button"
                          data-button-variant="text"
                          onClick={() =>
                            setSelectedStudentId(selected ? null : group.studentUserId)
                          }
                          className="p-0 text-left font-semibold text-blue-700 hover:underline"
                        >
                          {group.studentName}
                        </button>
                      </td>
                      <td className="px-4 py-3 text-slate-700">{group.studentUid || "—"}</td>
                      <td className="px-4 py-3 text-slate-700">{group.companyName}</td>
                      <td className="px-4 py-3 text-slate-700">{group.industryMentorName}</td>
                      <td className="px-4 py-3 font-semibold text-slate-900">
                        {group.entries.length}
                      </td>
                      <td className="px-4 py-3">
                        <span
                          className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
                            group.hasPending
                              ? "border-amber-200 bg-amber-50 text-amber-700"
                              : "border-emerald-300 bg-emerald-100 text-emerald-800"
                          }`}
                        >
                          {group.hasPending ? "Pending" : "Acknowledged"}
                        </span>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* Selected Student's Feedback Entries */}
      {activeGroup && (
        <section className="rounded-2xl border border-purple-200 bg-white p-6">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="text-xs font-semibold uppercase tracking-wide text-purple-700">
                Feedback History — Latest First
              </p>
              <h3 className="mt-1 text-xl font-bold text-slate-950">
                {activeGroup.studentName}
                {activeGroup.studentUid ? ` (${activeGroup.studentUid})` : ""}
              </h3>
              <p className="text-xs text-slate-500">
                Company: {activeGroup.companyName} · Industry Mentor: {activeGroup.industryMentorName}
              </p>
            </div>
            <button
              type="button"
              data-button-variant="outline"
              onClick={() => setSelectedStudentId(null)}
              className="text-xs"
            >
              Close
            </button>
          </div>

          <div className="mt-4 space-y-5">
            {activeInternshipGroups.map((internGroup) => (
              <div
                key={internGroup.internshipNumber}
                className="rounded-xl border border-slate-200 bg-slate-50/50 p-4"
              >
                <div className="mb-3 flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 pb-3">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="rounded-md bg-purple-700 px-2 py-0.5 text-xs font-bold text-white">
                        Internship {internGroup.internshipNumber}
                      </span>
                      <span className="text-sm font-bold text-slate-900">
                        {internGroup.companyName}
                      </span>
                    </div>
                    <p className="mt-1 text-xs text-slate-600">
                      Industry Mentor: <span className="font-semibold">{internGroup.industryMentorName}</span>
                    </p>
                  </div>
                  <div className="flex flex-wrap items-center gap-2 text-xs">
                    <span className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 font-medium text-slate-700">
                      {internGroup.entries.length} feedback
                    </span>
                    <span
                      className={`rounded-full border px-2.5 py-0.5 font-semibold ${
                        internGroup.pendingCount > 0
                          ? "border-amber-200 bg-amber-50 text-amber-700"
                          : "border-emerald-200 bg-emerald-50 text-emerald-700"
                      }`}
                    >
                      {internGroup.pendingCount > 0
                        ? `${internGroup.pendingCount} Pending`
                        : "All Acknowledged"}
                    </span>
                  </div>
                </div>

                <div className="space-y-3">
                  {internGroup.entries.map((entry, idx) => (
              <article
                key={entry.id}
                className={`rounded-xl border p-4 text-xs ${
                  entry.acknowledged
                    ? "border-emerald-200 bg-emerald-50/40"
                    : "border-amber-200 bg-amber-50/30"
                }`}
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2">
                    {idx === 0 && (
                      <span className="rounded bg-purple-100 px-1.5 py-0.5 text-[10px] font-semibold text-purple-800">
                        Latest
                      </span>
                    )}
                    <span className="font-semibold text-slate-900">
                      By {entry.industryMentorName}
                    </span>
                    {entry.rating !== null && (
                      <span className="font-semibold text-purple-700">
                        · Rating: {entry.rating}/5
                      </span>
                    )}
                    <span className="text-slate-500">
                      · Submitted: {new Date(entry.createdAt).toLocaleString()}
                    </span>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    {entry.acknowledged ? (
                      <span className="rounded-full border border-emerald-300 bg-emerald-100 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-800">
                        Acknowledged
                        {entry.acknowledgedAt
                          ? ` · ${new Date(entry.acknowledgedAt).toLocaleString()}`
                          : ""}
                      </span>
                    ) : (
                      <>
                        <span className="rounded-full border border-amber-200 bg-amber-50 px-2.5 py-0.5 text-[11px] font-semibold text-amber-700">
                          Pending
                        </span>
                        <button
                          type="button"
                          disabled={ackingId === entry.id}
                          onClick={() => void acknowledge(entry.id)}
                          className="inline-flex items-center gap-1.5 rounded-lg bg-slate-900 px-3 py-1 text-[11px] font-semibold text-white hover:bg-slate-800 disabled:opacity-50"
                        >
                          {ackingId === entry.id ? (
                            <LoadingSpinner label="Acknowledging…" />
                          ) : (
                            "Acknowledge"
                          )}
                        </button>
                      </>
                    )}
                    <button
                      type="button"
                      data-button-variant="outline"
                      onClick={() =>
                        setReplyOpenId(replyOpenId === entry.id ? null : entry.id)
                      }
                      className="!px-2.5 !py-1 text-[11px]"
                    >
                      {replyOpenId === entry.id ? "Cancel Reply" : "Reply"}
                    </button>
                  </div>
                </div>

                <p className="mt-2 whitespace-pre-wrap text-sm text-slate-800">{entry.feedbackText}</p>

                <FeedbackAcknowledgementSummary acknowledgements={entry.acknowledgements} />

                {(entry.strengths || entry.areasForImprovement) && (
                  <div className="mt-2 grid gap-2 sm:grid-cols-2">
                    {entry.strengths && (
                      <div className="rounded-lg border border-slate-200 bg-white p-2.5">
                        <span className="font-semibold text-emerald-700">Strengths:</span>{" "}
                        {entry.strengths}
                      </div>
                    )}
                    {entry.areasForImprovement && (
                      <div className="rounded-lg border border-slate-200 bg-white p-2.5">
                        <span className="font-semibold text-amber-700">Areas for Improvement:</span>{" "}
                        {entry.areasForImprovement}
                      </div>
                    )}
                  </div>
                )}

                {replyOpenId === entry.id && (
                  <div className="mt-3 rounded-lg border border-slate-200 bg-white p-3">
                    <textarea
                      rows={2}
                      maxLength={2000}
                      value={replyTextById[entry.id] ?? ""}
                      onChange={(e) =>
                        setReplyTextById((prev) => ({
                          ...prev,
                          [entry.id]: e.target.value,
                        }))
                      }
                      placeholder="Write an optional reply to the Industry Mentor..."
                      className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900"
                    />
                    <div className="mt-2 flex justify-end gap-2">
                      <button
                        type="button"
                        disabled={
                          replyingId === entry.id ||
                          !(replyTextById[entry.id] ?? "").trim()
                        }
                        onClick={() => void sendReply(entry.id)}
                        className="rounded-lg bg-blue-700 px-3 py-1 text-[11px] font-semibold text-white hover:bg-blue-800 disabled:opacity-50"
                      >
                        {replyingId === entry.id ? "Sending…" : "Send Reply"}
                      </button>
                    </div>
                  </div>
                )}

                {entry.replies && entry.replies.length > 0 && (
                  <div className="mt-3 space-y-2 border-t border-slate-200/70 pt-2.5">
                    <div className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">
                      Replies ({entry.replies.length})
                    </div>
                    {entry.replies.map((rep) => (
                      <div
                        key={rep.id}
                        className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs"
                      >
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <span className="font-semibold text-slate-900">
                            {rep.repliedByName}{" "}
                            <span className="font-normal text-slate-500">
                              ({rep.repliedByRole === "ADMIN" ? "III Cell Incharge" : "Faculty Mentor"})
                            </span>
                          </span>
                          <span className="text-[11px] text-slate-500">
                            {new Date(rep.repliedAt).toLocaleString()}
                          </span>
                        </div>
                        <p className="mt-1 whitespace-pre-wrap text-slate-700">{rep.replyText}</p>
                      </div>
                    ))}
                  </div>
                )}
              </article>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
