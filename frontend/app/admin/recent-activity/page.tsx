"use client";

import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { NotificationsContent } from "@/components/NotificationsContent";
import { AcademicSessionPicker } from "@/components/AcademicSessionPicker";
import { useAcademicSessions } from "@/lib/academic-sessions";
import { BackButton } from "@/components/BackButton";

export default function AdminRecentActivityPage() {
  const session = useAcademicSessions();

  return (
    <ProtectedRoute role="ADMIN">
      <AppFrame>
        <main className="mx-auto max-w-6xl px-5 py-8 sm:px-8 sm:py-10">
          <BackButton fallbackHref="/admin/dashboard" fallbackLabel="Back to dashboard" fixedFallback={true} />

          <div className="mt-4 flex flex-wrap items-center justify-between gap-4">
            <div>
              <p className="text-sm font-semibold text-blue-700">III Cell workspace</p>
              <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
                Recent Activity
              </h1>
              <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
                Monitor institutional updates, student submissions, and mentor reviews.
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

          <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 shadow-xs dark:border-slate-800 dark:bg-slate-900">
            <NotificationsContent role="ADMIN" sessionId={session.selected} embedded={true} />
          </div>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
