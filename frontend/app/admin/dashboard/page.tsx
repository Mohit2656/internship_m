"use client";

import Link from "next/link";
import { useEffect, useMemo, useRef, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { api } from "@/lib/api";
import { DashboardSummary } from "@/lib/dashboard";
import { AcademicSessionPicker } from "@/components/AcademicSessionPicker";
import { useAcademicSessions } from "@/lib/academic-sessions";
import { STUDENT_ACCOUNTS_CHANGED } from "@/lib/student-deletion";
import { CompletionPage } from "@/lib/internship-completion";
import { DashboardStudentList } from "@/components/DashboardStudentList";
import { OverviewDetailedTable } from "@/components/OverviewDetailedTable";
import {
  CompensationStats,
  ChartSlice,
  formatINR,
  formatCompactINR,
} from "@/lib/compensation";
import { CompensationPieChartModal, OverviewPieChartModal } from "@/components/CompensationPieChartModal";
import { CompensationStudentTable } from "@/components/CompensationStudentTable";

const currency = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 });
const percentage = (value: number, total: number) => (total ? `${Math.round((value / total) * 100)}%` : "0%");

export interface DashboardSelection {
  sectionId: string;
  categoryKey: string;
  label: string;
  count: number;
  params: Record<string, string | number | boolean | undefined>;
}

function Section({
  title,
  subtitle,
  children,
  onChartClick,
}: {
  title: string;
  subtitle?: string;
  children: React.ReactNode;
  onChartClick?: () => void;
}) {
  return (
    <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900 transition-colors">
      <div className="flex flex-wrap items-center justify-between gap-2 mb-1">
        <h2 className="text-lg font-bold text-slate-900 dark:text-slate-100">{title}</h2>
        {onChartClick && (
          <button
            type="button"
            aria-label={`View ${title} pie chart`}
            title={`View ${title} graphical breakdown`}
            onClick={onChartClick}
            className="section-chart-btn chart-btn compact-btn inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-2.5 py-1 text-xs font-semibold text-blue-600 hover:bg-blue-50 dark:border-slate-700 dark:bg-slate-800 dark:text-blue-400 dark:hover:bg-blue-950/40 shadow-2xs transition-colors"
          >
            <svg
              className="h-3.5 w-3.5"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
            >
              <path d="M21.21 15.89A10 10 0 1 1 8 2.83" />
              <path d="M22 12A10 10 0 0 0 12 2v10z" />
            </svg>
            <span>Section Chart</span>
          </button>
        )}
      </div>
      {subtitle && <p className="text-xs text-slate-500 dark:text-slate-400">{subtitle}</p>}
      {children}
    </section>
  );
}

function InteractiveSummaryCard({
  label,
  value,
  subtitle,
  tone = "slate",
  isSelected = false,
  onClick,
  onChartClick,
}: {
  label: string;
  value: number | string;
  subtitle?: string;
  tone?: "slate" | "blue" | "amber" | "emerald";
  isSelected?: boolean;
  onClick?: () => void;
  onChartClick?: () => void;
}) {
  const tones = {
    slate: "border-slate-200 bg-slate-50/70 hover:border-slate-300 hover:bg-slate-100/70 dark:border-slate-800 dark:bg-slate-850",
    blue: "border-blue-200 bg-blue-50/40 hover:border-blue-300 hover:bg-blue-50/70 dark:border-blue-900/40 dark:bg-blue-950/20",
    amber: "border-amber-200 bg-amber-50/50 hover:border-amber-300 hover:bg-amber-50/80 dark:border-amber-900/40 dark:bg-amber-950/20",
    emerald: "border-emerald-200 bg-emerald-50/50 hover:border-emerald-300 hover:bg-emerald-50/80 dark:border-emerald-900/40 dark:bg-emerald-950/20",
  };

  const activeStyles = "ring-2 ring-blue-600 border-blue-500 bg-blue-50/90 shadow-sm dark:bg-blue-950/40";

  return (
    <div
      role="button"
      tabIndex={0}
      aria-pressed={isSelected}
      onClick={onClick}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          onClick?.();
        }
      }}
      className={`overview-summary-card group relative flex flex-col justify-between rounded-2xl border p-5 transition-all text-left cursor-pointer ${
        isSelected ? activeStyles : tones[tone]
      }`}
    >
      <div className="flex items-start justify-between gap-2">
        <p className="text-xs font-bold uppercase tracking-[0.14em] text-slate-500 dark:text-slate-400">
          {label}
        </p>
        <div className="flex items-center gap-1.5">
          {isSelected && (
            <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-blue-700 dark:text-blue-400 mr-1">
              <span className="h-1.5 w-1.5 rounded-full bg-blue-600 animate-pulse" />
              Active
            </span>
          )}
          {onChartClick && (
            <button
              type="button"
              aria-label={`View ${label} pie chart`}
              title={`View ${label} distribution pie chart`}
              onClick={(e) => {
                e.stopPropagation();
                onChartClick();
              }}
              className="chart-btn compact-btn shrink-0 p-1.5 rounded-xl border border-slate-200 bg-white text-blue-600 hover:bg-blue-600 hover:text-white dark:border-slate-700 dark:bg-slate-800 dark:text-blue-400 dark:hover:bg-blue-600 dark:hover:text-white transition-all shadow-xs"
            >
              <svg
                className="h-3.5 w-3.5"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                <path d="M21.21 15.89A10 10 0 1 1 8 2.83" />
                <path d="M22 12A10 10 0 0 0 12 2v10z" />
              </svg>
            </button>
          )}
        </div>
      </div>
      <div className="mt-2">
        <p className="text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100">{value}</p>
        {subtitle && (
          <p className="mt-1 text-xs text-slate-500 dark:text-slate-400 line-clamp-1">{subtitle}</p>
        )}
      </div>
      <div className="mt-3 flex items-center gap-1 text-[11px] font-semibold text-blue-700 group-hover:underline dark:text-blue-400">
        <span>{isSelected ? "Hide detailed table" : "View detailed table"}</span>
        <span>→</span>
      </div>
    </div>
  );
}

