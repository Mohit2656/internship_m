"use client";

import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { AttendanceAbsenceOverview } from "@/components/AttendanceAbsenceOverview";
import { GoogleDriveMonitoringPanel } from "@/components/GoogleDriveMonitoringPanel";
import { BackButton } from "@/components/BackButton";
import { AcademicSessionPicker } from "@/components/AcademicSessionPicker";
import { useAcademicSessions } from "@/lib/academic-sessions";

export default function AdminAttendancePage() {
  const session = useAcademicSessions();

  return (
    <ProtectedRoute role="ADMIN">
      <AppFrame>
        <main className="mx-auto max-w-6xl px-5 py-8 sm:px-8 sm:py-10">
          <BackButton fallbackHref="/admin/dashboard" fallbackLabel="Back to dashboard" fixedFallback={true} />
          <div className="mt-4 flex flex-wrap items-center justify-between gap-4">
            <div>
              <h1 className="text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
                Student Attendance
              </h1>
              <p className="mt-2 text-slate-600 dark:text-slate-400">
                Monitor daily attendance records, GPS locations, photo liveness checks, automatic absence tracking, and mentor approvals across all registered internships.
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

          <div className="mt-6 space-y-6">
            <AttendanceAbsenceOverview role="ADMIN" sessionId={session.selected} />
            <GoogleDriveMonitoringPanel sessionId={session.selected} />
          </div>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
