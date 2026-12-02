"use client";

import { useEffect, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { api } from "@/lib/api";
import { IndustryMentorTask } from "@/lib/industry-mentor-accounts";

export default function StudentAssignedTasksPage() {
  const [tasks, setTasks] = useState<IndustryMentorTask[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    api
      .get<IndustryMentorTask[]>("/student/assigned-tasks")
      .then((res) => {
        if (active) setTasks(res.data);
      })
      .catch(() => {
        if (active) setError("Unable to load your assigned tasks.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <ProtectedRoute role="STUDENT">
      <AppFrame>
        <main className="mx-auto max-w-6xl px-5 py-8 sm:px-8">
          <div>
            <p className="text-sm font-semibold text-blue-700">Internship Tasks</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-950 dark:text-slate-100">
              Assigned Tasks
            </h1>
            <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
              View tasks assigned to you by your Industry Mentor, along with dates and completion status.
            </p>
          </div>

          {error && (
            <div role="alert" className="mt-5 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
              {error}
            </div>
          )}

          <section className="mt-6 rounded-2xl border border-slate-200 bg-white p-6">
            {loading ? (
              <p className="text-sm text-slate-500">Loading assigned tasks…</p>
            ) : tasks.length === 0 ? (
              <p className="text-sm text-slate-500">
                No tasks have been assigned by your Industry Mentor yet.
              </p>
            ) : (
              <div className="space-y-4">
                {tasks.map((task, idx) => {
                  const isDone = task.status === "COMPLETED";
                  return (
                    <article
                      key={task.id}
                      className={`rounded-xl border p-5 ${
                        isDone
                          ? "border-emerald-300 bg-emerald-50/60"
                          : "border-slate-200 bg-slate-50/50"
                      }`}
                    >
                      <div className="flex flex-wrap items-start justify-between gap-3">
                        <div>
                          <div className="flex flex-wrap items-center gap-2">
                            <span
                              className={`rounded-md px-2.5 py-0.5 text-xs font-bold ${
                                isDone
                                  ? "bg-emerald-200 text-emerald-900"
                                  : "bg-blue-100 text-blue-800"
                              }`}
                            >
                              Task {idx + 1}
                            </span>
                            <span className="text-xs text-slate-500">
                              Assigned by <strong>{task.industryMentorName}</strong>
                              {task.companyName ? ` (${task.companyName})` : ""}
                            </span>
                          </div>
                          <h2 className="mt-2 text-base font-bold text-slate-900">{task.title}</h2>
                          {task.description && (
                            <p className="mt-1 text-sm text-slate-700">{task.description}</p>
                          )}
                        </div>
                        <span
                          className={`rounded-full border px-3 py-1 text-xs font-semibold ${
                            isDone
                              ? "border-emerald-300 bg-emerald-100 text-emerald-800"
                              : "border-amber-200 bg-amber-50 text-amber-700"
                          }`}
                        >
                          {isDone ? "Done" : "Not Done"}
                        </span>
                      </div>

                      <dl className="mt-4 grid gap-3 border-t border-slate-200/70 pt-3 text-xs sm:grid-cols-3">
                        <div>
                          <dt className="font-medium text-slate-500">Assigned Date</dt>
                          <dd className="mt-0.5 font-semibold text-slate-900">
                            {new Date(task.createdAt).toLocaleDateString()}
                          </dd>
                        </div>
                        <div>
                          <dt className="font-medium text-slate-500">End Date</dt>
                          <dd className="mt-0.5 font-semibold text-slate-900">{task.dueDate || "—"}</dd>
                        </div>
                        <div>
                          <dt className="font-medium text-slate-500">Industry Mentor Feedback</dt>
                          <dd className="mt-0.5 text-slate-800">{task.progressNotes || "—"}</dd>
                        </div>
                      </dl>
                    </article>
                  );
                })}
              </div>
            )}
          </section>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
