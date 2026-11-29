"use client";

import Link from "next/link";
import { AppFrame } from "@/components/AppFrame";
import { MonthlyProgressReportList } from "@/components/MonthlyProgressReportList";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { AcademicSessionPicker } from "@/components/AcademicSessionPicker";
import { useAcademicSessions } from "@/lib/academic-sessions";

export default function AdminMonthlyProgressPage() {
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
              <p className="text-sm font-semibold text-blue-700">III Cell monitoring</p>
              <h1 className="mt-1 text-3xl font-bold tracking-tight">Monthly Progress Reports</h1>
              <p className="mt-2 text-slate-600">
                Review submitted reports and download standardized institutional PDFs.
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
            <MonthlyProgressReportList scope="admin" sessionId={session.selected} />
          </div>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
