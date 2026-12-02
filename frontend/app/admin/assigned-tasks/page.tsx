"use client";

import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { AcademicSessionPicker } from "@/components/AcademicSessionPicker";
import { AssignedTasksDirectory } from "@/components/AssignedTasksDirectory";
import { useAcademicSessions } from "@/lib/academic-sessions";

export default function AdminAssignedTasksPage() {
  const session = useAcademicSessions();

  return (
    <ProtectedRoute role="ADMIN">
      <AppFrame>
        <main className="mx-auto max-w-7xl px-5 py-8 sm:px-8">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <p className="text-sm font-semibold text-blue-700">III Cell monitoring</p>
              <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-950 dark:text-slate-100">
                Assigned Tasks
              </h1>
              <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
                View Industry Mentor tasks and completion status for students in the selected academic session.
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
            <AssignedTasksDirectory role="ADMIN" sessionId={session.selected} />
          </div>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
