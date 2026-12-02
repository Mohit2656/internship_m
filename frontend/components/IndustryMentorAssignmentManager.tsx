"use client";

import { useEffect, useState } from "react";
import { AxiosError } from "axios";
import { api, ApiError } from "@/lib/api";
import {
  IndustryMentorAccount,
  IndustryMentorAssignmentWorkspace,
} from "@/lib/industry-mentor-accounts";
import { AssignmentStudent } from "@/lib/mentor-assignments";

type Props = {
  mentor: IndustryMentorAccount;
  onClose: () => void;
  onCountChanged: (mentorUserId: number, count: number) => void;
};

function identity(student: AssignmentStudent) {
  return student.name || student.uid || `Student #${student.userId}`;
}

function StudentFacts({ student }: { student: AssignmentStudent }) {
  return (
    <span className="mt-1 flex flex-wrap gap-x-4 gap-y-1 text-xs text-slate-500">
      <span>UID: {student.uid || "Not available"}</span>
      <span>Branch: {student.branchLabel || "Not available"}</span>
      <span>Semester: {student.semester ?? "Not available"}</span>
      <span>Profile: {student.profileStatus === "COMPLETE" ? "Complete" : "Incomplete"}</span>
    </span>
  );
}

export function IndustryMentorAssignmentManager({ mentor, onClose, onCountChanged }: Props) {
  const [workspace, setWorkspace] = useState<IndustryMentorAssignmentWorkspace | null>(null);
  const [selected, setSelected] = useState<number[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError("");
    api
      .get<IndustryMentorAssignmentWorkspace>(`/admin/industry-mentors/${mentor.userId}/students`)
      .then((response) => {
        if (active) setWorkspace(response.data);
      })
      .catch(() => {
        if (active) setError("Unable to load student assignments.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [mentor.userId]);

  function applyWorkspace(next: IndustryMentorAssignmentWorkspace) {
    setWorkspace(next);
    onCountChanged(mentor.userId, next.mentor.assignedStudentCount);
  }

  function toggle(studentUserId: number) {
    setSelected((current) =>
      current.includes(studentUserId)
        ? current.filter((id) => id !== studentUserId)
        : [...current, studentUserId]
    );
  }

  async function assignSelected() {
    if (!mentor.active || selected.length === 0) return;
    setSaving(true);
    setError("");
    setSuccess("");
    try {
      const { data } = await api.post<IndustryMentorAssignmentWorkspace>(
        `/admin/industry-mentors/${mentor.userId}/students`,
        { studentUserIds: selected }
      );
      applyWorkspace(data);
      setSelected([]);
      setSuccess("Selected students were assigned successfully.");
    } catch (cause) {
      setError((cause as AxiosError<ApiError>).response?.data?.message ?? "Unable to assign the selected students.");
    } finally {
      setSaving(false);
    }
  }

  async function remove(student: AssignmentStudent) {
    setSaving(true);
    setError("");
    setSuccess("");
    try {
      const { data } = await api.delete<IndustryMentorAssignmentWorkspace>(
        `/admin/industry-mentors/${mentor.userId}/students/${student.userId}`
      );
      applyWorkspace(data);
      setSuccess(`${identity(student)} is now unassigned. Assignment history was retained.`);
    } catch (cause) {
      setError((cause as AxiosError<ApiError>).response?.data?.message ?? "Unable to remove the assignment.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="mt-8 rounded-2xl border border-blue-200 bg-blue-50/40 p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <p className="text-sm font-semibold text-blue-700">Student assignment</p>
          <h2 className="mt-1 text-2xl font-bold">{mentor.name || mentor.email}</h2>
          <p className="mt-1 text-sm text-slate-600">
            {mentor.email}
            {mentor.companyName ? ` · ${mentor.companyName}` : ""}
          </p>
        </div>
        <button data-button-variant="outline" type="button" onClick={onClose} className="text-sm">
          Close
        </button>
      </div>

      {!mentor.active && (
        <p className="mt-5 rounded-lg bg-blue-50 px-4 py-3 text-sm text-blue-800">
          This industry mentor is deactivated and cannot receive new student assignments.
        </p>
      )}

      {loading ? (
        <p className="mt-6 text-sm text-slate-500">Loading assignments…</p>
      ) : (
        workspace && (
          <>
            <div className="mt-6 grid gap-3 sm:grid-cols-3">
              <div className="rounded-xl bg-white p-4">
                <p className="text-xs uppercase tracking-wide text-slate-500">Total students</p>
                <p className="mt-1 text-2xl font-bold">{workspace.totalStudents}</p>
              </div>
              <div className="rounded-xl bg-white p-4">
                <p className="text-xs uppercase tracking-wide text-slate-500">Assigned</p>
                <p className="mt-1 text-2xl font-bold">{workspace.assignedStudentsCount}</p>
              </div>
              <div className="rounded-xl bg-white p-4">
                <p className="text-xs uppercase tracking-wide text-slate-500">Unassigned</p>
                <p className="mt-1 text-2xl font-bold">{workspace.unassignedStudentsCount}</p>
              </div>
            </div>

            {error && <p role="alert" className="mt-5 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{error}</p>}
            {success && <p role="status" className="mt-5 rounded-lg bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{success}</p>}

            <div className="mt-6 grid gap-6 lg:grid-cols-2">
              <div className="rounded-xl border border-slate-200 bg-white p-5">
                <h3 className="font-bold">Currently assigned ({workspace.assignedStudents.length})</h3>
                {workspace.assignedStudents.length === 0 ? (
                  <p className="mt-4 text-sm text-slate-500">No students are assigned to this industry mentor.</p>
                ) : (
                  <ul className="mt-4 divide-y divide-slate-100">
                    {workspace.assignedStudents.map((student) => (
                      <li key={student.userId} className="flex items-start justify-between gap-4 py-4 first:pt-0 last:pb-0">
                        <span>
                          <span className="font-semibold">{identity(student)}</span>
                          <StudentFacts student={student} />
                        </span>
                        <button
                          data-button-variant="text"
                          type="button"
                          disabled={saving}
                          onClick={() => void remove(student)}
                          className="text-sm"
                        >
                          Remove
                        </button>
                      </li>
                    ))}
                  </ul>
                )}
              </div>

              <div className="rounded-xl border border-slate-200 bg-white p-5">
                <h3 className="font-bold">Available for assignment</h3>
                {mentor.active ? (
                  <>
                    <p className="mt-1 text-xs text-slate-500">
                      Only students without an active industry mentor assignment are shown.
                    </p>
                    {workspace.availableStudents.length === 0 ? (
                      <p className="mt-4 text-sm text-slate-500">No unassigned students are available.</p>
                    ) : (
                      <ul className="mt-4 max-h-96 divide-y divide-slate-100 overflow-y-auto pr-1">
                        {workspace.availableStudents.map((student) => (
                          <li key={student.userId} className="py-4 first:pt-0 last:pb-0">
                            <label className="flex cursor-pointer items-start gap-3">
                              <input
                                type="checkbox"
                                checked={selected.includes(student.userId)}
                                onChange={() => toggle(student.userId)}
                                className="mt-1 h-4 w-4"
                              />
                              <span>
                                <span className="font-semibold">{identity(student)}</span>
                                <StudentFacts student={student} />
                              </span>
                            </label>
                          </li>
                        ))}
                      </ul>
                    )}
                    <button
                      type="button"
                      disabled={saving || selected.length === 0}
                      onClick={() => void assignSelected()}
                      className="mt-5 w-full"
                    >
                      {saving ? "Saving…" : `Assign Selected (${selected.length})`}
                    </button>
                  </>
                ) : (
                  <p className="mt-4 text-sm text-slate-500">
                    New assignments are unavailable for a deactivated industry mentor.
                  </p>
                )}
              </div>
            </div>
          </>
        )
      )}

      {!loading && error && !workspace && (
        <p role="alert" className="mt-6 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </p>
      )}
    </section>
  );
}
