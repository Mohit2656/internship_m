"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { api } from "@/lib/api";
import { IndustryMentorTask } from "@/lib/industry-mentor-accounts";

type StudentTaskGroup = {
  studentUserId: number;
  studentName: string;
  studentUid: string | null;
  studentEmail: string;
  industryMentorName: string;
  companyName: string | null;
  tasks: IndustryMentorTask[];
};

export function AssignedTasksDirectory({
  role,
  sessionId,
}: {
  role: "MENTOR" | "ADMIN";
  sessionId?: number | null;
}) {
  const [tasks, setTasks] = useState<IndustryMentorTask[]>([]);
  const [selectedStudentId, setSelectedStudentId] = useState<number | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const endpoint =
    role === "ADMIN" ? "/admin/industry-updates/tasks" : "/mentor/industry-updates/tasks";

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = role === "ADMIN" && sessionId ? { academicSessionId: sessionId } : undefined;
      const { data } = await api.get<IndustryMentorTask[]>(endpoint, { params });
      setTasks(data);
    } catch {
      setError("Unable to load assigned tasks.");
    } finally {
      setLoading(false);
    }
  }, [endpoint, role, sessionId]);

  useEffect(() => {
    void load();
  }, [load]);

  // Only students who have at least one task assigned by their Industry Mentor
  const studentGroups = useMemo<StudentTaskGroup[]>(() => {
    const map = new Map<number, StudentTaskGroup>();
    const sorted = [...tasks].sort(
      (a, b) => new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()
    );
    for (const t of sorted) {
      let group = map.get(t.studentUserId);
      if (!group) {
        group = {
          studentUserId: t.studentUserId,
          studentName: t.studentName,
          studentUid: t.studentUid,
          studentEmail: t.studentEmail,
          industryMentorName: t.industryMentorName,
          companyName: t.companyName,
          tasks: [],
        };
        map.set(t.studentUserId, group);
      }
      group.tasks.push(t);
    }
    return Array.from(map.values()).sort((a, b) => a.studentName.localeCompare(b.studentName));
  }, [tasks]);

  const activeGroup =
    studentGroups.find((g) => g.studentUserId === selectedStudentId) ?? null;

  return (
    <div className="space-y-6">
      <section className="rounded-2xl border border-slate-200 bg-white p-6">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-lg font-bold text-slate-950">
              Students with Assigned Tasks ({studentGroups.length})
            </h2>
            <p className="mt-0.5 text-xs text-slate-500">
              Only students who have been assigned at least one task by their Industry Mentor are listed. Click a student&apos;s name to view their tasks.
            </p>
          </div>
        </div>

        {error && (
          <p role="alert" className="mt-4 rounded-lg bg-rose-50 px-3.5 py-2 text-xs text-rose-700">
            {error}
          </p>
        )}

        {loading ? (
          <p className="mt-5 text-sm text-slate-500">Loading assigned tasks…</p>
        ) : studentGroups.length === 0 ? (
          <p className="mt-5 text-sm text-slate-500">
            No students currently have tasks assigned by an Industry Mentor.
          </p>
        ) : (
          <div className="mt-4 overflow-x-auto rounded-xl border border-slate-200">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-blue-50/70 text-xs font-semibold text-slate-700">
                <tr>
                  <th className="px-4 py-3">Sr. No.</th>
                  <th className="px-4 py-3">Student Name</th>
                  <th className="px-4 py-3">Industry Mentor</th>
                  <th className="px-4 py-3">Total Tasks</th>
                  <th className="px-4 py-3">Completed</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 bg-white">
                {studentGroups.map((group, idx) => {
                  const doneCount = group.tasks.filter((t) => t.status === "COMPLETED").length;
                  const selected = group.studentUserId === selectedStudentId;
                  return (
                    <tr
                      key={group.studentUserId}
                      className={selected ? "bg-blue-50/60" : "hover:bg-slate-50/80"}
                    >
                      <td className="px-4 py-3 text-slate-600">{idx + 1}</td>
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
                        <div className="text-xs text-slate-500">
                          {group.studentUid || group.studentEmail}
                        </div>
                      </td>
                      <td className="px-4 py-3 text-slate-700">
                        <div>{group.industryMentorName}</div>
                        {group.companyName && (
                          <div className="text-xs text-slate-500">{group.companyName}</div>
                        )}
                      </td>
                      <td className="px-4 py-3 font-semibold text-slate-900">
                        {group.tasks.length}
                      </td>
                      <td className="px-4 py-3 font-semibold text-emerald-700">
                        {doneCount} / {group.tasks.length}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {activeGroup && (
        <section className="rounded-2xl border border-blue-200 bg-white p-6">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="text-xs font-semibold uppercase tracking-wide text-blue-700">
                View-Only Task Details
              </p>
              <h3 className="mt-1 text-xl font-bold text-slate-950">
                {activeGroup.studentName}
                {activeGroup.studentUid ? ` (${activeGroup.studentUid})` : ""}
              </h3>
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

          <div className="mt-4 overflow-x-auto rounded-xl border border-slate-200">
            <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
              <thead className="bg-slate-50 text-[11px] font-semibold uppercase tracking-wide text-slate-600">
                <tr>
                  <th className="px-4 py-3">Task #</th>
                  <th className="px-4 py-3">Task Description</th>
                  <th className="px-4 py-3">Assigned Date</th>
                  <th className="px-4 py-3">End Date</th>
                  <th className="px-4 py-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 bg-white">
                {activeGroup.tasks.map((task, idx) => {
                  const isDone = task.status === "COMPLETED";
                  return (
                    <tr key={task.id} className={isDone ? "bg-emerald-50/40" : ""}>
                      <td className="px-4 py-3 font-bold text-slate-900 whitespace-nowrap">
                        Task {idx + 1}
                      </td>
                      <td className="px-4 py-3">
                        <div className="font-semibold text-slate-900">{task.title}</div>
                        {task.description && (
                          <div className="mt-0.5 text-slate-600">{task.description}</div>
                        )}
                        {task.progressNotes && (
                          <div className="mt-1 text-[11px] italic text-slate-500">
                            Feedback: {task.progressNotes}
                          </div>
                        )}
                      </td>
                      <td className="px-4 py-3 whitespace-nowrap text-slate-700">
                        {new Date(task.createdAt).toLocaleDateString()}
                      </td>
                      <td className="px-4 py-3 whitespace-nowrap text-slate-700">
                        {task.dueDate || "—"}
                      </td>
                      <td className="px-4 py-3 whitespace-nowrap">
                        <span
                          className={`rounded-full border px-2.5 py-0.5 text-[11px] font-semibold ${
                            isDone
                              ? "border-emerald-300 bg-emerald-100 text-emerald-800"
                              : "border-amber-200 bg-amber-50 text-amber-700"
                          }`}
                        >
                          {isDone ? "Done" : "Not Done"}
                        </span>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </section>
      )}
    </div>
  );
}
