"use client";

import { FormEvent, Fragment, useCallback, useEffect, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import FeedbackAcknowledgementSummary from "@/components/FeedbackAcknowledgementSummary";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { api } from "@/lib/api";
import {
  IndustryMentorFeedback,
  IndustryMentorStudentRow,
} from "@/lib/industry-mentor-accounts";

export default function IndustryMentorFeedbackPage() {
  const [students, setStudents] = useState<IndustryMentorStudentRow[]>([]);
  const [feedback, setFeedback] = useState<IndustryMentorFeedback[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const [expandedStudentId, setExpandedStudentId] = useState<number | null>(null);
  const [selectedInternshipByStudent, setSelectedInternshipByStudent] = useState<Record<number, number>>({});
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
    } catch {
      setError("Unable to load student feedback.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  function toggleStudent(studentUserId: number) {
    setError("");
    setNotice("");
    setExpandedStudentId((prev) => (prev === studentUserId ? null : studentUserId));
    setForm({ rating: "5", feedbackText: "", strengths: "", areasForImprovement: "" });
  }

  async function submit(event: FormEvent, student: IndustryMentorStudentRow, internshipNumber: number) {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    try {
      await api.post(`/industry-mentor/students/${student.userId}/feedback`, {
        internshipNumber,
        rating: form.rating ? Number(form.rating) : undefined,
        feedbackText: form.feedbackText.trim(),
        strengths: form.strengths.trim() || undefined,
        areasForImprovement: form.areasForImprovement.trim() || undefined,
      });
      setForm({ rating: "5", feedbackText: "", strengths: "", areasForImprovement: "" });
      setNotice(
        `Feedback submitted for ${student.name || student.email} (Internship ${internshipNumber}). Visible to their Faculty Mentor and III Cell Incharge.`
      );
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
              Student Feedback
            </h1>
            <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
              Click on a student to open their feedback box. Submitted feedback is visible to their Faculty Mentor and the III Cell Incharge.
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
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-lg font-bold text-slate-950">Assigned Students</h2>
              <span className="text-xs font-medium text-slate-500">
                {students.length} student{students.length === 1 ? "" : "s"}
              </span>
            </div>

            {loading ? (
              <p className="mt-5 text-sm text-slate-500">Loading assigned students…</p>
            ) : students.length === 0 ? (
              <p className="mt-5 text-sm text-slate-500">
                No students are currently assigned to you.
              </p>
            ) : (
              <div className="mt-4 overflow-x-auto rounded-xl border border-slate-200">
                <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                  <thead className="bg-blue-50/70 text-xs font-semibold text-slate-700">
                    <tr>
                      <th className="px-4 py-3">Sr. No.</th>
                      <th className="px-4 py-3">Student Name</th>
                      <th className="px-4 py-3">Email ID</th>
                      <th className="px-4 py-3">Mobile Number</th>
                      <th className="px-4 py-3">Feedback Given</th>
                      <th className="px-4 py-3 text-right">Action</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 bg-white">
                    {students.map((stu, idx) => {
                      const isOpen = expandedStudentId === stu.userId;
                      const studentInternships =
                        stu.internships && stu.internships.length > 0
                          ? stu.internships
                          : [{ internshipNumber: 1, companyName: null }];
                      const activeInternshipNumber =
                        selectedInternshipByStudent[stu.userId] ??
                        studentInternships[0].internshipNumber;
                      const studentFeedback = feedback
                        .filter((f) => f.studentUserId === stu.userId)
                        .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
                      const activeInternshipFeedback = studentFeedback.filter(
                        (f) => (f.internshipNumber ?? 1) === activeInternshipNumber
                      );
                      return (
                        <Fragment key={stu.userId}>
                          <tr
                            onClick={() => toggleStudent(stu.userId)}
                            className={`cursor-pointer transition ${
                              isOpen ? "bg-purple-50/50" : "hover:bg-slate-50/80"
                            }`}
                          >
                            <td className="px-4 py-3 text-slate-600">{idx + 1}</td>
                            <td className="px-4 py-3">
                              <span className="font-semibold text-blue-700 hover:underline">
                                {stu.name || stu.email}
                              </span>
                              {stu.uid && <div className="text-xs text-slate-500">{stu.uid}</div>}
                            </td>
                            <td className="px-4 py-3 text-slate-700">{stu.email}</td>
                            <td className="px-4 py-3 text-slate-700">{stu.mobileNumber || "—"}</td>
                            <td className="px-4 py-3 font-semibold text-purple-700">
                              {studentFeedback.length}
                            </td>
                            <td className="px-4 py-3 text-right whitespace-nowrap">
                              <button
                                type="button"
                                onClick={(e) => {
                                  e.stopPropagation();
                                  toggleStudent(stu.userId);
                                }}
                                className="rounded-lg border border-purple-200 bg-purple-50 px-3 py-1.5 text-xs font-semibold text-purple-700 hover:bg-purple-100"
                              >
                                {isOpen ? "Close ▲" : "Write Feedback ▼"}
                              </button>
                            </td>
                          </tr>

                          {isOpen && (
                            <tr className="bg-purple-50/30">
                              <td colSpan={6} className="px-5 py-5">
                                <div className="rounded-xl border border-purple-200 bg-white p-5">
                                  <div className="flex flex-wrap items-center justify-between gap-2">
                                    <h3 className="text-sm font-bold text-slate-900">
                                      Feedback for {stu.name || stu.email}
                                    </h3>
                                    {studentInternships.length > 1 && (
                                      <div className="flex flex-wrap items-center gap-1.5">
                                        {studentInternships.map((intern) => {
                                          const isSelected =
                                            intern.internshipNumber === activeInternshipNumber;
                                          return (
                                            <button
                                              key={intern.internshipNumber}
                                              type="button"
                                              onClick={() =>
                                                setSelectedInternshipByStudent((prev) => ({
                                                  ...prev,
                                                  [stu.userId]: intern.internshipNumber,
                                                }))
                                              }
                                              className={`rounded-lg border px-2.5 py-1 text-xs font-semibold transition ${
                                                isSelected
                                                  ? "border-purple-600 bg-purple-600 text-white"
                                                  : "border-slate-200 bg-slate-50 text-slate-700 hover:bg-slate-100"
                                              }`}
                                            >
                                              Internship {intern.internshipNumber}
                                              {intern.companyName ? ` — ${intern.companyName}` : ""}
                                            </button>
                                          );
                                        })}
                                      </div>
                                    )}
                                  </div>
                                  <form
                                    onSubmit={(e) => void submit(e, stu, activeInternshipNumber)}
                                    className="mt-3 grid gap-3 sm:grid-cols-2"
                                  >
                                    <label className="block">
                                      <span className="mb-1 block text-xs font-semibold text-slate-700">
                                        Rating (1–5)
                                      </span>
                                      <select
                                        value={form.rating}
                                        onChange={(e) => setForm((p) => ({ ...p, rating: e.target.value }))}
                                        className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
                                      >
                                        <option value="5">5 — Excellent</option>
                                        <option value="4">4 — Very Good</option>
                                        <option value="3">3 — Satisfactory</option>
                                        <option value="2">2 — Needs Improvement</option>
                                        <option value="1">1 — Unsatisfactory</option>
                                      </select>
                                    </label>
                                    <div />
                                    <label className="block sm:col-span-2">
                                      <span className="mb-1 block text-xs font-semibold text-slate-700">
                                        Feedback
                                      </span>
                                      <textarea
                                        required
                                        rows={3}
                                        maxLength={2000}
                                        value={form.feedbackText}
                                        onChange={(e) =>
                                          setForm((p) => ({ ...p, feedbackText: e.target.value }))
                                        }
                                        placeholder={`Write feedback for ${stu.name || stu.email}...`}
                                        className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
                                      />
                                    </label>
                                    <label className="block">
                                      <span className="mb-1 block text-xs font-semibold text-slate-700">
                                        Strengths (Optional)
                                      </span>
                                      <input
                                        type="text"
                                        maxLength={1000}
                                        value={form.strengths}
                                        onChange={(e) =>
                                          setForm((p) => ({ ...p, strengths: e.target.value }))
                                        }
                                        className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
                                      />
                                    </label>
                                    <label className="block">
                                      <span className="mb-1 block text-xs font-semibold text-slate-700">
                                        Areas for Improvement (Optional)
                                      </span>
                                      <input
                                        type="text"
                                        maxLength={1000}
                                        value={form.areasForImprovement}
                                        onChange={(e) =>
                                          setForm((p) => ({
                                            ...p,
                                            areasForImprovement: e.target.value,
                                          }))
                                        }
                                        className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
                                      />
                                    </label>
                                    <div className="sm:col-span-2">
                                      <button type="submit" disabled={saving} className="text-xs">
                                        {saving ? "Submitting…" : "Submit Feedback"}
                                      </button>
                                    </div>
                                  </form>

                                  {activeInternshipFeedback.length > 0 && (
                                    <div className="mt-5 space-y-2.5 border-t border-slate-100 pt-4">
                                      <h4 className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">
                                        {studentInternships.length > 1
                                          ? `Internship ${activeInternshipNumber} — `
                                          : ""}
                                        Submitted Feedback History — Latest First ({activeInternshipFeedback.length})
                                      </h4>
                                      {activeInternshipFeedback.map((item, fIdx) => (
                                        <div
                                          key={item.id}
                                          className="rounded-lg border border-slate-200 bg-slate-50 p-3.5 text-xs"
                                        >
                                          <div className="flex flex-wrap items-center justify-between gap-2">
                                            <div className="flex items-center gap-2">
                                              {fIdx === 0 && (
                                                <span className="rounded bg-purple-100 px-1.5 py-0.5 text-[10px] font-semibold text-purple-800">
                                                  Latest
                                                </span>
                                              )}
                                              <span className="font-semibold text-purple-700">
                                                {item.rating !== null ? `Rating: ${item.rating}/5` : "Feedback"}
                                              </span>
                                            </div>
                                            <span className="text-[11px] text-slate-500">
                                              Submitted: {new Date(item.createdAt).toLocaleString()}
                                            </span>
                                          </div>
                                          <p className="mt-1.5 whitespace-pre-wrap text-slate-800">
                                            {item.feedbackText}
                                          </p>
                                          <FeedbackAcknowledgementSummary acknowledgements={item.acknowledgements} />
                                          {(item.strengths || item.areasForImprovement) && (
                                            <div className="mt-2 grid gap-2 sm:grid-cols-2">
                                              {item.strengths && (
                                                <div className="rounded border border-slate-200 bg-white px-2.5 py-1.5">
                                                  <span className="font-semibold text-emerald-700">Strengths:</span>{" "}
                                                  {item.strengths}
                                                </div>
                                              )}
                                              {item.areasForImprovement && (
                                                <div className="rounded border border-slate-200 bg-white px-2.5 py-1.5">
                                                  <span className="font-semibold text-amber-700">Areas for Improvement:</span>{" "}
                                                  {item.areasForImprovement}
                                                </div>
                                              )}
                                            </div>
                                          )}
                                          {item.replies && item.replies.length > 0 && (
                                            <div className="mt-2.5 space-y-1.5 border-t border-slate-200 pt-2">
                                              <div className="text-[10px] font-semibold uppercase tracking-wide text-slate-500">
                                                Responses ({item.replies.length})
                                              </div>
                                              {item.replies.map((rep) => (
                                                <div
                                                  key={rep.id}
                                                  className="rounded border border-slate-200 bg-white px-2.5 py-1.5"
                                                >
                                                  <div className="flex justify-between gap-2">
                                                    <span className="font-semibold text-slate-900">
                                                      {rep.repliedByName}{" "}
                                                      <span className="font-normal text-slate-500">
                                                        ({rep.repliedByRole === "ADMIN" ? "III Cell Incharge" : "Faculty Mentor"})
                                                      </span>
                                                    </span>
                                                    <span className="text-[10px] text-slate-400">
                                                      {new Date(rep.repliedAt).toLocaleString()}
                                                    </span>
                                                  </div>
                                                  <p className="mt-0.5 text-slate-700">{rep.replyText}</p>
                                                </div>
                                              ))}
                                            </div>
                                          )}
                                        </div>
                                      ))}
                                    </div>
                                  )}
                                </div>
                              </td>
                            </tr>
                          )}
                        </Fragment>
                      );
                    })}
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