function CompensationMetricCard({
  label,
  value,
  subtitle,
  isSelected,
  tone = "blue",
  onClick,
  onChartClick,
}: {
  label: string;
  value: string;
  subtitle: string;
  isSelected: boolean;
  tone?: "blue" | "emerald" | "amber" | "slate";
  onClick: () => void;
  onChartClick: () => void;
}) {
  const tones = {
    slate: "border-slate-200 bg-slate-50/70 hover:border-slate-300 hover:bg-slate-100/70 dark:border-slate-800 dark:bg-slate-850",
    blue: "border-blue-200 bg-blue-50/40 hover:border-blue-300 hover:bg-blue-50/70 dark:border-blue-900/40 dark:bg-blue-950/20",
    amber: "border-amber-200 bg-amber-50/50 hover:border-amber-300 hover:bg-amber-50/80 dark:border-amber-900/40 dark:bg-amber-950/20",
    emerald: "border-emerald-200 bg-emerald-50/50 hover:border-emerald-300 hover:bg-emerald-50/80 dark:border-emerald-900/40 dark:bg-emerald-950/20",
  };
  const activeStyles = "ring-2 ring-blue-600 border-blue-500 bg-blue-50/90 shadow-sm dark:bg-blue-950/40";

  return (
    <div
      role="button"
      tabIndex={0}
      aria-pressed={isSelected}
      onClick={onClick}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          onClick();
        }
      }}
      className={`group relative flex flex-col justify-between rounded-2xl border p-5 transition-all cursor-pointer text-left ${
        isSelected ? activeStyles : tones[tone]
      }`}
    >
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-bold uppercase tracking-[0.14em] text-slate-500 dark:text-slate-400">
            {label}
          </p>
          {isSelected && (
            <span className="mt-1 inline-flex items-center gap-1 text-[11px] font-semibold text-blue-700 dark:text-blue-400">
              <span className="h-1.5 w-1.5 rounded-full bg-blue-600 animate-pulse" />
              Viewing Records
            </span>
          )}
        </div>
        <button
          type="button"
          aria-label={`View ${label} pie chart`}
          title={`View ${label} distribution pie chart`}
          onClick={(e) => {
            e.stopPropagation();
            onChartClick();
          }}
          className="shrink-0 p-1.5 rounded-xl border border-slate-200 bg-white text-blue-600 hover:bg-blue-600 hover:text-white dark:border-slate-700 dark:bg-slate-800 dark:text-blue-400 dark:hover:bg-blue-600 dark:hover:text-white transition-all shadow-xs"
        >
          <svg
            className="h-4 w-4"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
          >
            <path d="M21.21 15.89A10 10 0 1 1 8 2.83" />
            <path d="M22 12A10 10 0 0 0 12 2v10z" />
          </svg>
        </button>
      </div>

      <div className="mt-3">
        <p className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
          {value}
        </p>
        <p className="mt-1 text-xs text-slate-500 dark:text-slate-400 line-clamp-1">
          {subtitle}
        </p>
      </div>

      <div className="mt-3 flex items-center gap-1 text-[11px] font-semibold text-blue-700 group-hover:underline dark:text-blue-400">
        <span>{isSelected ? "Hide student table" : "View student table"}</span>
        <span>→</span>
      </div>
    </div>
  );
}

