import Link from "next/link";
import { CompletionStats } from "@/lib/internship-completion";

export function CompletionStatistics({
  stats,
  sessionId,
  selectedStatus,
  onSelectStatus,
}: {
  stats: CompletionStats;
  sessionId: number;
  selectedStatus?: string;
  onSelectStatus?: (status: string) => void;
}) {
  if (onSelectStatus) {
    return (
      <section className="mt-6 rounded-2xl border border-emerald-200 bg-white p-6 shadow-xs">
        <h2 className="text-lg font-bold text-slate-900">Internships Completed</h2>
        <p className="mt-2 text-3xl font-bold text-emerald-800">
          {stats.completedInternships}{" "}
          <span className="text-base font-medium text-slate-500">
            / {stats.totalInternships} internships · {stats.completionPercentage}%
          </span>
        </p>
        <dl className="mt-4 grid gap-3 text-sm sm:grid-cols-4">
          <button
            type="button"
            onClick={() => onSelectStatus("")}
            className={`rounded-xl border p-3 text-left transition-all ${
              selectedStatus === "" ? "border-blue-500 bg-blue-50/50 ring-2 ring-blue-200" : "border-slate-200 hover:border-slate-300 bg-slate-50/40"
            }`}
          >
            <dt className="text-xs font-semibold text-slate-500">Total internships</dt>
            <dd className="mt-1 text-lg font-bold text-slate-900">{stats.totalInternships}</dd>
          </button>
          <button
            type="button"
            onClick={() => onSelectStatus("COMPLETED")}
            className={`rounded-xl border p-3 text-left transition-all ${
              selectedStatus === "COMPLETED" ? "border-emerald-500 bg-emerald-50/50 ring-2 ring-emerald-200" : "border-slate-200 hover:border-slate-300 bg-slate-50/40"
            }`}
          >
            <dt className="text-xs font-semibold text-slate-500">Completed</dt>
            <dd className="mt-1 text-lg font-bold text-emerald-700">{stats.completedInternships}</dd>
          </button>
          <button
            type="button"
            onClick={() => onSelectStatus("IN_PROGRESS")}
            className={`rounded-xl border p-3 text-left transition-all ${
              selectedStatus === "IN_PROGRESS" ? "border-blue-500 bg-blue-50/50 ring-2 ring-blue-200" : "border-slate-200 hover:border-slate-300 bg-slate-50/40"
            }`}
          >
            <dt className="text-xs font-semibold text-slate-500">Active internships</dt>
            <dd className="mt-1 text-lg font-bold text-blue-700">{stats.activeInternships}</dd>
          </button>
          <button
            type="button"
            onClick={() => onSelectStatus("COMPLETION_PENDING")}
            className={`rounded-xl border p-3 text-left transition-all ${
              selectedStatus === "COMPLETION_PENDING" ? "border-amber-500 bg-amber-50/50 ring-2 ring-amber-200" : "border-slate-200 hover:border-slate-300 bg-slate-50/40"
            }`}
          >
            <dt className="text-xs font-semibold text-slate-500">Completion pending</dt>
            <dd className="mt-1 text-lg font-bold text-amber-700">{stats.completionPending}</dd>
          </button>
        </dl>
        <p className="mt-4 text-xs text-slate-500">
          Pending means the end date has passed and IIIC completion is outstanding. Active includes internships that have not started.
        </p>
      </section>
    );
  }

  return (
    <Link
      href={`/admin/internship-completions?sessionId=${sessionId}`}
      className="mt-6 block rounded-2xl border border-emerald-200 bg-white p-6 hover:border-emerald-500 focus-visible:outline-2 focus-visible:outline-blue-600"
    >
      <h2 className="text-lg font-bold">Internships Completed</h2>
      <p className="mt-2 text-3xl font-bold text-emerald-800">
        {stats.completedInternships}{" "}
        <span className="text-base font-medium text-slate-500">
          / {stats.totalInternships} internships · {stats.completionPercentage}%
        </span>
      </p>
      <dl className="mt-4 grid gap-3 text-sm sm:grid-cols-4">
        {[
          ["Total students", stats.totalStudents],
          ["Total internships", stats.totalInternships],
          ["Active internships", stats.activeInternships],
          ["Completion pending", stats.completionPending],
        ].map(([label, value]) => (
          <div key={label}>
            <dt className="text-slate-500">{label}</dt>
            <dd className="font-bold">{value}</dd>
          </div>
        ))}
      </dl>
      <p className="mt-4 text-sm font-semibold text-blue-700">View Internship Completions →</p>
      <p className="mt-2 text-xs text-slate-500">
        Pending means the end date has passed and IIIC completion is outstanding. Active includes internships that have not started.
      </p>
    </Link>
  );
}
