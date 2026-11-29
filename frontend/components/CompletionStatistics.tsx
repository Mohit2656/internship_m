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
  const cards = [
    {
      id: "",
      label: "Total internships",
      value: stats.totalInternships,
      subtitle: "All recorded internships",
      colorClass: "text-slate-900",
      activeStyles: "ring-2 ring-blue-600 border-blue-500 bg-blue-50/90 shadow-sm",
      idleStyles: "border-slate-200 bg-white hover:border-slate-300 hover:bg-slate-50 shadow-xs",
      badgeColor: "bg-blue-100 text-blue-800",
      dotColor: "bg-blue-600",
    },
    {
      id: "COMPLETED",
      label: "Completed",
      value: stats.completedInternships,
      subtitle: "Officially approved by IIIC",
      colorClass: "text-emerald-700",
      activeStyles: "ring-2 ring-emerald-600 border-emerald-500 bg-emerald-100/80 shadow-sm",
      idleStyles: "border-emerald-200/80 bg-emerald-50/40 hover:border-emerald-300 hover:bg-emerald-50/80 shadow-xs",
      badgeColor: "bg-emerald-200/80 text-emerald-900",
      dotColor: "bg-emerald-600",
    },
    {
      id: "IN_PROGRESS",
      label: "Active internships",
      value: stats.activeInternships,
      subtitle: "Currently ongoing",
      colorClass: "text-blue-700",
      activeStyles: "ring-2 ring-blue-600 border-blue-500 bg-blue-100/80 shadow-sm",
      idleStyles: "border-sky-200/80 bg-sky-50/40 hover:border-sky-300 hover:bg-sky-50/80 shadow-xs",
      badgeColor: "bg-blue-200/80 text-blue-900",
      dotColor: "bg-blue-600",
    },
    {
      id: "COMPLETION_PENDING",
      label: "Completion pending",
      value: stats.completionPending,
      subtitle: "End date passed · Review needed",
      colorClass: "text-amber-700",
      activeStyles: "ring-2 ring-amber-600 border-amber-500 bg-amber-100/90 shadow-sm",
      idleStyles: "border-amber-200/90 bg-amber-50/50 hover:border-amber-300 hover:bg-amber-50/90 shadow-xs",
      badgeColor: "bg-amber-200/90 text-amber-950",
      dotColor: "bg-amber-600",
    },
  ];

  if (onSelectStatus) {
    return (
      <section className="mt-6 rounded-2xl border border-emerald-200 bg-white p-6 shadow-xs">
        <div className="flex flex-col sm:flex-row sm:items-baseline sm:justify-between gap-2">
          <div>
            <h2 className="text-lg font-bold text-slate-900">Internships Completed</h2>
            <p className="mt-1 text-3xl font-bold text-emerald-800">
              {stats.completedInternships}{" "}
              <span className="text-base font-normal text-slate-500">
                / {stats.totalInternships} internships · {stats.completionPercentage}%
              </span>
            </p>
          </div>
        </div>

        <div className="mt-3 h-2 w-full overflow-hidden rounded-full bg-slate-100">
          <div
            className="h-full rounded-full bg-emerald-600 transition-all duration-500"
            style={{ width: `${Math.min(100, Math.max(0, stats.completionPercentage))}%` }}
          />
        </div>

        <dl className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          {cards.map((card) => {
            const isSelected = selectedStatus === card.id;
            return (
              <button
                key={card.id || "all"}
                type="button"
                role="button"
                aria-pressed={isSelected}
                onClick={() => onSelectStatus(card.id)}
                className={`overview-summary-card completion-stat-card group relative flex flex-col justify-between rounded-xl border p-4 text-left transition-all ${
                  isSelected ? card.activeStyles : card.idleStyles
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <dt className="text-xs font-semibold tracking-wide text-slate-600 uppercase">
                    {card.label}
                  </dt>
                  {isSelected ? (
                    <span
                      className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-semibold ${card.badgeColor}`}
                    >
                      <span className={`h-1.5 w-1.5 rounded-full ${card.dotColor} animate-pulse`} />
                      Active
                    </span>
                  ) : (
                    <span className="text-[11px] font-medium text-slate-400 group-hover:text-slate-600">
                      Filter
                    </span>
                  )}
                </div>
                <dd className={`mt-2 text-2xl sm:text-3xl font-extrabold ${card.colorClass}`}>
                  {card.value}
                </dd>
                <p className="mt-1 text-xs text-slate-500">{card.subtitle}</p>
              </button>
            );
          })}
        </dl>
        <p className="mt-4 text-xs text-slate-500">
          Click any card above to filter the table. Pending means the end date has passed and IIIC completion is outstanding. Active includes internships that have not started.
        </p>
      </section>
    );
  }

  return (
    <Link
      href={`/admin/internship-completions?sessionId=${sessionId}`}
      className="mt-6 block rounded-2xl border border-emerald-200 bg-white p-6 hover:border-emerald-500 focus-visible:outline-2 focus-visible:outline-blue-600 shadow-xs transition-all"
    >
      <h2 className="text-lg font-bold text-slate-900">Internships Completed</h2>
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
          <div key={label} className="rounded-xl border border-slate-100 bg-slate-50/50 p-3">
            <dt className="text-xs font-semibold text-slate-500">{label}</dt>
            <dd className="mt-1 text-xl font-bold text-slate-900">{value}</dd>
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
