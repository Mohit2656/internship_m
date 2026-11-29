"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { api } from "@/lib/api";
import { CompensationStudent, formatINR, formatCompactINR } from "@/lib/compensation";

interface CompensationStudentTableProps {
  title: string;
  metric: string;
  sessionId: number | null;
  onClose: () => void;
}

export function CompensationStudentTable({
  title,
  metric,
  sessionId,
  onClose,
}: CompensationStudentTableProps) {
  const [students, setStudents] = useState<CompensationStudent[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");

  const fetchRecords = async () => {
    setLoading(true);
    setError("");
    try {
      const res = await api.get<CompensationStudent[]>("/admin/dashboard/compensation-students", {
        params: {
          sessionId: sessionId || undefined,
          metric,
        },
      });
      setStudents(res.data);
    } catch {
      setError("Failed to load detailed student compensation records.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchRecords();
  }, [metric, sessionId]);

  const filteredStudents = useMemo(() => {
    if (!search.trim()) return students;
    const q = search.toLowerCase();
    return students.filter(
      (s) =>
        s.studentName.toLowerCase().includes(q) ||
        s.uid.toLowerCase().includes(q) ||
        s.companyName.toLowerCase().includes(q) ||
        s.facultyMentor.toLowerCase().includes(q)
    );
  }, [students, search]);

  const uniqueStudentCount = useMemo(() => {
    return new Set(filteredStudents.map((s) => s.studentId)).size;
  }, [filteredStudents]);

  return (
    <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900 transition-all">
      {/* Header bar */}
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-100 pb-4 dark:border-slate-800">
        <div>
          <div className="flex items-center gap-2">
            <span className="h-2.5 w-2.5 rounded-full bg-blue-600 animate-pulse" />
            <h3 className="text-base sm:text-lg font-bold text-slate-900 dark:text-slate-100">
              {title}
            </h3>
          </div>
          <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
            {students.length} record{students.length === 1 ? "" : "s"} (
            {uniqueStudentCount} unique student{uniqueStudentCount === 1 ? "" : "s"})
          </p>
        </div>

        <div className="flex items-center gap-3">
          <input
            type="search"
            placeholder="Search records…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="rounded-xl border border-slate-300 px-3 py-1.5 text-xs text-slate-800 focus:border-blue-600 focus:outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200"
          />
          <button
            type="button"
            onClick={onClose}
            className="text-xs font-semibold text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-100 underline decoration-slate-300 dark:decoration-slate-600"
          >
            Hide table
          </button>
        </div>
      </div>

      {/* Loading state */}
      {loading && (
        <div className="my-8 flex items-center justify-center gap-2 text-sm text-slate-500 dark:text-slate-400">
          <span className="inline-block h-4 w-4 animate-spin rounded-full border-2 border-slate-300 border-t-blue-600" />
          <span>Loading compensation records…</span>
        </div>
      )}

      {/* Error state */}
      {error && !loading && (
        <div className="my-4 rounded-xl bg-red-50 p-4 text-sm text-red-700 dark:bg-red-950/30 dark:text-red-300 flex items-center justify-between">
          <span>{error}</span>
          <button type="button" onClick={fetchRecords} className="font-semibold underline ml-3">
            Retry
          </button>
        </div>
      )}

      {/* Empty state */}
      {!loading && !error && filteredStudents.length === 0 && (
        <div className="my-8 text-center text-sm text-slate-500 dark:text-slate-400">
          No student records found matching this criterion for the selected session.
        </div>
      )}

      {/* Records Table */}
      {!loading && !error && filteredStudents.length > 0 && (
        <div className="mt-4 overflow-x-auto">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="border-b border-slate-200 text-[11px] font-bold uppercase tracking-wider text-slate-500 dark:border-slate-700 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3">Student Name</th>
                <th className="py-3 px-3">UID</th>
                <th className="py-3 px-3">Company</th>
                <th className="py-3 px-3 text-center">Internship</th>
                <th className="py-3 px-3">Faculty Mentor</th>
                <th className="py-3 px-3 text-right">Stipend Amount</th>
                <th className="py-3 px-3 text-center">PPO Status</th>
                <th className="py-3 px-3 text-right">Offered Package</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {filteredStudents.map((student, idx) => {
                const isOffered = student.ppoStatus === "OFFERED";
                const isPending = student.ppoStatus === "PENDING";

                return (
                  <tr
                    key={`${student.studentId}-${student.internshipNumber}-${idx}`}
                    className="hover:bg-slate-50/80 dark:hover:bg-slate-800/50 transition-colors"
                  >
                    {/* Student Name */}
                    <td className="py-3 px-3 font-semibold text-slate-900 dark:text-slate-100">
                      <Link
                        href={`/admin/students/${student.studentId}?from=dashboard${sessionId ? `&sessionId=${sessionId}` : ""}`}
                        className="hover:text-blue-600 hover:underline inline-flex items-center gap-1"
                      >
                        {student.studentName}
                      </Link>
                    </td>

                    {/* UID */}
                    <td className="py-3 px-3 font-mono text-xs text-slate-600 dark:text-slate-300">
                      {student.uid}
                    </td>

                    {/* Company */}
                    <td className="py-3 px-3 text-slate-800 dark:text-slate-200">
                      {student.companyName}
                    </td>

                    {/* Internship Number */}
                    <td className="py-3 px-3 text-center">
                      <span className="inline-block rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700 dark:bg-slate-800 dark:text-slate-300">
                        Internship {student.internshipNumber}
                      </span>
                    </td>

                    {/* Faculty Mentor */}
                    <td className="py-3 px-3 text-slate-600 dark:text-slate-300">
                      {student.facultyMentor}
                    </td>

                    {/* Stipend Amount */}
                    <td className="py-3 px-3 text-right font-semibold text-slate-900 dark:text-slate-100">
                      {student.stipendAmount > 0 ? (
                        <span>{formatINR(student.stipendAmount)}/mo</span>
                      ) : (
                        <span className="font-normal text-slate-400">Unpaid</span>
                      )}
                    </td>

                    {/* PPO Status */}
                    <td className="py-3 px-3 text-center">
                      <span
                        className={`inline-block rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                          isOffered
                            ? "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/50 dark:text-emerald-400"
                            : isPending
                            ? "bg-amber-50 text-amber-700 dark:bg-amber-950/50 dark:text-amber-400"
                            : "bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-400"
                        }`}
                      >
                        {isOffered ? "Offered" : isPending ? "Pending" : "Not Offered"}
                      </span>
                    </td>

                    {/* Offered Package */}
                    <td className="py-3 px-3 text-right font-semibold text-slate-900 dark:text-slate-100">
                      {student.offeredPackage && student.offeredPackage > 0 ? (
                        <div className="flex flex-col items-end">
                          <span className="text-emerald-600 dark:text-emerald-400 font-bold">
                            {formatINR(student.offeredPackage)}
                          </span>
                          <span className="text-[10px] text-slate-500 font-normal">
                            ({formatCompactINR(student.offeredPackage)})
                          </span>
                        </div>
                      ) : (
                        <span className="text-slate-400 font-normal">—</span>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
