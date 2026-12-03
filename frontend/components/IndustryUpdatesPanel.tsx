"use client";

import { useCallback, useEffect, useState } from "react";
import { api } from "@/lib/api";
import { IndustryMentorFeedback, IndustryMentorTask } from "@/lib/industry-mentor-accounts";

function statusBadge(status: IndustryMentorTask["status"]) {
  if (status === "COMPLETED") return "bg-emerald-50 text-emerald-700 border-emerald-200";
  if (status === "IN_PROGRESS") return "bg-blue-50 text-blue-700 border-blue-200";
  return "bg-amber-50 text-amber-700 border-amber-200";
}

export function IndustryUpdatesPanel({
  role,
  sessionId,
}: {
  role: "MENTOR" | "ADMIN";
  sessionId?: number | null;
}) {
  const [tab, setTab] = useState<"tasks" | "feedback">("tasks");
  const [tasks, setTasks] = useState<IndustryMentorTask[]>([]);
  const [feedback, setFeedback] = useState<IndustryMentorFeedback[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const prefix = role === "ADMIN" ? "/admin/industry-updates" : "/mentor/industry-updates";

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = role === "ADMIN" && sessionId ? { academicSessionId: sessionId } : undefined;
      const [tasksRes, feedbackRes] = await Promise.all([
        api.get<IndustryMentorTask[]>(`${prefix}/tasks`, { params }),
        api.get<IndustryMentorFeedback[]>(`${prefix}/feedback`, { params }),
      ]);
      setTasks(tasksRes.data);
      setFeedback(feedbackRes.data);
    } catch {
      setError("Could not load industry mentor tasks and feedback.");
    } finally {
      setLoading(false);
    }
  }, [prefix, role, sessionId]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <section className="mt-8 rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold text-slate-900 dark:text-slate-100">
            Industry Mentor Tasks &amp; Feedback
          </h2>
          <p className="mt-0.5 text-xs text-slate-600 dark:text-slate-400">
            {role === "ADMIN"
              ? "View all tasks assigned and feedback submitted by Industry Mentors in the selected academic session."
              : "View tasks assigned and feedback submitted by Industry Mentors for your assigned students."}
          </p>
        </div>
        <div
          className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-slate-100 p-1 dark:border-slate-700 dark:bg-slate-800"
          role="tablist"
          aria-label="Industry mentor updates"
        >
          <button
            type="button"
            role="tab"
            aria-selected={tab === "tasks"}
            onClick={() => setTab("tasks")}
            className={`segmented-tab rounded-md px-3 py-1 text-xs font-medium transition ${
              tab === "tasks"
                ? "bg-white text-blue-700 font-semibold shadow-xs"
                : "text-slate-600 hover:text-slate-900"
            }`}
          >
            Tasks ({tasks.length})
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === "feedback"}
            onClick={() => setTab("feedback")}
            className={`segmented-tab rounded-md px-3 py-1 text-xs font-medium transition ${
              tab === "feedback"
                ? "bg-white text-blue-700 font-semibold shadow-xs"
                : "text-slate-600 hover:text-slate-900"
            }`}
          >
            Feedback ({feedback.length})
          </button>
        </div>
      </div>

      {error && (
        <p role="alert" className="mt-4 rounded-lg bg-rose-50 px-3.5 py-2 text-xs text-rose-700">
          {error}
        </p>
      )}

      {loading ? (
        <p className="mt-5 text-sm text-slate-500">Loading industry mentor updates…</p>
      ) : tab === "tasks" ? (
        tasks.length === 0 ? (
          <p className="mt-5 text-sm text-slate-500">No tasks assigned by industry mentors yet.</p>
        ) : (
          <div className="mt-4 overflow-x-auto rounded-xl border border-slate-200">
            <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
              <thead className="bg-slate-50 text-[11px] font-semibold uppercase tracking-wide text-slate-600">
                <tr>
                  <th className="px-3 py-2.5">Student</th>
                  <th className="px-3 py-2.5">Industry Mentor</th>
                  <th className="px-3 py-2.5">Task</th>
                  <th className="px-3 py-2.5">Due Date</th>
                  <th className="px-3 py-2.5">Priority</th>
                  <th className="px-3 py-2.5">Status &amp; Progress</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 bg-white">
                {tasks.map((task) => (
                  <tr key={task.id}>
                    <td className="px-3 py-2.5">
                      <div className="font-semibold text-slate-900">{task.studentName}</div>
                      <div className="text-[11px] text-slate-500">{task.studentUid || task.studentEmail}</div>
                    </td>
                    <td className="px-3 py-2.5">
                      <div className="font-medium text-slate-800">{task.industryMentorName}</div>
                      <div className="text-[11px] text-slate-500">
                        {task.companyName || task.industryMentorEmail}
                      </div>
                    </td>
                    <td className="max-w-sm px-3 py-2.5">
                      <div className="font-semibold text-slate-900">{task.title}</div>
                      {task.description && (
                        <div className="mt-0.5 text-[11px] text-slate-600">{task.description}</div>
                      )}
                    </td>
                    <td className="px-3 py-2.5 whitespace-nowrap text-slate-700">
                      {task.dueDate || "—"}
                    </td>
                    <td className="px-3 py-2.5 whitespace-nowrap font-medium text-slate-700">
                      {task.priority}
                    </td>
                    <td className="px-3 py-2.5">
                      <span
                        className={`inline-block rounded-full border px-2 py-0.5 text-[10px] font-semibold ${statusBadge(
                          task.status
                        )}`}
                      >
                        {task.status.replace("_", " ")}
                      </span>
                      {task.progressNotes && (
                        <div className="mt-1 text-[11px] text-slate-600">{task.progressNotes}</div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )
      ) : feedback.length === 0 ? (
        <p className="mt-5 text-sm text-slate-500">No feedback submitted by industry mentors yet.</p>
      ) : (
        <div className="mt-4 space-y-3">
          {feedback.map((item) => (
            <article key={item.id} className="rounded-xl border border-slate-200 bg-slate-50/60 p-4 text-xs">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <span className="font-semibold text-slate-900">{item.studentName}</span>
                  {item.studentUid && <span className="ml-1.5 text-slate-500">({item.studentUid})</span>}
                  <span className="mx-2 text-slate-400">·</span>
                  <span className="text-slate-700">
                    By <strong>{item.industryMentorName}</strong>
                    {item.companyName ? ` (${item.companyName})` : ""}
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  {item.rating !== null && (
                    <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700">
                      Rating: {item.rating}/5
                    </span>
                  )}
                  <span className="text-[11px] text-slate-500">
                    {new Date(item.createdAt).toLocaleString()}
                  </span>
                </div>
              </div>
              <p className="mt-2 whitespace-pre-wrap text-slate-800">{item.feedbackText}</p>
              {(item.strengths || item.areasForImprovement) && (
                <div className="mt-2 grid gap-2 sm:grid-cols-2">
                  {item.strengths && (
                    <div className="rounded-lg bg-white p-2.5 border border-slate-200">
                      <span className="font-semibold text-emerald-700">Strengths:</span>{" "}
                      <span className="text-slate-700">{item.strengths}</span>
                    </div>
                  )}
                  {item.areasForImprovement && (
                    <div className="rounded-lg bg-white p-2.5 border border-slate-200">
                      <span className="font-semibold text-amber-700">Areas for Improvement:</span>{" "}
                      <span className="text-slate-700">{item.areasForImprovement}</span>
                    </div>
                  )}
                </div>
              )}
            </article>
          ))}
        </div>
      )}
    </section>
  );
}
