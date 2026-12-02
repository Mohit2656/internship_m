"use client";

import { useEffect, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { IndustryMentorStudentsTable } from "@/components/IndustryMentorStudentsTable";
import { api } from "@/lib/api";
import { IndustryMentorStudentRow } from "@/lib/industry-mentor-accounts";

export default function IndustryMentorAssignedStudentsPage() {
  const [students, setStudents] = useState<IndustryMentorStudentRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    api
      .get<IndustryMentorStudentRow[]>("/industry-mentor/students")
      .then((res) => {
        if (active) setStudents(res.data);
      })
      .catch(() => {
        if (active) setError("Unable to load assigned students.");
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
              Assigned Students
            </h1>
            <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
              View student profiles and open their task management workspace.
            </p>
          </div>

          {error && (
            <div role="alert" className="mt-5 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
              {error}
            </div>
          )}

          <div className="mt-6">
            <IndustryMentorStudentsTable students={students} loading={loading} />
          </div>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
