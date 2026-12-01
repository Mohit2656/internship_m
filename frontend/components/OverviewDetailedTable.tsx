"use client";

import Link from "next/link";
import { useEffect, useMemo, useRef, useState } from "react";
import { api } from "@/lib/api";
import { formatNumericUid } from "@/lib/uid-formatter";
import { formatINR, formatCompactINR } from "@/lib/compensation";
import {
  exportTableToCsv,
  exportTableToExcel,
  exportTableToPdf,
  ExportColumn,
} from "@/lib/overview-export";

export interface OverviewRecord {
  studentId: number;
  studentName: string;
  uid: string;
  branch: string;
  semester: number | null;
  email: string;
  companyName: string;
  internshipNumber: number | null;
  facultyMentor: string;
  workflowStatus: string;
  internshipSource: string | null;
  companyType: string | null;
  internshipMode: string | null;
  stipendAmount: number | null;
  fullTimeEmploymentOffered: boolean | null;
  ppoStatus: string | null;
  offeredPackage: number | null;
  issueOrAttention: string | null;
}

interface OverviewDetailedTableProps {
  title: string;
  category: string;
  sessionId: number | null;
  sessionName?: string;
  onClose: () => void;
}

export function OverviewDetailedTable({
  title,
  category,
  sessionId,
  sessionName,
  onClose,
}: OverviewDetailedTableProps) {
  const [records, setRecords] = useState<OverviewRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [sortField, setSortField] = useState<"name" | "stipend" | "package" | "company">("name");
  const [sortAsc, setSortAsc] = useState(true);
  const [exportOpen, setExportOpen] = useState(false);
  const exportRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    function handleClickOutside(e: MouseEvent) {
      if (exportRef.current && !exportRef.current.contains(e.target as Node)) {
        setExportOpen(false);
      }
    }
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError("");

    api
      .get<OverviewRecord[]>("/admin/dashboard/overview-records", {
        params: {
          sessionId: sessionId || undefined,
          category,
        },
      })
      .then((res) => {
        if (active) {
          setRecords(res.data);
          // Auto choose default sort based on category
          if (category.includes("STIPEND")) {
            setSortField("stipend");
            setSortAsc(!category.includes("LOWEST"));
          } else if (category.includes("PPO") || category.includes("FTE")) {
            setSortField("package");
            setSortAsc(category.includes("LOWEST"));
          } else {
            setSortField("name");
            setSortAsc(true);
          }
        }
      })
      .catch(() => {
        if (active) {
          setError("Failed to load detailed records. Please try again.");
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [category, sessionId]);

  const filteredAndSortedRecords = useMemo(() => {
    let result = records;

    if (search.trim()) {
      const q = search.toLowerCase();
      result = result.filter(
        (r) =>
          r.studentName?.toLowerCase().includes(q) ||
          r.uid?.toLowerCase().includes(q) ||
          r.companyName?.toLowerCase().includes(q) ||
          r.facultyMentor?.toLowerCase().includes(q) ||
          r.workflowStatus?.toLowerCase().includes(q) ||
          r.branch?.toLowerCase().includes(q) ||
          r.issueOrAttention?.toLowerCase().includes(q)
      );
    }

    return [...result].sort((a, b) => {
      let comparison = 0;
      if (sortField === "name") {
        comparison = (a.studentName || "").localeCompare(b.studentName || "");
      } else if (sortField === "company") {
        comparison = (a.companyName || "").localeCompare(b.companyName || "");
      } else if (sortField === "stipend") {
        comparison = (Number(a.stipendAmount) || 0) - (Number(b.stipendAmount) || 0);
      } else if (sortField === "package") {
        comparison = (Number(a.offeredPackage) || 0) - (Number(b.offeredPackage) || 0);
      }
      return sortAsc ? comparison : -comparison;
    });
  }, [records, search, sortField, sortAsc]);

  const uniqueStudentCount = useMemo(() => {
    return new Set(filteredAndSortedRecords.map((r) => r.studentId)).size;
  }, [filteredAndSortedRecords]);

  // Export columns specification
  const exportColumns: ExportColumn<OverviewRecord>[] = [
    { header: "Student Name", accessor: (r) => r.studentName, width: 20 },
    { header: "UID", accessor: (r) => formatNumericUid(r.uid), width: 14 },
    { header: "Branch", accessor: (r) => r.branch || "—", width: 16 },
    { header: "Company Name", accessor: (r) => r.companyName || "—", width: 22 },
    { header: "Internship #", accessor: (r) => (r.internshipNumber ? `Internship ${r.internshipNumber}` : "—"), width: 14 },
    { header: "Faculty Mentor", accessor: (r) => r.facultyMentor || "Unassigned", width: 18 },
    { header: "Workflow Status", accessor: (r) => formatWorkflowLabel(r.workflowStatus), width: 20 },
    {
      header: "Mode / Type",
      accessor: (r) => [r.internshipMode, r.companyType].filter(Boolean).join(" / ") || "—",
      width: 18,
    },
    {
      header: "Monthly Stipend",
      accessor: (r) => (r.stipendAmount !== null && r.stipendAmount !== undefined ? formatINR(r.stipendAmount) : "—"),
      width: 16,
    },
    { header: "PPO Status", accessor: (r) => r.ppoStatus || "—", width: 14 },
    {
      header: "Offered Package",
      accessor: (r) => (r.offeredPackage !== null && r.offeredPackage !== undefined ? formatINR(r.offeredPackage) : "—"),
      width: 16,
    },
    { header: "Status / Attention", accessor: (r) => r.issueOrAttention || "On Track", width: 18 },
  ];

  const [exportingFormat, setExportingFormat] = useState<"xlsx" | "csv" | "pdf" | null>(null);

  const handleExport = async (format: "xlsx" | "csv" | "pdf") => {
    setExportingFormat(format);
    try {
      const filename = `IMS_${title.replace(/[^a-zA-Z0-9]/g, "_")}_${new Date().toISOString().slice(0, 10)}`;
      const exportOpts = {
        filename,
        title: `${title} — Detailed Records`,
        sessionName: sessionName || "Active Academic Session",
        subtitle: `${filteredAndSortedRecords.length} Records • ${uniqueStudentCount} Unique Students`,
        columns: exportColumns,
        data: filteredAndSortedRecords,
        totalRecordsLabel: `${filteredAndSortedRecords.length} records (${uniqueStudentCount} unique students)`,
      };

      if (format === "xlsx") await exportTableToExcel(exportOpts);
      else if (format === "csv") exportTableToCsv(exportOpts);
      else if (format === "pdf") exportTableToPdf(exportOpts);
    } catch (err) {
      console.error("Export failed", err);
    } finally {
      setExportingFormat(null);
      setExportOpen(false);
    }
  };

  return (
    <div
      id="overview-detailed-table-container"
      className="mt-6 rounded-2xl border-2 border-blue-500/30 bg-white p-5 sm:p-6 shadow-md dark:border-blue-500/30 dark:bg-slate-900 transition-all"
    >
      {/* Top action bar */}
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-100 pb-4 dark:border-slate-800">
        <div>
          <div className="flex items-center gap-2">
            <span className="h-3 w-3 rounded-full bg-blue-600 animate-pulse" />
            <h3 className="text-base sm:text-lg font-bold text-slate-900 dark:text-slate-100">
              {title}
            </h3>
          </div>
          <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
            <span className="font-semibold text-slate-700 dark:text-slate-300">
              {filteredAndSortedRecords.length} Record{filteredAndSortedRecords.length === 1 ? "" : "s"}
            </span>{" "}
            ({uniqueStudentCount} unique student{uniqueStudentCount === 1 ? "" : "s"})
            {sessionName && ` • Academic Session: ${sessionName}`}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2 sm:gap-2.5">
          {/* Search bar */}
          <input
            type="search"
            placeholder="Search student, UID, company…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-44 sm:w-56 rounded-xl border border-slate-300 px-3 py-1.5 text-xs text-slate-800 placeholder-slate-400 focus:border-blue-600 focus:outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200"
          />

          {/* Export Excel (.xlsx) */}
          <button
            type="button"
            data-button-variant="outline"
            disabled={exportingFormat !== null || filteredAndSortedRecords.length === 0}
            onClick={() => handleExport("xlsx")}
            title="Export Excel (.xlsx)"
            className="table-action-btn compact-btn inline-flex items-center gap-1.5 rounded-xl border border-emerald-300 bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-800 shadow-xs hover:bg-emerald-100 hover:border-emerald-400 disabled:opacity-50 dark:border-emerald-800 dark:bg-emerald-950/40 dark:text-emerald-300 transition-all cursor-pointer"
          >
            <svg className="h-3.5 w-3.5 text-emerald-600 dark:text-emerald-400 shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 10v6m0 0l-3-3m3 3l3-3m2 8H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
            </svg>
            <span>{exportingFormat === "xlsx" ? "Exporting…" : "Excel (.xlsx)"}</span>
          </button>

          {/* Printable PDF (.pdf) */}
          <button
            type="button"
            data-button-variant="outline"
            disabled={exportingFormat !== null || filteredAndSortedRecords.length === 0}
            onClick={() => handleExport("pdf")}
            title="Printable PDF (.pdf)"
            className="table-action-btn compact-btn inline-flex items-center gap-1.5 rounded-xl border border-red-300 bg-red-50 px-3 py-1.5 text-xs font-semibold text-red-800 shadow-xs hover:bg-red-100 hover:border-red-400 disabled:opacity-50 dark:border-red-800 dark:bg-red-950/40 dark:text-red-300 transition-all cursor-pointer"
          >
            <svg className="h-3.5 w-3.5 text-red-600 dark:text-red-400 shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M7 21h10a2 2 0 002-2V9.414a1 1 0 00-.293-.707l-5.414-5.414A1 1 0 0012.586 3H7a2 2 0 00-2 2v14a2 2 0 002 2z" />
            </svg>
            <span>Printable PDF (.pdf)</span>
          </button>

          {/* CSV (.csv) */}
          <button
            type="button"
            data-button-variant="outline"
            disabled={exportingFormat !== null || filteredAndSortedRecords.length === 0}
            onClick={() => handleExport("csv")}
            title="CSV (.csv)"
            className="table-action-btn compact-btn inline-flex items-center gap-1.5 rounded-xl border border-blue-300 bg-blue-50 px-3 py-1.5 text-xs font-semibold text-blue-800 shadow-xs hover:bg-blue-100 hover:border-blue-400 disabled:opacity-50 dark:border-blue-800 dark:bg-blue-950/40 dark:text-blue-300 transition-all cursor-pointer"
          >
            <svg className="h-3.5 w-3.5 text-blue-600 dark:text-blue-400 shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4" />
            </svg>
            <span>CSV (.csv)</span>
          </button>

          {/* Close Table Button */}
          <button
            type="button"
            data-button-variant="outline"
            onClick={onClose}
            className="table-action-btn compact-btn inline-flex items-center gap-1 rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 shadow-xs hover:bg-slate-100 hover:text-slate-900 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 dark:hover:bg-slate-700 transition-all cursor-pointer"
          >
            <svg className="h-3.5 w-3.5 text-slate-500" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2.5} d="M6 18L18 6M6 6l12 12" />
            </svg>
            <span>Close table</span>
          </button>
        </div>
      </div>

      {/* Loading state */}
      {loading && (
        <div className="flex h-48 items-center justify-center">
          <div className="flex flex-col items-center gap-2">
            <div className="h-6 w-6 animate-spin rounded-full border-2 border-blue-600 border-t-transparent" />
            <p className="text-xs text-slate-500">Loading records…</p>
          </div>
        </div>
      )}

      {/* Error state */}
      {error && !loading && (
        <div className="my-6 rounded-xl bg-red-50 p-4 text-xs text-red-700 dark:bg-red-950/40 dark:text-red-400">
          {error}
        </div>
      )}

      {/* Empty state */}
      {!loading && !error && filteredAndSortedRecords.length === 0 && (
        <div className="my-10 text-center">
          <p className="text-sm font-semibold text-slate-700 dark:text-slate-300">
            No records found for this section.
          </p>
          <p className="mt-1 text-xs text-slate-500">
            {search ? "Try adjusting your search criteria." : "No student or internship records match this category in the selected academic session."}
          </p>
        </div>
      )}

      {/* Records Table */}
      {!loading && !error && filteredAndSortedRecords.length > 0 && (
        <div className="mt-4 overflow-x-auto">
          <table className="w-full min-w-[900px] border-collapse text-left text-xs">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50/70 text-[11px] font-semibold uppercase tracking-wider text-slate-500 dark:border-slate-800 dark:bg-slate-800/50 dark:text-slate-400">
                <th
                  className="cursor-pointer p-3 hover:text-blue-600"
                  onClick={() => {
                    setSortField("name");
                    setSortAsc((prev) => !prev);
                  }}
                >
                  Student Name / UID {sortField === "name" && (sortAsc ? "▲" : "▼")}
                </th>
                <th
                  className="cursor-pointer p-3 hover:text-blue-600"
                  onClick={() => {
                    setSortField("company");
                    setSortAsc((prev) => !prev);
                  }}
                >
                  Company & Role {sortField === "company" && (sortAsc ? "▲" : "▼")}
                </th>
                <th className="p-3">Internship #</th>
                <th className="p-3">Faculty Mentor</th>
                <th className="p-3">Workflow Status</th>
                <th
                  className="cursor-pointer p-3 text-right hover:text-blue-600"
                  onClick={() => {
                    setSortField("stipend");
                    setSortAsc((prev) => !prev);
                  }}
                >
                  Stipend / Month {sortField === "stipend" && (sortAsc ? "▲" : "▼")}
                </th>
                <th
                  className="cursor-pointer p-3 text-right hover:text-blue-600"
                  onClick={() => {
                    setSortField("package");
                    setSortAsc((prev) => !prev);
                  }}
                >
                  PPO Package {sortField === "package" && (sortAsc ? "▲" : "▼")}
                </th>
                <th className="p-3">Attention / Stage</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {filteredAndSortedRecords.map((r, idx) => (
                <tr
                  key={`${r.studentId}-${r.internshipNumber ?? 1}-${idx}`}
                  className="hover:bg-slate-50/70 dark:hover:bg-slate-800/40 transition-colors"
                >
                  {/* Student Name & UID */}
                  <td className="p-3">
                    <Link
                      href={`/admin/students/${r.studentId}`}
                      className="font-bold text-blue-600 hover:underline dark:text-blue-400"
                    >
                      {r.studentName}
                    </Link>
                    <div className="mt-0.5 text-[11px] text-slate-400 dark:text-slate-500">
                      UID: {formatNumericUid(r.uid)} • {r.branch && r.branch !== "—" ? r.branch.replace(/_/g, " ") : "Branch not set"}
                    </div>
                  </td>

                  {/* Company & Details */}
                  <td className="p-3">
                    <div className="font-medium text-slate-900 dark:text-slate-100">
                      {r.companyName || "—"}
                    </div>
                    {(r.internshipMode || r.companyType) && (
                      <div className="mt-0.5 text-[10px] text-slate-400">
                        {[r.internshipMode?.replace(/_/g, " "), r.companyType].filter(Boolean).join(" • ")}
                      </div>
                    )}
                  </td>

                  {/* Internship Number */}
                  <td className="p-3">
                    {r.internshipNumber ? (
                      <span className="inline-flex items-center rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-700 dark:bg-slate-800 dark:text-slate-300">
                        Internship {r.internshipNumber}
                      </span>
                    ) : (
                      <span className="text-slate-400">—</span>
                    )}
                  </td>

                  {/* Faculty Mentor */}
                  <td className="p-3 text-slate-600 dark:text-slate-300">
                    {r.facultyMentor || "Unassigned"}
                  </td>

                  {/* Workflow Status */}
                  <td className="p-3">
                    <span
                      className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10px] font-semibold ${getWorkflowBadgeClass(
                        r.workflowStatus
                      )}`}
                    >
                      {formatWorkflowLabel(r.workflowStatus)}
                    </span>
                  </td>

                  {/* Stipend Amount */}
                  <td className="p-3 text-right">
                    {r.stipendAmount !== null && r.stipendAmount !== undefined && Number(r.stipendAmount) > 0 ? (
                      <span className="font-semibold text-emerald-600 dark:text-emerald-400">
                        {formatINR(r.stipendAmount)}
                      </span>
                    ) : r.stipendAmount === 0 ? (
                      <span className="text-slate-400">Unpaid</span>
                    ) : (
                      <span className="text-slate-400">—</span>
                    )}
                  </td>

                  {/* PPO Status & Package */}
                  <td className="p-3 text-right">
                    {r.offeredPackage && Number(r.offeredPackage) > 0 ? (
                      <div>
                        <span className="font-bold text-blue-600 dark:text-blue-400">
                          {formatINR(r.offeredPackage)}
                        </span>
                        <div className="text-[10px] text-emerald-600 font-semibold">PPO Offered</div>
                      </div>
                    ) : r.ppoStatus === "OFFERED" || r.fullTimeEmploymentOffered === true ? (
                      <span className="font-semibold text-emerald-600 dark:text-emerald-400">PPO Offered</span>
                    ) : r.fullTimeEmploymentOffered === false ? (
                      <span className="text-slate-400">No Offer</span>
                    ) : (
                      <span className="text-slate-400">—</span>
                    )}
                  </td>

                  {/* Attention / Stage */}
                  <td className="p-3">
                    <span
                      className={`inline-flex items-center rounded-md px-2 py-0.5 text-[10px] font-medium ${
                        r.issueOrAttention?.includes("Incomplete") || r.issueOrAttention?.includes("Pending")
                          ? "bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-400"
                          : r.issueOrAttention?.includes("Not Secured")
                          ? "bg-red-50 text-red-700 dark:bg-red-950/40 dark:text-red-400"
                          : "bg-slate-50 text-slate-600 dark:bg-slate-800 dark:text-slate-400"
                      }`}
                    >
                      {r.issueOrAttention || "On Track"}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function formatWorkflowLabel(status?: string | null): string {
  if (!status) return "Not Secured";
  switch (status) {
    case "NOT_SECURED":
      return "Not Secured";
    case "INTERNSHIP_SECURED":
      return "Internship Secured";
    case "DOCUMENTS_PENDING":
      return "Documents Pending";
    case "DOCUMENTS_COMPLETE":
      return "Documents Complete";
    case "DIARY_ISSUED":
      return "Diary Issued";
    case "INTERNSHIP_DETAILS_COMPLETE":
      return "Details Complete";
    default:
      return status.replace(/_/g, " ");
  }
}

function getWorkflowBadgeClass(status?: string | null): string {
  if (!status || status === "NOT_SECURED") {
    return "bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-400";
  }
  switch (status) {
    case "INTERNSHIP_SECURED":
      return "bg-blue-50 text-blue-700 dark:bg-blue-950/50 dark:text-blue-300";
    case "DOCUMENTS_PENDING":
      return "bg-amber-50 text-amber-700 dark:bg-amber-950/50 dark:text-amber-300";
    case "DOCUMENTS_COMPLETE":
      return "bg-indigo-50 text-indigo-700 dark:bg-indigo-950/50 dark:text-indigo-300";
    case "DIARY_ISSUED":
      return "bg-purple-50 text-purple-700 dark:bg-purple-950/50 dark:text-purple-300";
    case "INTERNSHIP_DETAILS_COMPLETE":
      return "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/50 dark:text-emerald-300";
    default:
      return "bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-400";
  }
}
