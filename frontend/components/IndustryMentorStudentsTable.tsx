"use client";

import Link from "next/link";
import { useState } from "react";
import { IndustryMentorStudentRow } from "@/lib/industry-mentor-accounts";

export function IndustryMentorStudentsTable({
  students,
  loading,
}: {
  students: IndustryMentorStudentRow[];
  loading: boolean;
}) {
  const [profileStudent, setProfileStudent] = useState<IndustryMentorStudentRow | null>(null);

  return (
    <section className="rounded-2xl border border-slate-200 bg-white p-6">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 className="text-lg font-bold text-slate-950">Assigned Students</h2>
          <p className="mt-0.5 text-xs text-slate-500">
            Click a student&apos;s name to view their profile, or click Assign Task to manage tasks.
          </p>
        </div>
        <span className="text-xs font-medium text-slate-500">
          {students.length} student{students.length === 1 ? "" : "s"}
        </span>
      </div>

      {loading ? (
        <p className="mt-5 text-sm text-slate-500">Loading assigned students…</p>
      ) : students.length === 0 ? (
        <p className="mt-5 text-sm text-slate-500">
          No students are currently assigned to you. Contact the III Cell Incharge to assign students.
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
                <th className="px-4 py-3">Local Address</th>
                <th className="px-4 py-3 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 bg-white">
              {students.map((stu, idx) => (
                <tr key={stu.userId} className="transition hover:bg-slate-50/80">
                  <td className="px-4 py-3 text-slate-600">{idx + 1}</td>
                  <td className="px-4 py-3">
                    <button
                      type="button"
                      data-button-variant="text"
                      onClick={() => setProfileStudent(stu)}
                      className="p-0 text-left font-semibold text-blue-700 hover:underline"
                    >
                      {stu.name || stu.email}
                    </button>
                    {stu.uid && <div className="text-xs text-slate-500">{stu.uid}</div>}
                  </td>
                  <td className="px-4 py-3 text-slate-700">{stu.email}</td>
                  <td className="px-4 py-3 text-slate-700">{stu.mobileNumber || "—"}</td>
                  <td className="max-w-xs px-4 py-3 text-slate-700">{stu.localAddress || "—"}</td>
                  <td className="px-4 py-3 text-right whitespace-nowrap">
                    <Link
                      href={`/industry-mentor/students/${stu.userId}`}
                      className="inline-flex items-center rounded-lg bg-blue-700 px-3 py-1.5 text-xs font-semibold text-white transition hover:bg-blue-800"
                    >
                      Assign Task
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Student Profile Modal */}
      {profileStudent && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Student Profile"
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4"
          onClick={() => setProfileStudent(null)}
        >
          <div
            className="w-full max-w-lg rounded-2xl border border-slate-200 bg-white p-6 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-4">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-blue-700">
                  Student Profile
                </p>
                <h3 className="mt-1 text-xl font-bold text-slate-950">
                  {profileStudent.name || profileStudent.email}
                </h3>
                {profileStudent.uid && (
                  <p className="text-xs text-slate-500">UID: {profileStudent.uid}</p>
                )}
              </div>
              <button
                type="button"
                data-button-variant="outline"
                onClick={() => setProfileStudent(null)}
                className="text-xs"
              >
                Close
              </button>
            </div>

            <dl className="mt-5 grid gap-4 border-t border-slate-100 pt-4 text-sm sm:grid-cols-2">
              <div>
                <dt className="text-xs font-medium text-slate-500">Email ID</dt>
                <dd className="mt-0.5 font-medium text-slate-900 break-all">{profileStudent.email}</dd>
              </div>
              <div>
                <dt className="text-xs font-medium text-slate-500">Mobile Number</dt>
                <dd className="mt-0.5 font-medium text-slate-900">{profileStudent.mobileNumber || "—"}</dd>
              </div>
              <div className="sm:col-span-2">
                <dt className="text-xs font-medium text-slate-500">Local Address</dt>
                <dd className="mt-0.5 font-medium text-slate-900">{profileStudent.localAddress || "—"}</dd>
              </div>
              <div>
                <dt className="text-xs font-medium text-slate-500">Branch</dt>
                <dd className="mt-0.5 font-medium text-slate-900">{profileStudent.branchLabel || "—"}</dd>
              </div>
              <div>
                <dt className="text-xs font-medium text-slate-500">Semester</dt>
                <dd className="mt-0.5 font-medium text-slate-900">{profileStudent.semester ?? "—"}</dd>
              </div>
            </dl>

            <div className="mt-6 flex justify-end gap-2 border-t border-slate-100 pt-4">
              <Link
                href={`/industry-mentor/students/${profileStudent.userId}`}
                className="inline-flex items-center rounded-lg bg-blue-700 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-800"
              >
                Assign Task →
              </Link>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
