"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { IndustryMentorStudentsTable } from "@/components/IndustryMentorStudentsTable";
import { api } from "@/lib/api";
import {
  IndustryMentorAccount,
  IndustryMentorFeedback,
  IndustryMentorStudentRow,
  IndustryMentorTask,
} from "@/lib/industry-mentor-accounts";

export default function IndustryMentorDashboardPage() {
  const [profile, setProfile] = useState<IndustryMentorAccount | null>(null);
  const [students, setStudents] = useState<IndustryMentorStudentRow[]>([]);
  const [tasks, setTasks] = useState<IndustryMentorTask[]>([]);
  const [feedback, setFeedback] = useState<IndustryMentorFeedback[]>([]);
  const [loading, setLoading] = useState(true);
  const [savingFeedback, setSavingFeedback] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const [selectedStudentId, setSelectedStudentId] = useState<string>("");
  const [feedbackForm, setFeedbackForm] = useState({
    rating: "5",
    feedbackText: "",
    strengths: "",
    areasForImprovement: "",
  });

  const loadAll = useCallback(async () => {
    try {
      const [profileRes, studentsRes, tasksRes, feedbackRes] = await Promise.all([
        api.get<IndustryMentorAccount>("/industry-mentor/dashboard"),
        api.get<IndustryMentorStudentRow[]>("/industry-mentor/students"),
        api.get<IndustryMentorTask[]>("/industry-mentor/tasks"),
        api.get<IndustryMentorFeedback[]>("/industry-mentor/feedback"),
      ]);
      setProfile(profileRes.data);
      setStudents(studentsRes.data);
      setTasks(tasksRes.data);
      setFeedback(feedbackRes.data);
      if (studentsRes.data.length > 0) {
        setSelectedStudentId((prev) => prev || String(studentsRes.data[0].userId));
      }
    } catch {
      setError("Unable to load your industry mentor workspace.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  async function submitFeedback(event: FormEvent) {
    event.preventDefault();
    if (!selectedStudentId) return;
    setSavingFeedback(true);
    setError("");
    setNotice("");
    try {
      await api.post(`/industry-mentor/students/${selectedStudentId}/feedback`, {
        rating: feedbackForm.rating ? Number(feedbackForm.rating) : undefined,
        feedbackText: feedbackForm.feedbackText.trim(),
        strengths: feedbackForm.strengths.trim() || undefined,
        areasForImprovement: feedbackForm.areasForImprovement.trim() || undefined,
      });
      const stu = students.find((s) => String(s.userId) === selectedStudentId);
      setFeedbackForm({ rating: "5", feedbackText: "", strengths: "", areasForImprovement: "" });
      setNotice(
        `Feedback submitted for ${stu?.name || stu?.email || "student"}. Visible to their Faculty Mentor and III Cell Incharge.`
      );
      await loadAll();
    } catch {
      setError("Could not submit feedback.");
    } finally {
      setSavingFeedback(false);
    }
  }

  return (
    <ProtectedRoute role="INDUSTRY_MENTOR">
      <AppFrame>
        <main className="mx-auto max-w-7xl px-5 py-8 sm:px-8 transition-opacity duration-200">
          <div>
            <p className="text-sm font-semibold text-blue-700">Overview</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-950 dark:text-slate-100">
              Welcome{profile?.name ? `, ${profile.name}` : ""}
            </h1>
            <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
              {profile?.companyName ? `${profile.companyName} · ` : ""}
              {profile?.email}
            </p>
          </div>

          {/* Summary Cards: Total Students Assigned, Total Tasks Assigned, Feedback */}
          <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div className="rounded-2xl border border-slate-200 bg-white p-5">
              <div className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                Total Students Assigned
              </div>
              <div className="mt-2 text-3xl font-bold text-slate-900">{students.length}</div>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5">
              <div className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                Total Tasks Assigned
              </div>
              <div className="mt-2 text-3xl font-bold text-blue-700">{tasks.length}</div>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5">
              <div className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                Feedback
              </div>
              <div className="mt-2 text-3xl font-bold text-purple-700">{feedback.length}</div>
            </div>
          </div>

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

          {/* Assigned Students Table */}
          <div className="mt-6">
            <IndustryMentorStudentsTable students={students} loading={loading} />
          </div>

          {/* Common Feedback Section */}
          <section className="mt-6 rounded-2xl border border-purple-200 bg-white p-6">
            <div>
              <h2 className="text-lg font-bold text-slate-950">Student Feedback</h2>
              <p className="mt-0.5 text-xs text-slate-600">
                Feedback given here is visible to the respective student&apos;s Faculty Mentor as well as the III Cell Incharge.
              </p>
            </div>

            {students.length > 0 && (
              <form
                onSubmit={submitFeedback}
                className="mt-4 grid gap-4 rounded-xl border border-purple-100 bg-purple-50/30 p-4 sm:grid-cols-2"
              >
                <label className="block">
                  <span className="mb-1 block text-xs font-semibold text-slate-700">Select Student</span>
                  <select
                    required
                    value={selectedStudentId}
                    onChange={(e) => setSelectedStudentId(e.target.value)}
                    className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                  >
                    {students.map((s) => (
                      <option key={s.userId} value={s.userId}>
                        {s.name || s.email} {s.uid ? `(${s.uid})` : ""}
                      </option>
                    ))}
                  </select>
                </label>

                <label className="block">
                  <span className="mb-1 block text-xs font-semibold text-slate-700">Rating (1–5)</span>
                  <select
                    value={feedbackForm.rating}
                    onChange={(e) => setFeedbackForm((p) => ({ ...p, rating: e.target.value }))}
                    className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                  >
                    <option value="5">5 — Excellent</option>
                    <option value="4">4 — Very Good</option>
                    <option value="3">3 — Satisfactory</option>
                    <option value="2">2 — Needs Improvement</option>
                    <option value="1">1 — Unsatisfactory</option>
                  </select>
                </label>

                <label className="block sm:col-span-2">
                  <span className="mb-1 block text-xs font-semibold text-slate-700">Feedback</span>
                  <textarea
                    required
                    rows={3}
                    maxLength={2000}
                    value={feedbackForm.feedbackText}
                    onChange={(e) => setFeedbackForm((p) => ({ ...p, feedbackText: e.target.value }))}
                    placeholder="Share performance evaluation and observations..."
                    className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                  />
                </label>

                <label className="block">
                  <span className="mb-1 block text-xs font-semibold text-slate-700">Strengths (Optional)</span>
                  <input
                    type="text"
                    maxLength={1000}
                    value={feedbackForm.strengths}
                    onChange={(e) => setFeedbackForm((p) => ({ ...p, strengths: e.target.value }))}
                    className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                  />
                </label>

                <label className="block">
                  <span className="mb-1 block text-xs font-semibold text-slate-700">
                    Areas for Improvement (Optional)
                  </span>
                  <input
                    type="text"
                    maxLength={1000}
                    value={feedbackForm.areasForImprovement}
                    onChange={(e) => setFeedbackForm((p) => ({ ...p, areasForImprovement: e.target.value }))}
                    className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                  />
                </label>

                <div className="sm:col-span-2">
                  <button type="submit" disabled={savingFeedback}>
                    {savingFeedback ? "Submitting…" : "Submit Feedback"}
                  </button>
                </div>
              </form>
            )}

            <div className="mt-5 space-y-3">
              <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-600">
                Submitted Feedback ({feedback.length})
              </h3>
              {feedback.length === 0 ? (
                <p className="text-sm text-slate-500">No feedback submitted yet.</p>
              ) : (
                feedback.map((item) => (
                  <article key={item.id} className="rounded-xl border border-slate-200 bg-slate-50/60 p-4 text-xs">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div>
                        <span className="font-semibold text-slate-900">{item.studentName}</span>
                        {item.studentUid && <span className="ml-1.5 text-slate-500">({item.studentUid})</span>}
                      </div>
                      <div className="flex items-center gap-2">
                        {item.rating !== null && (
                          <span className="rounded-full bg-purple-100 px-2.5 py-0.5 text-[11px] font-semibold text-purple-800">
                            Rating: {item.rating}/5
                          </span>
                        )}
                        <span className="text-[11px] text-slate-500">
                          {new Date(item.createdAt).toLocaleString()}
                        </span>
                      </div>
                    </div>
                    <p className="mt-2 whitespace-pre-wrap text-slate-800">{item.feedbackText}</p>
                  </article>
                ))
              )}
            </div>
          </section>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
