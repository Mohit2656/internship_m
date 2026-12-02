"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { api } from "@/lib/api";
import { IndustryMentorTask } from "@/lib/industry-mentor-accounts";

export default function IndustryMentorWeeklyProgressPage() {
  const [tasks, setTasks] = useState<IndustryMentorTask[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    api
      .get<IndustryMentorTask[]>("/industry-mentor/tasks")
      .then((res) => {
        if (active) setTasks(res.data);
      })
      .catch(() => {
        if (active) setError("Unable to load weekly task progress.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <ProtectedRoute role="INDUSTRY_MENTOR">
      <AppFrame>
        <main className="mx-auto max-w-7xl px-5 py-8 sm:px-8 transition-opacity duration-200">
          <div>
            <p className="text-sm font-semibold text-blue-700">Industry Mentor</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-950 dark:text-slate-100">
              Weekly Progress
            </h1>
            <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
              Overview of all assigned student tasks, completion status, and task feedback.
            </p>
          </div>

          {error && (
            <div role="alert" className="mt-5 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
              {error}
            </div>
          )}

          <section className="mt-6 rounded-2xl border border-slate-200 bg-white p-6">
            {loading ? (
              <p className="text-sm text-slate-500">Loading task progress…</p>
            ) : tasks.length === 0 ? (
              <p className="text-sm text-slate-500">No tasks assigned yet.</p>
            ) : (
              <div className="overflow-x-auto rounded-xl border border-slate-200">
                <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
                  <thead className="bg-blue-50/70 text-[11px] font-semibold uppercase tracking-wide text-slate-700">
                    <tr>
                      <th className="px-4 py-3">Student</th>
                      <th className="px-4 py-3">Task</th>
                      <th className="px-4 py-3">Priority</th>
                      <th className="px-4 py-3">Status</th>
                      <th className="px-4 py-3">Feedback</th>
                      <th className="px-4 py-3 text-right">Manage</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 bg-white">
                    {tasks.map((task) => (
                      <tr key={task.id}>
                        <td className="px-4 py-3">
                          <div className="font-semibold text-slate-900">{task.studentName}</div>
                          <div className="text-[11px] text-slate-500">{task.studentUid || task.studentEmail}</div>
                        </td>
                        <td className="px-4 py-3">
                          <div className="font-semibold text-slate-900">{task.title}</div>
                          {task.description && (
                            <div className="mt-0.5 text-[11px] text-slate-500">{task.description}</div>
                          )}
                        </td>
                        <td className="px-4 py-3 font-medium text-slate-700">{task.priority}</td>
                        <td className="px-4 py-3">
                          <span
                            className={`rounded-full border px-2.5 py-0.5 text-[10px] font-semibold ${
                              task.status === "COMPLETED"
                                ? "border-emerald-200 bg-emerald-50 text-emerald-700"
                                : "border-amber-200 bg-amber-50 text-amber-700"
                            }`}
                          >
                            {task.status === "COMPLETED" ? "Done" : "Not Done"}
                          </span>
                        </td>
                        <td className="max-w-xs px-4 py-3 text-slate-600">{task.progressNotes || "—"}</td>
                        <td className="px-4 py-3 text-right whitespace-nowrap">
                          <Link
                            href={`/industry-mentor/students/${task.studentUserId}`}
                            className="font-semibold text-blue-700 hover:underline"
                          >
                            Open →
                          </Link>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
