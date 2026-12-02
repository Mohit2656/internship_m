"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { api } from "@/lib/api";
import {
  IndustryMentorFeedback,
  IndustryMentorStudentRow,
} from "@/lib/industry-mentor-accounts";

export default function IndustryMentorCommunicationPage() {
  const [students, setStudents] = useState<IndustryMentorStudentRow[]>([]);
  const [feedback, setFeedback] = useState<IndustryMentorFeedback[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const [selectedStudentId, setSelectedStudentId] = useState("");
  const [form, setForm] = useState({
    rating: "5",
    feedbackText: "",
    strengths: "",
    areasForImprovement: "",
  });

  const load = useCallback(async () => {
    try {
      const [studentsRes, feedbackRes] = await Promise.all([
        api.get<IndustryMentorStudentRow[]>("/industry-mentor/students"),
        api.get<IndustryMentorFeedback[]>("/industry-mentor/feedback"),
      ]);
      setStudents(studentsRes.data);
      setFeedback(feedbackRes.data);
      if (studentsRes.data.length > 0) {
        setSelectedStudentId((prev) => prev || String(studentsRes.data[0].userId));
      }
    } catch {
      setError("Unable to load communication & feedback.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!selectedStudentId) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      await api.post(`/industry-mentor/students/${selectedStudentId}/feedback`, {
        rating: form.rating ? Number(form.rating) : undefined,
        feedbackText: form.feedbackText.trim(),
        strengths: form.strengths.trim() || undefined,
        areasForImprovement: form.areasForImprovement.trim() || undefined,
      });
      setForm({ rating: "5", feedbackText: "", strengths: "", areasForImprovement: "" });
      setNotice("Feedback shared with Faculty Mentor and III Cell Incharge.");
      await load();
    } catch {
      setError("Could not submit feedback.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <ProtectedRoute role="INDUSTRY_MENTOR">
      <AppFrame>
        <main className="mx-auto max-w-6xl px-5 py-8 sm:px-8 transition-opacity duration-200">
          <div>
            <p className="text-sm font-semibold text-blue-700">Industry Mentor</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-950 dark:text-slate-100">
              Communication &amp; Student Feedback
            </h1>
            <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
              Share student feedback and updates directly with each student&apos;s Faculty Mentor and the III Cell Incharge.
            </p>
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

          <section className="mt-6 rounded-2xl border border-slate-200 bg-white p-6">
            {loading ? (
              <p className="text-sm text-slate-500">Loading…</p>
            ) : students.length === 0 ? (
              <p className="text-sm text-slate-500">No assigned students available.</p>
            ) : (
              <form onSubmit={submit} className="grid gap-4 sm:grid-cols-2">
                <label className="block">
                  <span className="mb-1 block text-xs font-semibold text-slate-700">Student</span>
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
                    value={form.rating}
                    onChange={(e) => setForm((p) => ({ ...p, rating: e.target.value }))}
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
                  <span className="mb-1 block text-xs font-semibold text-slate-700">Feedback / Message</span>
                  <textarea
                    required
                    rows={3}
                    maxLength={2000}
                    value={form.feedbackText}
                    onChange={(e) => setForm((p) => ({ ...p, feedbackText: e.target.value }))}
                    placeholder="Write feedback for the Faculty Mentor and III Cell Incharge..."
                    className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                  />
                </label>

                <label className="block">
                  <span className="mb-1 block text-xs font-semibold text-slate-700">Strengths (Optional)</span>
                  <input
                    type="text"
                    maxLength={1000}
                    value={form.strengths}
                    onChange={(e) => setForm((p) => ({ ...p, strengths: e.target.value }))}
                    className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                  />
                </label>

                <label className="block">
                  <span className="mb-1 block text-xs font-semibold text-slate-700">Areas for Improvement (Optional)</span>
                  <input
                    type="text"
                    maxLength={1000}
                    value={form.areasForImprovement}
                    onChange={(e) => setForm((p) => ({ ...p, areasForImprovement: e.target.value }))}
                    className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm"
                  />
                </label>

                <div className="sm:col-span-2">
                  <button type="submit" disabled={saving}>
                    {saving ? "Sending…" : "Submit Feedback"}
                  </button>
                </div>
              </form>
            )}

            <div className="mt-6 space-y-3 border-t border-slate-100 pt-5">
              <h2 className="text-sm font-bold text-slate-900">Feedback History ({feedback.length})</h2>
              {feedback.length === 0 ? (
                <p className="text-sm text-slate-500">No feedback submitted yet.</p>
              ) : (
                feedback.map((item) => (
                  <article key={item.id} className="rounded-xl border border-slate-200 bg-slate-50/60 p-4 text-xs">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-semibold text-slate-900">
                        {item.studentName} {item.studentUid ? `(${item.studentUid})` : ""}
                      </span>
                      <span className="text-slate-500">{new Date(item.createdAt).toLocaleString()}</span>
                    </div>
                    <p className="mt-1.5 text-slate-800">{item.feedbackText}</p>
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