export default function AdminDashboard() {
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [error, setError] = useState("");
  const session = useAcademicSessions();
  const [accountRefresh, setAccountRefresh] = useState(0);
  const prevSessionRef = useRef<number | null>(null);

  useEffect(() => {
    const refresh = () => setAccountRefresh((value) => value + 1);
    const storage = (event: StorageEvent) => {
      if (event.key === STUDENT_ACCOUNTS_CHANGED) refresh();
    };
    window.addEventListener(STUDENT_ACCOUNTS_CHANGED, refresh);
    window.addEventListener("storage", storage);
    return () => {
      window.removeEventListener(STUDENT_ACCOUNTS_CHANGED, refresh);
      window.removeEventListener("storage", storage);
    };
  }, []);

  const [completions, setCompletions] = useState<CompletionPage | null>(null);
  const [compStats, setCompStats] = useState<CompensationStats | null>(null);
  const [overviewCharts, setOverviewCharts] = useState<Record<string, ChartSlice[]>>({});

  const [activeSelection, setActiveSelection] = useState<DashboardSelection | null>(() => {
    if (typeof window !== "undefined") {
      const urlParams = new URLSearchParams(window.location.search);
      const cat = urlParams.get("category");
      if (cat === "TOTAL") return { sectionId: "student-overview", categoryKey: "TOTAL", label: "Total students", count: 0, params: {} };
      if (cat === "PROFILE_COMPLETE") return { sectionId: "student-overview", categoryKey: "PROFILE_COMPLETE", label: "Profile complete", count: 0, params: { profileStatus: "COMPLETE" } };
      if (cat === "PROFILE_INCOMPLETE") return { sectionId: "student-overview", categoryKey: "PROFILE_INCOMPLETE", label: "Profile incomplete", count: 0, params: { profileStatus: "INCOMPLETE" } };
    }
    return null;
  });

  const [chartModal, setChartModal] = useState<{
    isOpen: boolean;
    title: string;
    metricLabel: string;
    metricValue: string | number;
    subtitle?: string;
    slices: ChartSlice[];
  }>({
    isOpen: false,
    title: "",
    metricLabel: "",
    metricValue: "",
    slices: [],
  });

  const activeSessionName = useMemo(() => {
    if (!session.sessions || !session.selected) return "Active Session";
    const found = session.sessions.find((s) => s.id === session.selected);
    return found ? found.name : "Active Session";
  }, [session.sessions, session.selected]);

  useEffect(() => {
    if (prevSessionRef.current !== session.selected) {
      setSummary(null);
      setCompletions(null);
      setCompStats(null);
      setActiveSelection(null);
      prevSessionRef.current = session.selected;
    }
    setError("");
    if (!session.selected) return;
    const controller = new AbortController();
    Promise.all([
      api.get<DashboardSummary>("/admin/dashboard/summary", { params: { sessionId: session.selected }, signal: controller.signal }),
      api.get<CompletionPage>("/admin/internship-completions", { params: { sessionId: session.selected }, signal: controller.signal }),
      api.get<CompensationStats>("/admin/dashboard/compensation-stats", { params: { sessionId: session.selected }, signal: controller.signal }),
      api.get<Record<string, ChartSlice[]>>("/admin/dashboard/overview-charts", { params: { sessionId: session.selected }, signal: controller.signal }),
    ])
      .then(([dashboard, completion, compensation, charts]) => {
        setSummary(dashboard.data);
        setCompletions(completion.data);
        setCompStats(compensation.data);
        setOverviewCharts(charts.data || {});
      })
      .catch((err) => {
        if (!controller.signal.aborted) {
          const detail = err?.response?.data?.message || err?.message || "Unable to load statistics for this academic session.";
          setError(detail);
        }
      });
    return () => controller.abort();
  }, [session.selected, accountRefresh]);

  const handleSelectCategory = (selection: DashboardSelection) => {
    const isSame = activeSelection?.sectionId === selection.sectionId && activeSelection?.categoryKey === selection.categoryKey;
    const next = isSame ? null : selection;
    setActiveSelection(next);
    if (typeof window !== "undefined") {
      const url = new URL(window.location.href);
      if (next) {
        url.searchParams.set("category", next.categoryKey);
        url.searchParams.set("section", next.sectionId);
      } else {
        url.searchParams.delete("category");
        url.searchParams.delete("section");
      }
      window.history.replaceState(null, "", url.toString());
    }
  };

  const handleOpenChart = (chartKey: string, title: string, metricLabel: string, metricValue: string | number, subtitle?: string) => {
    const slices = overviewCharts[chartKey] || compStats?.chartDistributions?.[chartKey] || [];
    setChartModal({
      isOpen: true,
      title,
      metricLabel,
      metricValue,
      subtitle,
      slices,
    });
  };

  // Section Card Definitions
  const studentOverviewCards = summary
    ? [
        { key: "TOTAL", label: "Total students", count: summary.students.total, tone: "blue" as const, subtitle: "All students in session", params: {} },
        { key: "PROFILE_COMPLETE", label: "Profile complete", count: summary.students.profileComplete, tone: "emerald" as const, subtitle: "Completed student profiles", params: { profileStatus: "COMPLETE" } },
        { key: "PROFILE_INCOMPLETE", label: "Profile incomplete", count: summary.students.profileIncomplete, tone: "amber" as const, subtitle: "Incomplete student profiles", params: { profileStatus: "INCOMPLETE" } },
      ]
    : [];

  const internshipProgressCards = summary
    ? [
        { key: "SECURED", label: "Internship secured", count: summary.internshipProgress.secured, tone: "blue" as const, subtitle: "Internship onboarding secured", params: { internshipSecured: true } },
        { key: "NOT_SECURED", label: "Not secured", count: summary.internshipProgress.notSecured, tone: "amber" as const, subtitle: "No internship secured yet", params: { internshipSecured: false } },
        { key: "DOCUMENTS_PENDING", label: "Documents pending", count: summary.internshipProgress.documentsPending, tone: "amber" as const, subtitle: "Awaiting student/mentor documents", params: { attention: "DOCUMENTS_PENDING" } },
        { key: "DOCUMENTS_COMPLETE", label: "Documents complete", count: summary.internshipProgress.documentsComplete, tone: "emerald" as const, subtitle: "All onboarding docs approved", params: { internshipStatus: "DOCUMENTS_COMPLETE" } },
        { key: "DIARY_ISSUED", label: "Diary issued", count: summary.internshipProgress.diaryIssued, tone: "emerald" as const, subtitle: "Internship diary officially issued", params: { internshipStatus: "DIARY_ISSUED" } },
        { key: "REGISTRATION_COMPLETE", label: "Registration complete", count: summary.internshipProgress.detailsComplete, tone: "emerald" as const, subtitle: "Full registration details finalized", params: { internshipStatus: "INTERNSHIP_DETAILS_COMPLETE" } },
      ]
    : [];

  const attentionItems = summary
    ? [
        { key: "ATTENTION_PROFILE_INCOMPLETE", label: "Profile Incomplete", count: summary.attention.profileIncomplete, params: { attention: "PROFILE_INCOMPLETE" } },
        { key: "ATTENTION_NOT_SECURED", label: "Internship Not Secured", count: summary.attention.internshipNotSecured, params: { attention: "INTERNSHIP_NOT_SECURED" } },
        { key: "ATTENTION_DOCUMENTS_PENDING", label: "Documents Pending", count: summary.attention.documentsPending, params: { attention: "DOCUMENTS_PENDING" } },
        { key: "ATTENTION_DIARY_PENDING", label: "Diary Pending", count: summary.attention.diaryPending, params: { attention: "DIARY_PENDING" } },
        { key: "ATTENTION_DETAILS_PENDING", label: "Internship Details Pending", count: summary.attention.internshipDetailsPending, params: { attention: "INTERNSHIP_DETAILS_PENDING" } },
      ]
    : [];

  const lifecycleItems = summary
    ? [
        { key: "LIFECYCLE_PROFILE_COMPLETE", label: "Profile complete", count: summary.students.profileComplete, params: { profileStatus: "COMPLETE" } },
        { key: "LIFECYCLE_INTERNSHIP_SECURED", label: "Internship secured", count: summary.internshipProgress.secured, params: { internshipSecured: true } },
        { key: "LIFECYCLE_DOCUMENTS_COMPLETE", label: "Documents complete", count: summary.internshipProgress.documentsComplete, params: { internshipStatus: "DOCUMENTS_COMPLETE" } },
        { key: "LIFECYCLE_DIARY_ISSUED", label: "Diary issued", count: summary.internshipProgress.diaryIssued, params: { internshipStatus: "DIARY_ISSUED" } },
        { key: "LIFECYCLE_REGISTRATION_COMPLETE", label: "Registration complete", count: summary.internshipProgress.detailsComplete, params: { internshipStatus: "INTERNSHIP_DETAILS_COMPLETE" } },
      ]
    : [];

  const outcomeCards = summary
    ? [
        { key: "PAID", label: "Paid internships", value: summary.stipend.paid, count: summary.stipend.paid, tone: "emerald" as const, subtitle: "Internships with stipend > 0", params: { paid: true } },
        { key: "UNPAID", label: "Unpaid internships", value: summary.stipend.unpaid, count: summary.stipend.unpaid, tone: "slate" as const, subtitle: "Internships with 0 stipend", params: { paid: false } },
        { key: "FTE_YES", label: "Full-time opportunity — yes", value: summary.fullTimeEmployment.yes, count: summary.fullTimeEmployment.yes, tone: "emerald" as const, subtitle: "Confirmed full-time placement offer", params: { fullTimeEmploymentOffered: true } },
        { key: "FTE_NO", label: "Full-time opportunity — no", value: summary.fullTimeEmployment.no, count: summary.fullTimeEmployment.no, tone: "slate" as const, subtitle: "No full-time placement offer", params: { fullTimeEmploymentOffered: false } },
      ]
    : [];

  const stipendCards = compStats
    ? [
        {
          key: "TOTAL_STIPEND",
          chartKey: "totalStipend",
          label: "Total Stipend",
          displayValue: formatINR(compStats.totalStipend),
          subtitle: `${compStats.stipendStudentsCount} students receiving stipends`,
          tone: "blue" as const,
        },
        {
          key: "HIGHEST_STIPEND",
          chartKey: "highestStipend",
          label: "Highest Stipend",
          displayValue: formatINR(compStats.highestStipend),
          subtitle: "Peak monthly stipend in session",
          tone: "emerald" as const,
        },
        {
          key: "LOWEST_STIPEND",
          chartKey: "lowestStipend",
          label: "Lowest Stipend",
          displayValue: compStats.lowestStipend > 0 ? formatINR(compStats.lowestStipend) : "—",
          subtitle: "Excluding unpaid internships",
          tone: "amber" as const,
        },
      ]
    : [];

  const ppoCards = compStats
    ? [
        {
          key: "PPO_STUDENTS",
          chartKey: "ppoStudents",
          label: "Students with PPO Offers",
          displayValue: String(compStats.ppoStudentsCount),
          subtitle: "Unique students with PPO offers",
          tone: "blue" as const,
        },
        {
          key: "TOTAL_PPO_PACKAGE",
          chartKey: "totalPpoPackage",
          label: "Total PPO Package",
          displayValue: compStats.totalPpoPackage > 0 ? formatCompactINR(compStats.totalPpoPackage) : "—",
          subtitle: `Cumulative: ${formatINR(compStats.totalPpoPackage)}`,
          tone: "emerald" as const,
        },
        {
          key: "HIGHEST_PPO_PACKAGE",
          chartKey: "highestPpoPackage",
          label: "Highest PPO Package",
          displayValue: compStats.highestPpoPackage > 0 ? formatCompactINR(compStats.highestPpoPackage) : "—",
          subtitle: `Peak: ${formatINR(compStats.highestPpoPackage)}`,
          tone: "emerald" as const,
        },
        {
          key: "LOWEST_PPO_PACKAGE",
          chartKey: "lowestPpoPackage",
          label: "Lowest PPO Package",
          displayValue: compStats.lowestPpoPackage > 0 ? formatCompactINR(compStats.lowestPpoPackage) : "—",
          subtitle: `Minimum: ${formatINR(compStats.lowestPpoPackage)}`,
          tone: "amber" as const,
        },
        {
          key: "AVERAGE_PPO_PACKAGE",
          chartKey: "averagePpoPackage",
          label: "Average PPO Package",
          displayValue: compStats.averagePpoPackage > 0 ? formatCompactINR(compStats.averagePpoPackage) : "—",
          subtitle: `Average: ${formatINR(compStats.averagePpoPackage)}`,
          tone: "blue" as const,
        },
      ]
    : [];

  return (
    <ProtectedRoute role="ADMIN">
      <AppFrame>
        <main className="mx-auto max-w-7xl px-5 py-8 sm:px-8 sm:py-10">
          <p className="text-sm font-semibold text-blue-700">III Cell workspace</p>
          <div className="mt-2">
            <h1 className="text-3xl font-bold tracking-tight text-slate-950 dark:text-slate-100">
              Internship Monitoring Dashboard
            </h1>
            <p className="mt-2 text-slate-600 dark:text-slate-400">
              Real-time statistical analytics, interactive student records, and graphical breakdowns strictly scoped to the active academic session.
            </p>
          </div>

          <div className="mt-5 flex flex-wrap items-center justify-between gap-4">
            <AcademicSessionPicker sessions={session.sessions} selected={session.selected} onChange={session.setSelected} />
          </div>

          {session.error && <p role="alert" className="mt-4 text-sm text-red-700">{session.error}</p>}
          {error && (
            <div className="mt-7 flex items-center justify-between rounded-xl bg-red-50 p-4 text-sm text-red-700 border border-red-200">
              <p>{error}</p>
              <button
                type="button"
                onClick={() => setAccountRefresh((v) => v + 1)}
                className="ml-4 rounded-lg bg-red-100 px-3 py-1.5 text-xs font-semibold text-red-800 hover:bg-red-200 transition-colors"
              >
                Retry
              </button>
            </div>
          )}

          {!summary && !error && session.selected && (
            <p className="mt-8 rounded-2xl border border-slate-200 bg-white p-8 text-slate-500">Loading dashboard…</p>
          )}

          {!session.selected && (
            <p className="mt-8 rounded-2xl border border-slate-200 bg-white p-8 text-slate-500">Select an academic session to view dashboard metrics.</p>
          )}

          {summary && (
            <div className="mt-8 space-y-6">
              {/* SECTION 1: Student Overview */}
              <Section title="Student overview"
                subtitle="Enrolled student counts and profile completion statuses in this session."
                onChartClick={() => handleOpenChart("TOTAL", "Student Overview", "Total Students", summary.students.total, "Profile status breakdown for enrolled students.")}
              >
                <div className="mt-5 grid gap-4 sm:grid-cols-3">
                  {studentOverviewCards.map((card) => {
                    const isSelected = activeSelection?.sectionId === "student-overview" && activeSelection?.categoryKey === card.key;
                    return (
                      <InteractiveSummaryCard
                        key={card.key}
                        label={card.label}
                        value={card.count}
                        subtitle={card.subtitle}
                        tone={card.tone}
                        isSelected={isSelected}
                        onClick={() =>
                          handleSelectCategory({
                            sectionId: "student-overview",
                            categoryKey: card.key,
                            label: card.label,
                            count: card.count,
                            params: card.params,
                          })
                        }
                        onChartClick={() =>
                          handleOpenChart(
                            card.key,
                            card.label,
                            card.label,
                            card.count,
                            `${card.label} distribution breakdown.`
                          )
                        }
                      />
                    );
                  })}
                </div>
                {activeSelection?.sectionId === "student-overview" && (
                  <OverviewDetailedTable
                    title={activeSelection.label}
                    category={activeSelection.categoryKey}
                    sessionId={session.selected}
                    sessionName={activeSessionName}
                    onClose={() => handleSelectCategory(activeSelection)}
                  />
                )}
              </Section>

              {/* SECTION 2: Internship Progress */}
              <Section title="Internship progress"
                subtitle="Metrics reflect unique student progression through onboarding stages."
                onChartClick={() => handleOpenChart("SECURED", "Internship Progress", "Total Secured", summary.internshipProgress.secured, "Stage-by-stage distribution of secured internships.")}
              >
                <div className="mt-5 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                  {internshipProgressCards.map((card) => {
                    const isSelected = activeSelection?.sectionId === "internship-progress" && activeSelection?.categoryKey === card.key;
                    return (
                      <InteractiveSummaryCard
                        key={card.key}
                        label={card.label}
                        value={card.count}
                        subtitle={card.subtitle}
                        tone={card.tone}
                        isSelected={isSelected}
                        onClick={() =>
                          handleSelectCategory({
                            sectionId: "internship-progress",
                            categoryKey: card.key,
                            label: card.label,
                            count: card.count,
                            params: card.params,
                          })
                        }
                        onChartClick={() =>
                          handleOpenChart(
                            card.key,
                            card.label,
                            card.label,
                            card.count,
                            `${card.label} stage breakdown.`
                          )
                        }
                      />
                    );
                  })}
                </div>
                <p className="mt-4 text-xs text-slate-500">Metrics reflect unique students enrolled in the selected academic session.</p>
                {activeSelection?.sectionId === "internship-progress" && (
                  <OverviewDetailedTable
                    title={activeSelection.label}
                    category={activeSelection.categoryKey}
                    sessionId={session.selected}
                    sessionName={activeSessionName}
                    onClose={() => handleSelectCategory(activeSelection)}
                  />
                )}
              </Section>

              {/* SECTION 3: Students Requiring Attention */}
              <Section title="Students requiring attention"
                subtitle="Select any actionable issue below to inspect affected records, or click the chart icon for breakdown."
                onChartClick={() => handleOpenChart("ATTENTION", "Attention Requirements", "Total Attention", summary.attention.profileIncomplete + summary.attention.internshipNotSecured + summary.attention.documentsPending + summary.attention.diaryPending + summary.attention.internshipDetailsPending, "Breakdown of all actionable bottlenecks.")}
              >
                <div className="mt-4 divide-y divide-slate-100 dark:divide-slate-800">
                  {attentionItems.map((item) => {
                    const isSelected = activeSelection?.sectionId === "students-requiring-attention" && activeSelection?.categoryKey === item.key;
                    return (
                      <div
                        key={item.key}
                        className={`dashboard-interactive-btn flex items-center justify-between gap-4 py-3.5 px-3 rounded-xl transition-all ${
                          isSelected ? "ring-2 ring-blue-600 border-blue-500 bg-blue-50/90 shadow-sm dark:bg-blue-950/40" : "hover:bg-slate-50/80 dark:hover:bg-slate-800/60"
                        }`}
                      >
                        <button
                          type="button"
                          role="button"
                          aria-pressed={isSelected}
                          onClick={() =>
                            handleSelectCategory({
                              sectionId: "students-requiring-attention",
                              categoryKey: item.key,
                              label: item.label,
                              count: item.count,
                              params: item.params,
                            })
                          }
                          className="dashboard-item-btn flex flex-1 items-center justify-between text-left"
                        >
                          <span className="font-medium text-slate-800 dark:text-slate-200">{item.label}</span>
                          <div className="flex items-center gap-2">
                            {isSelected && <span className="text-[11px] font-semibold text-blue-700 dark:text-blue-400">● Selected</span>}
                            <span className="rounded-full bg-amber-50 px-3 py-1 text-sm font-bold text-amber-800 dark:bg-amber-950/50 dark:text-amber-300">
                              {item.count}
                            </span>
                          </div>
                        </button>
                        <button
                          type="button"
                          aria-label={`View ${item.label} pie chart`}
                          title={`View ${item.label} pie chart`}
                          onClick={() => handleOpenChart(item.key, item.label, item.label, item.count, `${item.label} distribution breakdown.`)}
                          className="dashboard-chart-btn chart-btn compact-btn shrink-0 p-1.5 rounded-xl border border-slate-200 bg-white text-blue-600 hover:bg-blue-600 hover:text-white dark:border-slate-700 dark:bg-slate-800 dark:text-blue-400 dark:hover:bg-blue-600 dark:hover:text-white transition-all shadow-xs"
                        >
                          <svg className="h-3.5 w-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                            <path d="M21.21 15.89A10 10 0 1 1 8 2.83" />
                            <path d="M22 12A10 10 0 0 0 12 2v10z" />
                          </svg>
                        </button>
                      </div>
                    );
                  })}
                </div>
                {activeSelection?.sectionId === "students-requiring-attention" && (
                  <OverviewDetailedTable
                    title={activeSelection.label}
                    category={activeSelection.categoryKey}
                    sessionId={session.selected}
                    sessionName={activeSessionName}
                    onClose={() => handleSelectCategory(activeSelection)}
                  />
                )}
              </Section>

              {/* SECTION 4: Lifecycle Progress */}
              <Section title="Lifecycle progress"
                subtitle="Click any workflow stage to inspect matching students, or view overall pipeline completion."
                onChartClick={() => handleOpenChart("LIFECYCLE_PROGRESS", "Lifecycle Pipeline Distribution", "Active Students", summary.students.total, "Distribution across all student lifecycle milestones.")}
              >
                <div className="mt-5 space-y-3">
                  {lifecycleItems.map((item) => {
                    const isSelected = activeSelection?.sectionId === "lifecycle-progress" && activeSelection?.categoryKey === item.key;
                    return (
                      <div
                        key={item.key}
                        className={`dashboard-interactive-btn flex items-center justify-between gap-3 w-full p-3 rounded-xl border transition-all text-left ${
                          isSelected ? "ring-2 ring-blue-600 border-blue-500 bg-blue-50/90 shadow-sm dark:bg-blue-950/40" : "border-slate-200 bg-white hover:bg-slate-50/80 dark:border-slate-800 dark:bg-slate-900 dark:hover:bg-slate-850"
                        }`}
                      >
                        <button
                          type="button"
                          role="button"
                          aria-pressed={isSelected}
                          onClick={() =>
                            handleSelectCategory({
                              sectionId: "lifecycle-progress",
                              categoryKey: item.key,
                              label: item.label,
                              count: item.count,
                              params: item.params,
                            })
                          }
                          className="dashboard-item-btn flex-1 text-left"
                        >
                          <div className="flex justify-between gap-5 text-sm">
                            <span className="font-medium text-slate-700 dark:text-slate-300">{item.label}</span>
                            <span className="font-semibold text-slate-900 dark:text-slate-100">
                              {item.count}{" "}
                              <span className="font-normal text-slate-500 dark:text-slate-400">
                                ({percentage(item.count, summary.students.total)})
                              </span>
                            </span>
                          </div>
                          <div className="mt-1.5 h-2.5 overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800">
                            <div
                              className="h-full rounded-full bg-blue-600"
                              style={{ width: `${summary.students.total ? (item.count / summary.students.total) * 100 : 0}%` }}
                            />
                          </div>
                        </button>
                        <button
                          type="button"
                          aria-label={`View ${item.label} pie chart`}
                          title={`View ${item.label} pie chart`}
                          onClick={() => handleOpenChart("LIFECYCLE_PROGRESS", item.label, item.label, item.count, `${item.label} pipeline completion.`)}
                          className="dashboard-chart-btn chart-btn compact-btn shrink-0 p-1.5 rounded-xl border border-slate-200 bg-white text-blue-600 hover:bg-blue-600 hover:text-white dark:border-slate-700 dark:bg-slate-800 dark:text-blue-400 dark:hover:bg-blue-600 dark:hover:text-white transition-all shadow-xs"
                        >
                          <svg className="h-3.5 w-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                            <path d="M21.21 15.89A10 10 0 1 1 8 2.83" />
                            <path d="M22 12A10 10 0 0 0 12 2v10z" />
                          </svg>
                        </button>
                      </div>
                    );
                  })}
                </div>
                {activeSelection?.sectionId === "lifecycle-progress" && (
                  <OverviewDetailedTable
                    title={activeSelection.label}
                    category={activeSelection.categoryKey}
                    sessionId={session.selected}
                    sessionName={activeSessionName}
                    onClose={() => handleSelectCategory(activeSelection)}
                  />
                )}
              </Section>

              {/* SECTIONS 5, 6, 7: Internship Source, Company Type, Internship Mode */}
              <div className="grid gap-6 lg:grid-cols-3">
                {/* SECTION 5: Internship Source */}
                <Section title="Internship source"
                  subtitle="Click a source category to view enrolled students."
                  onChartClick={() => handleOpenChart("INTERNSHIP_SOURCE", "Internship Source Distribution", "Total Sourced", summary.sources.reduce((a, b) => a + b.count, 0), "Breakdown by CDC, Department, or Self-sourcing.")}
                >
                  <div className="mt-4 space-y-2">
                    {summary.sources.map((item) => {
                      const isSelected = activeSelection?.sectionId === "internship-source" && activeSelection?.categoryKey === item.value;
                      const max = Math.max(...summary.sources.map((s) => s.count), 1);
                      return (
                        <div
                          key={item.value}
                          className={`dashboard-interactive-btn flex items-center justify-between gap-3 w-full p-3 rounded-xl border transition-all text-left ${
                            isSelected ? "ring-2 ring-blue-600 border-blue-500 bg-blue-50/90 shadow-sm dark:bg-blue-950/40" : "border-slate-200 bg-white hover:bg-slate-50/80 dark:border-slate-800 dark:bg-slate-900 dark:hover:bg-slate-850"
                          }`}
                        >
                          <button
                            type="button"
                            role="button"
                            aria-pressed={isSelected}
                            onClick={() =>
                              handleSelectCategory({
                                sectionId: "internship-source",
                                categoryKey: item.value,
                                label: `Source: ${item.label}`,
                                count: item.count,
                                params: { internshipSource: item.value },
                              })
                            }
                            className="dashboard-item-btn flex-1 text-left"
                          >
                            <div className="flex justify-between gap-4 text-sm">
                              <span className="font-medium text-slate-700 dark:text-slate-300">{item.label}</span>
                              <span className="font-semibold text-slate-900 dark:text-slate-100">{item.count}</span>
                            </div>
                            <div className="mt-1.5 h-2 overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800">
                              <div className="h-full rounded-full bg-blue-600" style={{ width: `${(item.count / max) * 100}%` }} />
                            </div>
                          </button>
                          <button
                            type="button"
                            aria-label={`View Source: ${item.label} pie chart`}
                            title={`View Source: ${item.label} pie chart`}
                            onClick={() => handleOpenChart("INTERNSHIP_SOURCE", `Source: ${item.label}`, item.label, item.count, `${item.label} source distribution.`)}
                            className="dashboard-chart-btn chart-btn compact-btn shrink-0 p-1.5 rounded-xl border border-slate-200 bg-white text-blue-600 hover:bg-blue-600 hover:text-white dark:border-slate-700 dark:bg-slate-800 dark:text-blue-400 dark:hover:bg-blue-600 dark:hover:text-white transition-all shadow-xs"
                          >
                            <svg className="h-3.5 w-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                              <path d="M21.21 15.89A10 10 0 1 1 8 2.83" />
                              <path d="M22 12A10 10 0 0 0 12 2v10z" />
                            </svg>
                          </button>
                        </div>
                      );
                    })}
                  </div>
                  {activeSelection?.sectionId === "internship-source" && (
                    <OverviewDetailedTable
                      title={activeSelection.label}
                      category={activeSelection.categoryKey}
                      sessionId={session.selected}
                      sessionName={activeSessionName}
                      onClose={() => handleSelectCategory(activeSelection)}
                    />
                  )}
                </Section>

                {/* SECTION 6: Company Type */}
                <Section title="Company type"
                  subtitle="Click a company classification to view students."
                  onChartClick={() => handleOpenChart("COMPANY_TYPE", "Company Type Distribution", "Total Internships", summary.companyTypes.reduce((a, b) => a + b.count, 0), "Breakdown across IT, Manufacturing, Core, and Others.")}
                >
                  <div className="mt-4 space-y-2">
                    {summary.companyTypes.map((item) => {
                      const isSelected = activeSelection?.sectionId === "company-type" && activeSelection?.categoryKey === item.value;
                      const max = Math.max(...summary.companyTypes.map((s) => s.count), 1);
                      return (
                        <div
                          key={item.value}
                          className={`dashboard-interactive-btn flex items-center justify-between gap-3 w-full p-3 rounded-xl border transition-all text-left ${
                            isSelected ? "ring-2 ring-blue-600 border-blue-500 bg-blue-50/90 shadow-sm dark:bg-blue-950/40" : "border-slate-200 bg-white hover:bg-slate-50/80 dark:border-slate-800 dark:bg-slate-900 dark:hover:bg-slate-850"
                          }`}
                        >
                          <button
                            type="button"
                            role="button"
                            aria-pressed={isSelected}
                            onClick={() =>
                              handleSelectCategory({
                                sectionId: "company-type",
                                categoryKey: item.value,
                                label: `Company Type: ${item.label}`,
                                count: item.count,
                                params: { companyType: item.value },
                              })
                            }
                            className="dashboard-item-btn flex-1 text-left"
                          >
                            <div className="flex justify-between gap-4 text-sm">
                              <span className="font-medium text-slate-700 dark:text-slate-300">{item.label}</span>
                              <span className="font-semibold text-slate-900 dark:text-slate-100">{item.count}</span>
                            </div>
                            <div className="mt-1.5 h-2 overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800">
                              <div className="h-full rounded-full bg-blue-600" style={{ width: `${(item.count / max) * 100}%` }} />
                            </div>
                          </button>
                          <button
                            type="button"
                            aria-label={`View Company Type: ${item.label} pie chart`}
                            title={`View Company Type: ${item.label} pie chart`}
                            onClick={() => handleOpenChart("COMPANY_TYPE", `Company Type: ${item.label}`, item.label, item.count, `${item.label} industry distribution.`)}
                            className="dashboard-chart-btn chart-btn compact-btn shrink-0 p-1.5 rounded-xl border border-slate-200 bg-white text-blue-600 hover:bg-blue-600 hover:text-white dark:border-slate-700 dark:bg-slate-800 dark:text-blue-400 dark:hover:bg-blue-600 dark:hover:text-white transition-all shadow-xs"
                          >
                            <svg className="h-3.5 w-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                              <path d="M21.21 15.89A10 10 0 1 1 8 2.83" />
                              <path d="M22 12A10 10 0 0 0 12 2v10z" />
                            </svg>
                          </button>
                        </div>
                      );
                    })}
                  </div>
                  {activeSelection?.sectionId === "company-type" && (
                    <OverviewDetailedTable
                      title={activeSelection.label}
                      category={activeSelection.categoryKey}
                      sessionId={session.selected}
                      sessionName={activeSessionName}
                      onClose={() => handleSelectCategory(activeSelection)}
                    />
                  )}
                </Section>

                {/* SECTION 7: Internship Mode */}
                <Section title="Internship mode"
                  subtitle="Click an internship mode to view students."
                  onChartClick={() => handleOpenChart("INTERNSHIP_MODE", "Internship Mode Distribution", "Total Internships", summary.internshipModes.reduce((a, b) => a + b.count, 0), "Distribution across Office Reporting, Hybrid, Online, and College.")}
                >
                  <div className="mt-4 space-y-2">
                    {summary.internshipModes.map((item) => {
                      const isSelected = activeSelection?.sectionId === "internship-mode" && activeSelection?.categoryKey === item.value;
                      const max = Math.max(...summary.internshipModes.map((s) => s.count), 1);
                      return (
                        <div
                          key={item.value}
                          className={`dashboard-interactive-btn flex items-center justify-between gap-3 w-full p-3 rounded-xl border transition-all text-left ${
                            isSelected ? "ring-2 ring-blue-600 border-blue-500 bg-blue-50/90 shadow-sm dark:bg-blue-950/40" : "border-slate-200 bg-white hover:bg-slate-50/80 dark:border-slate-800 dark:bg-slate-900 dark:hover:bg-slate-850"
                          }`}
                        >
                          <button
                            type="button"
                            role="button"
                            aria-pressed={isSelected}
                            onClick={() =>
                              handleSelectCategory({
                                sectionId: "internship-mode",
                                categoryKey: item.value,
                                label: `Mode: ${item.label}`,
                                count: item.count,
                                params: { internshipMode: item.value },
                              })
                            }
                            className="dashboard-item-btn flex-1 text-left"
                          >
                            <div className="flex justify-between gap-4 text-sm">
                              <span className="font-medium text-slate-700 dark:text-slate-300">{item.label}</span>
                              <span className="font-semibold text-slate-900 dark:text-slate-100">{item.count}</span>
                            </div>
                            <div className="mt-1.5 h-2 overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800">
                              <div className="h-full rounded-full bg-blue-600" style={{ width: `${(item.count / max) * 100}%` }} />
                            </div>
                          </button>
                          <button
                            type="button"
                            aria-label={`View Mode: ${item.label} pie chart`}
                            title={`View Mode: ${item.label} pie chart`}
                            onClick={() => handleOpenChart("INTERNSHIP_MODE", `Mode: ${item.label}`, item.label, item.count, `${item.label} mode distribution.`)}
                            className="dashboard-chart-btn chart-btn compact-btn shrink-0 p-1.5 rounded-xl border border-slate-200 bg-white text-blue-600 hover:bg-blue-600 hover:text-white dark:border-slate-700 dark:bg-slate-800 dark:text-blue-400 dark:hover:bg-blue-600 dark:hover:text-white transition-all shadow-xs"
                          >
                            <svg className="h-3.5 w-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                              <path d="M21.21 15.89A10 10 0 1 1 8 2.83" />
                              <path d="M22 12A10 10 0 0 0 12 2v10z" />
                            </svg>
                          </button>
                        </div>
                      );
                    })}
                  </div>
                  {activeSelection?.sectionId === "internship-mode" && (
                    <OverviewDetailedTable
                      title={activeSelection.label}
                      category={activeSelection.categoryKey}
                      sessionId={session.selected}
                      sessionName={activeSessionName}
                      onClose={() => handleSelectCategory(activeSelection)}
                    />
                  )}
                </Section>
              </div>

              {/* SECTION 8: Internship Outcomes */}
              <Section title="Internship outcomes"
                subtitle="Internship-level compensation and full-time employment status across all registered internships."
                onChartClick={() => handleOpenChart("PAID", "Internship Compensation Outcomes", "Total Internships", summary.stipend.paid + summary.stipend.unpaid, "Paid vs Unpaid distribution.")}
              >
                <div className="mt-5 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                  {outcomeCards.map((card) => {
                    const isSelected = activeSelection?.sectionId === "internship-outcomes" && activeSelection?.categoryKey === card.key;
                    return (
                      <InteractiveSummaryCard
                        key={card.key}
                        label={card.label}
                        value={card.value}
                        subtitle={card.subtitle}
                        tone={card.tone}
                        isSelected={isSelected}
                        onClick={() =>
                          handleSelectCategory({
                            sectionId: "internship-outcomes",
                            categoryKey: card.key,
                            label: card.label,
                            count: card.count,
                            params: card.params,
                          })
                        }
                        onChartClick={() =>
                          handleOpenChart(
                            card.key,
                            card.label,
                            card.label,
                            card.value,
                            `${card.label} distribution breakdown.`
                          )
                        }
                      />
                    );
                  })}
                </div>
                <p className="mt-4 text-xs text-slate-500">
                  Full-time opportunity reflects student-entered company information and does not guarantee placement.
                </p>
                {activeSelection?.sectionId === "internship-outcomes" && (
                  <OverviewDetailedTable
                    title={activeSelection.label}
                    category={activeSelection.categoryKey}
                    sessionId={session.selected}
                    sessionName={activeSessionName}
                    onClose={() => handleSelectCategory(activeSelection)}
                  />
                )}
              </Section>

              {/* SECTION: Compensation & Placement Analytics */}
              <Section
                title="Compensation & Placement Analytics"
                subtitle="Interactive stipend and Pre-Placement Offer (PPO) statistics strictly scoped to the active academic session."
              >
                {/* Sub-grid 1: Stipend Overview */}
                <div className="mt-5">
                  <div className="flex items-center justify-between mb-3">
                    <h3 className="text-xs font-bold uppercase tracking-wider text-slate-400 dark:text-slate-500">
                      Stipend Statistics
                    </h3>
                    <span className="text-xs font-medium text-slate-500">
                      3 Interactive Metrics
                    </span>
                  </div>
                  <div className="grid gap-4 sm:grid-cols-3">
                    {stipendCards.map((card) => {
                      const isSelected = activeSelection?.sectionId === "compensation-analytics" && activeSelection?.categoryKey === card.key;
                      return (
                        <CompensationMetricCard
                          key={card.key}
                          label={card.label}
                          value={card.displayValue}
                          subtitle={card.subtitle}
                          tone={card.tone}
                          isSelected={isSelected}
                          onClick={() =>
                            handleSelectCategory({
                              sectionId: "compensation-analytics",
                              categoryKey: card.key,
                              label: card.label,
                              count: 0,
                              params: {},
                            })
                          }
                          onChartClick={() =>
                            handleOpenChart(card.chartKey, card.label, card.label, card.displayValue, card.subtitle)
                          }
                        />
                      );
                    })}
                  </div>
                </div>

                {/* Sub-grid 2: PPO Statistics */}
                <div className="mt-6 border-t border-slate-100 pt-5 dark:border-slate-800">
                  <div className="flex items-center justify-between mb-3">
                    <h3 className="text-xs font-bold uppercase tracking-wider text-slate-400 dark:text-slate-500">
                      Pre-Placement Offer (PPO) Statistics
                    </h3>
                    <span className="text-xs font-medium text-slate-500">
                      5 Interactive Metrics
                    </span>
                  </div>
                  <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
                    {ppoCards.map((card) => {
                      const isSelected = activeSelection?.sectionId === "compensation-analytics" && activeSelection?.categoryKey === card.key;
                      return (
                        <CompensationMetricCard
                          key={card.key}
                          label={card.label}
                          value={card.displayValue}
                          subtitle={card.subtitle}
                          tone={card.tone}
                          isSelected={isSelected}
                          onClick={() =>
                            handleSelectCategory({
                              sectionId: "compensation-analytics",
                              categoryKey: card.key,
                              label: card.label,
                              count: 0,
                              params: {},
                            })
                          }
                          onChartClick={() =>
                            handleOpenChart(card.chartKey, card.label, card.label, card.displayValue, card.subtitle)
                          }
                        />
                      );
                    })}
                  </div>
                </div>

                {/* Detailed Table for Compensation Analytics */}
                {activeSelection?.sectionId === "compensation-analytics" && (
                  <OverviewDetailedTable
                    title={activeSelection.label}
                    category={activeSelection.categoryKey}
                    sessionId={session.selected}
                    sessionName={activeSessionName}
                    onClose={() => handleSelectCategory(activeSelection)}
                  />
                )}
              </Section>

              {/* SECTION 9: Companies by Student Count */}
              <Section title="Companies by student count"
                subtitle="All hiring organizations and student placement distribution in this session."
                onChartClick={() => handleOpenChart("TOP_COMPANIES", "Companies Distribution", "All Companies", summary.topCompanies.length, "Breakdown of students across all hiring organizations.")}
              >
                <div className="mt-5 overflow-x-auto max-h-[420px] overflow-y-auto">
                  <table className="w-full text-sm">
                    <thead className="border-b text-left text-xs uppercase tracking-wide text-slate-500 dark:border-slate-800 dark:text-slate-400">
                      <tr>
                        <th className="pb-3">Company</th>
                        <th className="pb-3 text-right">Students</th>
                        <th className="pb-3 text-right">Chart</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                      {summary.topCompanies.length ? (
                        summary.topCompanies.map((company) => {
                          const isSelected = activeSelection?.sectionId === "top-companies" && activeSelection?.categoryKey === company.companyName;
                          return (
                            <tr
                              key={company.companyName}
                              role="button"
                              tabIndex={0}
                              aria-pressed={isSelected}
                              onClick={() =>
                                handleSelectCategory({
                                  sectionId: "top-companies",
                                  categoryKey: `COMPANY_${company.companyName}`,
                                  label: `Company: ${company.companyName}`,
                                  count: company.students,
                                  params: { companyName: company.companyName },
                                })
                              }
                              onKeyDown={(e) => {
                                if (e.key === "Enter" || e.key === " ") {
                                  e.preventDefault();
                                  handleSelectCategory({
                                    sectionId: "top-companies",
                                    categoryKey: `COMPANY_${company.companyName}`,
                                    label: `Company: ${company.companyName}`,
                                    count: company.students,
                                    params: { companyName: company.companyName },
                                  });
                                }
                              }}
                              className={`cursor-pointer transition-colors ${
                                isSelected ? "bg-blue-50/90 font-semibold dark:bg-blue-950/40" : "hover:bg-slate-50/80 dark:hover:bg-slate-800/40"
                              }`}
                            >
                              <td className="py-3 font-medium text-slate-800 dark:text-slate-200">
                                <div className="flex items-center gap-2">
                                  {isSelected && <span className="text-[11px] font-semibold text-blue-700 dark:text-blue-400">●</span>}
                                  <span>{company.companyName}</span>
                                </div>
                              </td>
                              <td className="py-3 text-right font-semibold text-slate-900 dark:text-slate-100">
                                {company.students}
                              </td>
                              <td className="py-3 text-right">
                                <button
                                  type="button"
                                  aria-label={`View Company: ${company.companyName} pie chart`}
                                  title={`View Company: ${company.companyName} pie chart`}
                                  onClick={(e) => {
                                    e.stopPropagation();
                                    handleOpenChart(
                                      "TOP_COMPANIES",
                                      `Company: ${company.companyName}`,
                                      company.companyName,
                                      company.students,
                                      `Student distribution at ${company.companyName}.`
                                    );
                                  }}
                                  className="chart-btn compact-btn p-1 rounded-lg border border-slate-200 bg-white text-blue-600 hover:bg-blue-600 hover:text-white dark:border-slate-700 dark:bg-slate-800 dark:text-blue-400 transition-all shadow-2xs"
                                >
                                  <svg className="h-3 w-3" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                                    <path d="M21.21 15.89A10 10 0 1 1 8 2.83" />
                                    <path d="M22 12A10 10 0 0 0 12 2v10z" />
                                  </svg>
                                </button>
                              </td>
                            </tr>
                          );
                        })
                      ) : (
                        <tr>
                          <td colSpan={3} className="py-6 text-center text-slate-500">
                            No internship companies recorded yet.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
                {activeSelection?.sectionId === "top-companies" && (
                  <OverviewDetailedTable
                    title={activeSelection.label}
                    category={activeSelection.categoryKey}
                    sessionId={session.selected}
                    sessionName={activeSessionName}
                    onClose={() => handleSelectCategory(activeSelection)}
                  />
                )}
              </Section>
            </div>
          )}

          {/* Overview / Compensation Pie Chart Modal */}
          <OverviewPieChartModal
            isOpen={chartModal.isOpen}
            onClose={() => setChartModal((prev) => ({ ...prev, isOpen: false }))}
            title={chartModal.title}
            metricLabel={chartModal.metricLabel}
            metricValue={chartModal.metricValue}
            subtitle={chartModal.subtitle}
            slices={chartModal.slices}
            sessionName={activeSessionName}
          />
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
