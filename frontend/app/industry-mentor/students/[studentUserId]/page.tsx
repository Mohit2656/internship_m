"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { api } from "@/lib/api";
import {
  IndustryMentorStudentRow,
  IndustryMentorTask,
} from "@/lib/industry-mentor-accounts";

export default function IndustryMentorStudentTaskManagementPage() {
  const params = useParams<{ studentUserId: string }>();
  const studentUserId = Number(params?.studentUserId);

  const [student, setStudent] = useState<IndustryMentorStudentRow | null>(null);
  const [tasks, setTasks] = useState<IndustryMentorTask[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [savingTaskId, setSavingTaskId] = useState<number | null>(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const [taskForm, setTaskForm] = useState({
    title: "",
    description: "",
    dueDate: "",
    priority: "MEDIUM" as "LOW" | "MEDIUM" | "HIGH",
  });

  const [taskEdits, setTaskEdits] = useState<
    Record<number, { done: boolean; feedback: string }>
  >({});

  const [editingTaskId, setEditingTaskId] = useState<number | null>(null);
  const [editTaskForm, setEditTaskForm] = useState({
    title: "",
    description: "",
    dueDate: "",
    priority: "MEDIUM" as "LOW" | "MEDIUM" | "HIGH",
  });

  const load = useCallback(async () => {
    if (!Number.isFinite(studentUserId) || studentUserId <= 0) {
      setError("Invalid student identifier.");
      setLoading(false);
      return;
    }
    try {
      const [studentsRes, tasksRes] = await Promise.all([
        api.get<IndustryMentorStudentRow[]>("/industry-mentor/students"),
        api.get<IndustryMentorTask[]>("/industry-mentor/tasks", {
          params: { studentUserId },
        }),
      ]);
      const match = studentsRes.data.find((s) => s.userId === studentUserId) ?? null;
      if (!match) {
        setError("Student is not assigned to your Industry Mentor account.");
      }
      setStudent(match);
      setTasks(tasksRes.data);
      const nextEdits: Record<number, { done: boolean; feedback: string }> = {};
      for (const t of tasksRes.data) {
        nextEdits[t.id] = {
          done: t.status === "COMPLETED",
          feedback: t.progressNotes ?? "",
        };
      }
      setTaskEdits(nextEdits);
    } catch {
      setError("Unable to load student task management workspace.");
    } finally {
      setLoading(false);
    }
  }, [studentUserId]);

  useEffect(() => {
    void load();
  }, [load]);

  const orderedTasks = useMemo(
    () => [...tasks].sort((a, b) => new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()),
    [tasks]
  );

  const nextTaskNumber = orderedTasks.length + 1;

  async function assignTask(event: FormEvent) {
    event.preventDefault();
    if (!student) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      await api.post(`/industry-mentor/students/${student.userId}/tasks`, {
        title: taskForm.title.trim(),
        description: taskForm.description.trim() || undefined,
        dueDate: taskForm.dueDate || undefined,
        priority: taskForm.priority,
      });
      setTaskForm({ title: "", description: "", dueDate: "", priority: "MEDIUM" });
      setNotice(`Task ${nextTaskNumber} assigned to ${student.name || student.email}.`);
      await load();
    } catch {
      setError("Could not assign task. Please check your input.");
    } finally {
      setSaving(false);
    }
  }

  async function saveTaskEdit(event: FormEvent, taskId: number, taskNumber: number) {
    event.preventDefault();
    setSavingTaskId(taskId);
    setError("");
    setNotice("");
    try {
      await api.put(`/industry-mentor/tasks/${taskId}`, {
        title: editTaskForm.title.trim(),
        description: editTaskForm.description.trim() || undefined,
        dueDate: editTaskForm.dueDate || undefined,
        priority: editTaskForm.priority,
      });
      setEditingTaskId(null);
      setNotice(`Task ${taskNumber} updated.`);
      await load();
    } catch {
      setError(`Could not edit Task ${taskNumber}.`);
    } finally {
      setSavingTaskId(null);
    }
  }

  async function saveTaskFeedback(taskId: number, taskNumber: number) {
    const edit = taskEdits[taskId];
    if (!edit) return;
    setSavingTaskId(taskId);
    setError("");
    setNotice("");
    try {
      await api.patch(`/industry-mentor/tasks/${taskId}`, {
        status: edit.done ? "COMPLETED" : "ASSIGNED",
        progressNotes: edit.feedback.trim() || undefined,
      });
      setNotice(`Task ${taskNumber} updated (${edit.done ? "Done" : "Not Done"}).`);
      await load();
    } catch {
      setError(`Could not update Task ${taskNumber}.`);
    } finally {
      setSavingTaskId(null);
    }
  }

  return (
    <ProtectedRoute role="INDUSTRY_MENTOR">
      <AppFrame>
        <main className="mx-auto max-w-6xl px-5 py-8 sm:px-8 transition-opacity duration-200">
          <Link
            href="/industry-mentor/assigned-students"
            className="text-sm font-semibold text-blue-700 hover:underline"
          >
            ← Back to Assigned Students
          </Link>

          {loading ? (
            <p className="mt-6 text-sm text-slate-500">Loading task management…</p>
          ) : (
            <>
              {error && (
                <div role="alert" className="mt-5 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
                  {error}
                </div>
              )}
              {notice && (
                <div role="status" className="mt-5 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
                  {notice}
                </div>
              )}

              {student && (
                <>
                  {/* Student Header */}
                  <section className="mt-4 rounded-2xl border border-slate-200 bg-white p-6">
                    <div className="flex flex-wrap items-start justify-between gap-4">
                      <div>
                        <p className="text-xs font-semibold uppercase tracking-wide text-blue-700">
                          Task Management
                        </p>
                        <h1 className="mt-1 text-2xl font-bold text-slate-950">
                          {student.name || student.email}
                        </h1>
                        <p className="mt-0.5 text-xs text-slate-500">
                          {student.uid ? `UID: ${student.uid} · ` : ""}
                          {student.email}
                        </p>
                      </div>
                      <div className="flex gap-3 text-center">
                        <div className="rounded-xl border border-slate-200 bg-slate-50 px-4 py-2">
                          <div className="text-[11px] font-medium text-slate-500">Total Tasks</div>
                          <div className="text-lg font-bold text-blue-700">{orderedTasks.length}</div>
                        </div>
                        <div className="rounded-xl border border-slate-200 bg-slate-50 px-4 py-2">
                          <div className="text-[11px] font-medium text-slate-500">Done</div>
                          <div className="text-lg font-bold text-emerald-700">
                            {orderedTasks.filter((t) => t.status === "COMPLETED").length}
                          </div>
                        </div>
                      </div>
                    </div>
                  </section>

                  {/* Sequential Task Sections: Task 1, Task 2, Task 3, ... */}
                  {orderedTasks.map((task, idx) => {
                    const taskNumber = idx + 1;
                    const isDone = task.status === "COMPLETED";
                    const edit = taskEdits[task.id] ?? {
                      done: isDone,
                      feedback: task.progressNotes ?? "",
                    };
                    return (
                      <section
                        key={task.id}
                        className={`mt-6 rounded-2xl border p-6 transition-colors ${
                          isDone
                            ? "border-emerald-300 bg-emerald-50/70"
                            : "border-slate-200 bg-white"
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
                                Task {taskNumber}
                              </span>
                              <span className="text-xs font-medium text-slate-600">
                                Priority: {task.priority}
                                {task.dueDate ? ` · Due: ${task.dueDate}` : ""}
                              </span>
                            </div>
                            <h2 className="mt-2 text-lg font-bold text-slate-900">{task.title}</h2>
                            {task.description && (
                              <p className="mt-1 text-sm text-slate-600">{task.description}</p>
                            )}
                          </div>
                          <div className="flex items-center gap-2">
                            {!isDone && (
                              <button
                                type="button"
                                data-button-variant="outline"
                                onClick={() => {
                                  if (editingTaskId === task.id) {
                                    setEditingTaskId(null);
                                  } else {
                                    setEditingTaskId(task.id);
                                    setEditTaskForm({
                                      title: task.title,
                                      description: task.description ?? "",
                                      dueDate: task.dueDate ?? "",
                                      priority: task.priority,
                                    });
                                  }
                                }}
                                className="!px-2.5 !py-1 text-xs"
                              >
                                {editingTaskId === task.id ? "Cancel Edit" : "Edit Task"}
                              </button>
                            )}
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
                        </div>

                        {!isDone && editingTaskId === task.id && (
                          <form
                            onSubmit={(e) => void saveTaskEdit(e, task.id, taskNumber)}
                            className="mt-4 grid gap-3 rounded-xl border border-blue-200 bg-blue-50/40 p-4 sm:grid-cols-2"
                          >
                            <label className="block sm:col-span-2">
                              <span className="mb-1 block text-xs font-semibold text-slate-700">Task Title</span>
                              <input
                                type="text"
                                required
                                maxLength={200}
                                value={editTaskForm.title}
                                onChange={(e) => setEditTaskForm((p) => ({ ...p, title: e.target.value }))}
                                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
                              />
                            </label>
                            <label className="block sm:col-span-2">
                              <span className="mb-1 block text-xs font-semibold text-slate-700">Description (Optional)</span>
                              <textarea
                                rows={2}
                                maxLength={2000}
                                value={editTaskForm.description}
                                onChange={(e) => setEditTaskForm((p) => ({ ...p, description: e.target.value }))}
                                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
                              />
                            </label>
                            <label className="block">
                              <span className="mb-1 block text-xs font-semibold text-slate-700">Due Date (Optional)</span>
                              <input
                                type="date"
                                value={editTaskForm.dueDate}
                                onChange={(e) => setEditTaskForm((p) => ({ ...p, dueDate: e.target.value }))}
                                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
                              />
                            </label>
                            <label className="block">
                              <span className="mb-1 block text-xs font-semibold text-slate-700">Priority</span>
                              <select
                                value={editTaskForm.priority}
                                onChange={(e) =>
                                  setEditTaskForm((p) => ({
                                    ...p,
                                    priority: e.target.value as "LOW" | "MEDIUM" | "HIGH",
                                  }))
                                }
                                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
                              >
                                <option value="LOW">Low</option>
                                <option value="MEDIUM">Medium</option>
                                <option value="HIGH">High</option>
                              </select>
                            </label>
                            <div className="sm:col-span-2 flex gap-2">
                              <button type="submit" disabled={savingTaskId === task.id} className="text-xs">
                                {savingTaskId === task.id ? "Saving…" : "Save Changes"}
                              </button>
                            </div>
                          </form>
                        )}

                        {/* Individual Task Feedback & Done / Not Done */}
                        <div
                          className={`mt-4 rounded-xl border p-4 ${
                            isDone
                              ? "border-emerald-200 bg-emerald-100/50"
                              : "border-slate-200 bg-slate-50/70"
                          }`}
                        >
                          <div className="flex flex-wrap items-center justify-between gap-3">
                            <span className="text-xs font-semibold text-slate-700">
                              Task {taskNumber} Status &amp; Feedback
                            </span>
                            <div className="inline-flex rounded-lg border border-slate-200 bg-white p-1">
                              <button
                                type="button"
                                disabled={isDone}
                                onClick={() =>
                                  setTaskEdits((prev) => ({
                                    ...prev,
                                    [task.id]: { ...edit, done: true },
                                  }))
                                }
                                className={`rounded-md px-3 py-1 text-xs font-semibold transition disabled:cursor-not-allowed ${
                                  edit.done
                                    ? "bg-emerald-600 text-white"
                                    : "text-slate-600 hover:bg-slate-100"
                                }`}
                              >
                                Done
                              </button>
                              <button
                                type="button"
                                disabled={isDone}
                                onClick={() =>
                                  setTaskEdits((prev) => ({
                                    ...prev,
                                    [task.id]: { ...edit, done: false },
                                  }))
                                }
                                className={`rounded-md px-3 py-1 text-xs font-semibold transition disabled:cursor-not-allowed disabled:opacity-50 ${
                                  !edit.done
                                    ? "bg-amber-500 text-white"
                                    : "text-slate-600 hover:bg-slate-100"
                                }`}
                              >
                                Not Done
                              </button>
                            </div>
                          </div>

                          <textarea
                            rows={2}
                            maxLength={1000}
                            disabled={isDone}
                            value={edit.feedback}
                            onChange={(e) =>
                              setTaskEdits((prev) => ({
                                ...prev,
                                [task.id]: { ...edit, feedback: e.target.value },
                              }))
                            }
                            placeholder={
                              isDone
                                ? "No written feedback provided."
                                : `Optional written feedback for Task ${taskNumber}...`
                            }
                            className="mt-3 w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900 disabled:cursor-not-allowed disabled:bg-emerald-50/80 disabled:text-slate-700"
                          />

                          <div className="mt-3 flex items-center justify-between gap-2">
                            <span className="text-[11px] font-medium text-emerald-800">
                              {isDone
                                ? "Completed & Locked — No further changes allowed"
                                : "Visible to Faculty Mentor & III Cell Incharge"}
                            </span>
                            {!isDone && (
                              <button
                                type="button"
                                disabled={savingTaskId === task.id}
                                onClick={() => void saveTaskFeedback(task.id, taskNumber)}
                                className="text-xs"
                              >
                                {savingTaskId === task.id ? "Saving…" : `Save Task ${taskNumber}`}
                              </button>
                            )}
                          </div>
                        </div>
                      </section>
                    );
                  })}

                  {/* Assign Next Task Form (Task 1 initially, then Task 2, Task 3, ...) */}
                  <section className="mt-6 rounded-2xl border border-blue-200 bg-blue-50/40 p-6">
                    <h2 className="text-lg font-bold text-slate-950">
                      Assign Task {nextTaskNumber}
                    </h2>
                    <p className="mt-1 text-xs text-slate-600">
                      Assigning this task will create a dedicated Task {nextTaskNumber} section above with its own status and optional feedback.
                    </p>
                    <form onSubmit={assignTask} className="mt-4 grid gap-4 sm:grid-cols-2">
                      <label className="block sm:col-span-2">
                        <span className="mb-1 block text-xs font-semibold text-slate-700">Task Title</span>
                        <input
                          type="text"
                          required
                          maxLength={200}
                          value={taskForm.title}
                          onChange={(e) => setTaskForm((p) => ({ ...p, title: e.target.value }))}
                          placeholder={`Enter title for Task ${nextTaskNumber}`}
                          className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                        />
                      </label>
                      <label className="block sm:col-span-2">
                        <span className="mb-1 block text-xs font-semibold text-slate-700">Description (Optional)</span>
                        <textarea
                          rows={3}
                          maxLength={2000}
                          value={taskForm.description}
                          onChange={(e) => setTaskForm((p) => ({ ...p, description: e.target.value }))}
                          placeholder="Task expectations, deliverables, or references"
                          className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                        />
                      </label>
                      <label className="block">
                        <span className="mb-1 block text-xs font-semibold text-slate-700">Due Date (Optional)</span>
                        <input
                          type="date"
                          value={taskForm.dueDate}
                          onChange={(e) => setTaskForm((p) => ({ ...p, dueDate: e.target.value }))}
                          className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                        />
                      </label>
                      <label className="block">
                        <span className="mb-1 block text-xs font-semibold text-slate-700">Priority</span>
                        <select
                          value={taskForm.priority}
                          onChange={(e) =>
                            setTaskForm((p) => ({ ...p, priority: e.target.value as "LOW" | "MEDIUM" | "HIGH" }))
                          }
                          className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                        >
                          <option value="LOW">Low</option>
                          <option value="MEDIUM">Medium</option>
                          <option value="HIGH">High</option>
                        </select>
                      </label>
                      <div className="sm:col-span-2">
                        <button type="submit" disabled={saving}>
                          {saving ? "Assigning…" : `Assign Task ${nextTaskNumber}`}
                        </button>
                      </div>
                    </form>
                  </section>
                </>
              )}
            </>
          )}
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
