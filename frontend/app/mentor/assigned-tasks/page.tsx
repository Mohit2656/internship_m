"use client";

import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { AssignedTasksDirectory } from "@/components/AssignedTasksDirectory";

export default function MentorAssignedTasksPage() {
  return (
    <ProtectedRoute role="MENTOR">
      <AppFrame>
        <main className="mx-auto max-w-7xl px-5 py-8 sm:px-8">
          <div>
            <p className="text-sm font-semibold text-blue-700">Faculty Mentor</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-950 dark:text-slate-100">
              Assigned Tasks
            </h1>
            <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
              View Industry Mentor tasks and completion status for your assigned students.
            </p>
          </div>
          <div className="mt-6">
            <AssignedTasksDirectory role="MENTOR" />
          </div>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
