"use client";

import Link from "next/link";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { WeeklyProgress } from "@/components/WeeklyProgress";
import { AcademicSessionPicker } from "@/components/AcademicSessionPicker";
import { useAcademicSessions } from "@/lib/academic-sessions";

export default function AdminWeeklyProgressPage() {
  const session = useAcademicSessions();

  return (
    <ProtectedRoute role="ADMIN">
      <AppFrame>
        <main className="mx-auto max-w-6xl px-5 py-10 sm:px-8">
          <Link href="/admin/dashboard" className="text-sm font-semibold text-blue-700">
            ← Back to dashboard
          </Link>
          <div className="mt-4 flex flex-wrap items-center justify-between gap-4">
            <div>
              <h1 className="text-3xl font-bold">Weekly Progress Monitoring</h1>
              <p className="mt-2 text-slate-600">
                Monitor generated periods, missing submissions, faculty decisions and attendance summaries.
              </p>
            </div>
            {session.ready && (
              <AcademicSessionPicker
                sessions={session.sessions}
                selected={session.selected}
                onChange={session.setSelected}
              />
            )}
          </div>
          <div className="mt-6">
            <WeeklyProgress scope="admin" sessionId={session.selected} />
          </div>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
