"use client";

import { useEffect, useState } from "react";
import axios from "axios";
import { api } from "@/lib/api";
import { LivenessStatus, livenessLabel, LocationVerificationStatus, locationVerificationLabel } from "@/lib/attendance";
import { AttendanceLocations } from "@/components/AttendanceLocations";
import { MonthlyProgressStatus, monthlyStatusLabel, formatDateTime } from "@/lib/monthly-progress";
import { MentorRecordDelete } from "@/components/MentorRecordDelete";
import { DashboardReportExport } from "@/components/DashboardReportExport";
import { CustomReportBuilder } from "@/components/CustomReportBuilder";
import { SavedReportsList, SavedReportDto } from "@/components/SavedReportsList";
import { AcademicSessionPicker } from "@/components/AcademicSessionPicker";
import { useAcademicSessions } from "@/lib/academic-sessions";

type Field = { id: string; label: string; category: string; kind?: string; defaultSelected?: boolean };
type Filter = { id: string; label: string; type: string; choices: { value: string; label: string }[]; description: string };
type Report = { id: string; title: string; description: string; available: boolean; fields: Field[] };
type Options = { types: Report[]; filters: Filter[]; scope: string; date: string };
type SubTable = { id?: string; title: string; fields: Field[]; rows: Record<string, unknown>[]; summary?: Record<string, unknown> };
type Table = { fields: Field[]; rows: Record<string, unknown>[]; totalRows: number; page: number; summary: Record<string, unknown>; title: string; subTables?: SubTable[] };
const control = "mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm";
const button = "rounded-lg bg-blue-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50";
function display(value: unknown): string { return value == null ? "—" : typeof value === "boolean" ? value ? "Yes" : "No" : String(value); }
function displayCell(field: Field, value: unknown): string {
  if (field.kind === "DATETIME") return value == null ? field.label.toLowerCase().includes("updated by student") ? "Not updated yet" : "Not available" : formatDateTime(String(value));
  if (field.id === "reviewStatus") return monthlyStatusLabel(value as MonthlyProgressStatus | undefined);
  if (field.id === "locationVerificationStatus") return locationVerificationLabel(value as LocationVerificationStatus | null);
  if (field.id === "submissionType" && value === "AUTO_ABSENT") return "Automatic absence";
  if (["verification", "livenessStatus"].includes(field.id)) {
    if (value === "NOT_SUBMITTED") return "Not submitted";
    return livenessLabel(value as LivenessStatus | undefined);
  }
  return display(value);
}
function summaryLabel(key: string): string {
  const labels: Record<string, string> = {
    totalStudents: "Students in report scope", totalInternships: "Total internships", completedInternships: "Completed internships", activeInternships: "Active internships", completionPending: "Completion pending", completionPercentage: "Completion (%)",
    absent: "Absent days", present: "Present days", records: "Daily records",
    presentRecordPercentage: "Present / stored records (%)",
    verified: "Liveness verified", unverified: "Liveness not confirmed",
    historical: "Historical attendance — liveness not reassessed", notPerformed: "Liveness not performed",
    verifiedCount: "Liveness verified", unverifiedCount: "Liveness not confirmed",
    historicalCount: "Historical attendance — liveness not reassessed", notPerformedCount: "Liveness not performed",
    department: "Department Internship",
    cdc: "CDC Internship",
    self: "Self Internship",
    stipendStudents: "Stipend Students",
    nonStipendStudents: "Non-Stipend Students",
    placementOffers: "Placement Offers",
    noPlacementOffers: "No Placement Offer",
    ongoing: "Ongoing Internships",
    completed: "Completed Internships",
    activeInterns: "Active Internships",
    regularlyAttending: "Regularly Attending",
    defaulters: "Attendance Defaulters",
    notUpdated: "Attendance Not Updated"
  };
  return labels[key] || key;
}
async function message(error: unknown) {
  if (axios.isAxiosError(error)) {
    let data = error.response?.data;
    if (data instanceof Blob) { try { data = JSON.parse(await data.text()); } catch { return "Report could not be generated."; } }
    return data?.message || "Report request failed.";
  }
  return "Report request failed.";
}

export function ReportsCenter({ role, attendanceOnly = false }: { role: "ADMIN" | "MENTOR"; attendanceOnly?: boolean }) {
  const session = useAcademicSessions();
  const base = `/${role.toLowerCase()}/reports`;
  const [options, setOptions] = useState<Options | null>(null);
  const [type, setType] = useState(attendanceOnly ? "ATTENDANCE" : "OVERALL");
  const [filters, setFilters] = useState<Record<string, string>>({});
  const [ids, setIds] = useState("");
  const [selected, setSelected] = useState<string[]>([]);
  const [table, setTable] = useState<Table | null>(null);
  const [page, setPage] = useState(0);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);
  const [previewBusy, setPreviewBusy] = useState(false);
  const [reload, setReload] = useState(0);
  const report = options?.types.find(item => item.id === type);
  const [reviewed, setReviewed] = useState("");
  const [requestKey, setRequestKey] = useState(0);
  const [pickerOpen, setPickerOpen] = useState(false);
  const [pickerSearch, setPickerSearch] = useState("");
  const [pickerPage, setPickerPage] = useState(0);
  const [picker, setPicker] = useState<Table | null>(null);
  const [pickerError, setPickerError] = useState("");
  const [mainTab, setMainTab] = useState<"QUICK" | "CUSTOM">("QUICK");
  const [loadedSavedReport, setLoadedSavedReport] = useState<SavedReportDto | null>(null);
  const config = JSON.stringify({
    reportType: type,
    fields: role === "MENTOR" && type === "ATTENDANCE" ? [...new Set([...selected, "recordId", "studentName", "uid", "date"])] : selected,
    filters: {
      ...Object.fromEntries(Object.entries(filters).filter(([, value]) => value.trim())),
      ...(role === "ADMIN" && session.selected ? { academicSessionId: String(session.selected) } : {})
    },
    studentIds: ids.trim() ? ids.split(",").map(value => Number(value.trim())) : [],
    page,
    format: "XLSX"
  });
  useEffect(() => {
    const abort = new AbortController();
    api.get<Options>(`${base}/types`, { signal: abort.signal }).then(({ data }) => { if (!abort.signal.aborted) { setOptions(data); setError(""); } }).catch(async e => { if (!abort.signal.aborted) setError(await message(e)); });
    return () => abort.abort();
  }, [base, reload]);
  useEffect(() => { if (report) setSelected(report.fields.filter(field => report.id !== "MONTHLY_PROGRESS" || field.defaultSelected).map(field => field.id)); }, [report]);
  useEffect(() => {
    if (!pickerOpen) return;
    const abort = new AbortController(); setPicker(null); setPickerError("");
    const timer = window.setTimeout(() => api.post<Table>(`${base}/table`, {
      reportType: "ROSTER",
      fields: ["studentId", "uid", "studentName", "company"],
      filters: {
        ...(pickerSearch ? { search: pickerSearch } : {}),
        ...(role === "ADMIN" && session.selected ? { academicSessionId: String(session.selected) } : {})
      },
      studentIds: [],
      page: pickerPage,
      format: "XLSX"
    }, { signal: abort.signal })
      .then(({ data }) => { if (!abort.signal.aborted) setPicker(data); }).catch(async e => { if (!abort.signal.aborted) setPickerError(await message(e)); }), 250);
    return () => { window.clearTimeout(timer); abort.abort(); };
  }, [base, pickerOpen, pickerSearch, pickerPage, role, session.selected]);
  useEffect(() => {
    setTable(null); setReviewed("");
    if (!report?.available || !selected.length) { setPreviewBusy(false); return; }
    const abort = new AbortController(); setPreviewBusy(true);
    const timer = window.setTimeout(() => {
      api.post<Table>(`${base}/table`, JSON.parse(config), { signal: abort.signal }).then(({ data }) => { if (!abort.signal.aborted) { setTable(data); setReviewed(config); setError(""); } })
        .catch(async e => { if (!abort.signal.aborted) setError(await message(e)); }).finally(() => { if (!abort.signal.aborted) setPreviewBusy(false); });
    }, 350);
    return () => { window.clearTimeout(timer); abort.abort(); };
  }, [base, config, report?.available, selected.length, requestKey]);
  function changeType(value: string) { if (!(type.startsWith("ATTENDANCE") && value.startsWith("ATTENDANCE"))) setFilters({}); setType(value); setPage(0); setTable(null); }
  async function download(format: "XLSX" | "CSV" | "PDF") {
    setBusy(true); setError("");
    try {
      const response = await api.post<Blob>(`${base}/generate`, { ...JSON.parse(config), format, page: 0 }, { responseType: "blob", timeout: 180_000 });
      const disposition = (response.headers as Record<string, string> | undefined)?.["content-disposition"] || (response.headers as Record<string, string> | undefined)?.["Content-Disposition"];
      let filename = `${type.toLowerCase()}-${options?.date}.${format.toLowerCase()}`;
      if (typeof disposition === "string" && disposition.includes("filename=")) {
        const match = disposition.match(/filename\*?=(?:UTF-8'')?["']?([^"';]+)["']?/i);
        if (match?.[1]) filename = match[1].trim();
      }
      const url = URL.createObjectURL(response.data); const link = document.createElement("a"); link.href = url;
      link.download = filename;
      document.body.appendChild(link); link.click(); link.remove(); window.setTimeout(() => URL.revokeObjectURL(url), 30_000);
    } catch (e) { setError(await message(e)); } finally { setBusy(false); }
  }
  const attendance = type.startsWith("ATTENDANCE");
  const availableFilters = options?.filters.filter(filter => (type === "MONTHLY_PROGRESS" || !["monthlyStatus"].includes(filter.id)) && (attendance || !["historyFrom", "historyTo", "attendanceStatus", "verificationStatus"].includes(filter.id))) || [];
  const current = reviewed === config ? table : null;
  return <main className="mx-auto max-w-7xl px-5 py-10 sm:px-8">
    <div className="flex flex-wrap items-start justify-between gap-4">
      <div>
        <h1 className="text-3xl font-bold">{attendanceOnly ? "Attendance Records" : "Reports Center"}</h1>
        <p className="mt-2 text-slate-600">{options?.scope || "Loading authorized report options…"}</p>
      </div>
      <div className="flex flex-wrap items-center gap-3">
        {role === "ADMIN" && session.ready && (
          <AcademicSessionPicker
            sessions={session.sessions}
            selected={session.selected}
            onChange={session.setSelected}
          />
        )}
        {!attendanceOnly && <DashboardReportExport role={role} initialFilters={session.selected ? { academicSessionId: String(session.selected) } : {}} />}
      </div>
    </div>
    {notice && <p role="status" className="mt-5 text-sm text-emerald-700">{notice}</p>}
    {error && <div role="alert" className="mt-5 rounded-lg bg-red-50 p-4 text-red-700">{error} <button data-button-variant="text" type="button" onClick={() => { setReload(n => n + 1); setRequestKey(n => n + 1); }} className="underline">Retry</button></div>}

    {role === "ADMIN" && !attendanceOnly && (
      <div className="mt-6 border-b border-slate-200 dark:border-slate-800">
        <div className="flex items-center gap-1" role="tablist" aria-label="Reporting Mode">
          <button
            type="button"
            role="tab"
            aria-selected={mainTab === "QUICK"}
            onClick={() => setMainTab("QUICK")}
            className={`px-4 py-2 text-xs transition font-medium ${
              mainTab === "QUICK"
                ? "bg-blue-50 dark:bg-blue-950/40 text-blue-800 dark:text-blue-200 border-b-2 border-blue-600 font-bold"
                : "bg-transparent text-slate-600 dark:text-slate-400 border-b-2 border-transparent hover:text-slate-900 dark:hover:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800/40"
            }`}
          >
            Quick Reports
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={mainTab === "CUSTOM"}
            onClick={() => setMainTab("CUSTOM")}
            className={`px-4 py-2 text-xs transition font-medium ${
              mainTab === "CUSTOM"
                ? "bg-blue-50 dark:bg-blue-950/40 text-blue-800 dark:text-blue-200 border-b-2 border-blue-600 font-bold"
                : "bg-transparent text-slate-600 dark:text-slate-400 border-b-2 border-transparent hover:text-slate-900 dark:hover:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800/40"
            }`}
          >
            Custom Report Builder
          </button>
        </div>
      </div>
    )}

    {role === "ADMIN" && !attendanceOnly && mainTab === "CUSTOM" ? (
      <div className="mt-6">
        <CustomReportBuilder
          initialReport={loadedSavedReport}
          onSaved={() => {}}
        />
      </div>
    ) : (
      <>
        <div className="mt-6 grid gap-6 lg:grid-cols-[16.5rem_1fr] items-start">
          <nav aria-label="Report types" className="space-y-1.5 rounded-2xl border border-slate-200/90 bg-white p-2.5 shadow-xs">
            <p className="px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-slate-400">
              Report Selection
            </p>
            {options?.types.filter(item => !attendanceOnly || item.id.startsWith("ATTENDANCE")).map(item => {
              const isSelected = type === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  disabled={busy}
                  onClick={() => changeType(item.id)}
                  aria-current={isSelected ? "page" : undefined}
                  className={`report-nav-item w-full rounded-xl px-3.5 py-2.5 text-left transition-all ${
                    isSelected
                      ? "border-blue-200 border-l-[3.5px] border-l-blue-600 bg-blue-50/80 text-blue-900 shadow-xs"
                      : "border-slate-100 bg-white text-slate-700 hover:border-slate-200 hover:bg-slate-50 hover:text-slate-900"
                  }`}
                >
                  <span className={`block text-xs sm:text-sm leading-tight ${isSelected ? "text-blue-950 font-bold" : "text-slate-800 font-semibold"}`}>
                    {item.title}
                  </span>
                  {item.description && (
                    <span className={`mt-0.5 block text-[11px] leading-snug line-clamp-1 ${isSelected ? "text-blue-700/90" : "text-slate-500"}`}>
                      {item.available ? item.description : `Unavailable · ${item.description}`}
                    </span>
                  )}
                </button>
              );
            })}
          </nav>
          <section className="min-w-0 rounded-2xl border border-slate-200 bg-white p-5">
            <h2 className="report-document text-xl font-bold">{report?.title}</h2><p className="mt-2 text-sm text-slate-600">{report?.description}</p>
            {report?.available && <div className="mt-4"><button data-button-variant="text" type="button" disabled={busy} className="text-sm underline" onClick={() => setPickerOpen(value => !value)}>Choose {role === "MENTOR" ? "assigned " : ""}students</button>{pickerOpen && <div className="mt-3 rounded-lg border border-slate-200 p-4"><label className="text-sm">Search students<input className={control} value={pickerSearch} onChange={e => { setPickerSearch(e.target.value); setPickerPage(0); }} /></label><button data-button-variant="text" type="button" className="mt-2 text-sm" onClick={() => { setIds(""); setPage(0); }}>Use all authorized students</button>{pickerError && <p role="alert" className="text-red-700">{pickerError}</p>}<div className="mt-3 space-y-2">{picker?.rows.map((row, index) => <label key={`picker-row-${row.studentId ?? "s"}-${row.uid ?? "u"}-${row.company ?? "c"}-${index}`} className="flex items-center gap-2 text-sm"><input type="checkbox" disabled={busy} checked={ids.split(",").map(id => id.trim()).includes(String(row.studentId))} onChange={e => { const next = new Set(ids.split(",").map(id => id.trim()).filter(Boolean)); if (e.target.checked) next.add(String(row.studentId)); else next.delete(String(row.studentId)); setIds([...next].join(", ")); setPage(0); }} />{display(row.studentName)} · {display(row.uid)} · {display(row.company)}</label>)}</div>{picker && <div className="mt-3 flex gap-4"><button data-button-variant="text" type="button" disabled={pickerPage === 0} onClick={() => setPickerPage(p => p - 1)} className="text-sm">Previous students</button><button data-button-variant="text" type="button" disabled={(pickerPage + 1) * 50 >= picker.totalRows} onClick={() => setPickerPage(p => p + 1)} className="text-sm">Next students</button></div>}</div>}</div>}
            {report?.available && (
              <>
                <details className="mt-5 rounded-xl border border-slate-200 bg-slate-50/50 p-4 dark:border-slate-800 dark:bg-slate-900/50" open>
                  <summary className="cursor-pointer font-semibold text-sm text-slate-800 dark:text-slate-200 select-none flex items-center justify-between">
                    <span>Filters {Object.values(filters).filter(Boolean).length > 0 && <span className="ml-1.5 rounded-full bg-blue-100 px-2 py-0.5 text-xs font-bold text-blue-700 dark:bg-blue-900/60 dark:text-blue-300">{Object.values(filters).filter(Boolean).length}</span>}</span>
                    <span className="text-xs text-blue-600 dark:text-blue-400 font-normal">Toggle Filters</span>
                  </summary>
                  <fieldset disabled={busy} className="mt-4">
                    <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
                      {availableFilters.map((filter) => (
                        <label key={filter.id} className="text-xs font-semibold text-slate-700 dark:text-slate-300">
                          {filter.label}
                          {filter.type === "select" ? (
                            <select
                              className={control}
                              value={filters[filter.id] || ""}
                              onChange={(e) => {
                                setFilters({ ...filters, [filter.id]: e.target.value });
                                setPage(0);
                              }}
                            >
                              <option value="">All</option>
                              {filter.choices.map((choice) => (
                                <option key={choice.value} value={choice.value}>
                                  {choice.label}
                                </option>
                              ))}
                            </select>
                          ) : (
                            <input
                              className={control}
                              type={filter.type}
                              placeholder={filter.label}
                              value={filters[filter.id] || ""}
                              onChange={(e) => {
                                setFilters({ ...filters, [filter.id]: e.target.value });
                                setPage(0);
                              }}
                            />
                          )}
                        </label>
                      ))}
                      <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">
                        Student Account IDs
                        <input
                          className={control}
                          value={ids}
                          onChange={(e) => {
                            setIds(e.target.value);
                            setPage(0);
                          }}
                          placeholder="e.g. 12, 18, 24 (optional)"
                        />
                      </label>
                    </div>
                    {Object.values(filters).some(Boolean) && (
                      <button
                        data-button-variant="text"
                        type="button"
                        className="mt-3 text-xs text-blue-600 dark:text-blue-400 font-semibold"
                        onClick={() => {
                          setFilters({});
                          setIds("");
                          setPage(0);
                        }}
                      >
                        Clear all filters
                      </button>
                    )}
                  </fieldset>
                </details>
            <details className="mt-5 rounded-lg border border-slate-200 p-3"><summary className="cursor-pointer font-semibold">Report columns ({selected.length}/{report.fields.length})</summary><div className="mt-3 flex gap-4"><button data-button-variant="text" type="button" disabled={busy} onClick={() => setSelected(report.fields.filter(field => report.id !== "MONTHLY_PROGRESS" || field.defaultSelected).map(field => field.id))} className="text-sm">Select All</button><button data-button-variant="text" type="button" disabled={busy} onClick={() => setSelected([])} className="text-sm">Deselect All</button></div><div className="mt-3 grid gap-2 sm:grid-cols-2">{report.fields.map(field => <label key={field.id} className="flex items-center gap-2 text-sm"><input type="checkbox" disabled={busy} checked={selected.includes(field.id)} onChange={e => setSelected(report.fields.filter(item => item.id === field.id ? e.target.checked : selected.includes(item.id)).map(item => item.id))} />{field.label}</label>)}</div></details>
            <div className="mt-5 flex flex-wrap items-center gap-3"><button type="button" className={button} disabled={busy || previewBusy || !current || !selected.length} onClick={() => void download("XLSX")}>Export Excel</button><button type="button" className={button} disabled={busy || previewBusy || !current || !selected.length} onClick={() => void download("CSV")}>Export CSV</button><button type="button" className={button} disabled={busy || previewBusy || !current || !selected.length} onClick={() => void download("PDF")}>Export PDF</button><span aria-live="polite" className="text-sm text-slate-600">{busy ? "Generating report…" : previewBusy ? "Loading preview…" : current ? `${current.totalRows} records match. Export includes all matching records.` : "Select at least one column."}</span></div>
            {current && <><div className="mt-5 flex flex-wrap gap-4">{Object.entries(current.summary).map(([key, value]) => <div key={key} className="rounded-lg bg-slate-50 p-3 border border-slate-200"><span className="block text-xs text-slate-600">{summaryLabel(key)}</span><strong className="text-sm font-bold text-slate-900">{typeof value === "number" ? Number(value.toFixed(1)) : display(value)}</strong></div>)}</div>
            {current.subTables && current.subTables.length > 0 ? (
              <div className="mt-6 space-y-8">
                {current.subTables.map((st, sIdx) => (
                  <div key={st.id || `subtable-${sIdx}`} className="rounded-xl border border-slate-200 bg-white p-4 shadow-xs">
                    <h3 className="text-base font-bold text-slate-800 mb-3">{st.title}</h3>
                    {st.summary && Object.keys(st.summary).length > 0 && (
                      <div className="mb-3 flex flex-wrap gap-3">
                        {Object.entries(st.summary).map(([sk, sv]) => (
                          <div key={sk} className="rounded bg-slate-50 px-2.5 py-1 text-xs border border-slate-100">
                            <span className="text-slate-500 mr-1.5">{summaryLabel(sk)}:</span>
                            <strong className="font-semibold text-slate-900">{display(sv)}</strong>
                          </div>
                        ))}
                      </div>
                    )}
                    <div className="overflow-x-auto">
                      <table className="report-document w-full text-left text-sm">
                        <thead className="bg-slate-100">
                          <tr>
                            {st.fields.map(field => (
                              <th key={field.id} className="whitespace-nowrap p-3 font-semibold text-slate-700">
                                {field.label}
                              </th>
                            ))}
                          </tr>
                        </thead>
                        <tbody>
                          {st.rows.map((row, rIdx) => {
                            const isTotal = row.isTotal === true || row.category === "Total" || row.company === "Total" || row.parameter === "Total" || row.range === "Total" || row.metric === "Total";
                            return (
                              <tr
                                key={`sub-row-${sIdx}-${rIdx}`}
                                className={`border-b border-slate-200 ${isTotal ? "bg-slate-100/90 font-bold text-slate-900" : "hover:bg-slate-50/50"}`}
                              >
                                {st.fields.map(field => (
                                  <td key={field.id} className="whitespace-pre-wrap p-3">
                                    {displayCell(field, row[field.id])}
                                  </td>
                                ))}
                              </tr>
                            );
                          })}
                        </tbody>
                      </table>
                      {!st.rows.length && <p className="p-4 text-slate-600">No records match these filters.</p>}
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <div className="mt-5 overflow-x-auto">
                <table className="report-document w-full text-left text-sm">
                  <thead className="bg-slate-100">
                    <tr>
                      {current.fields.map(field => <th key={field.id} className="whitespace-nowrap p-3 font-semibold text-slate-700">{field.label}</th>)}
                      {role === "MENTOR" && type === "ATTENDANCE" && <th className="p-3">Actions</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {current.rows.map((row, index) => {
                      const isTotal = row.isTotal === true || row.category === "Total" || row.company === "Total" || row.parameter === "Total" || row.range === "Total" || row.metric === "Total";
                      return (
                        <tr key={`report-row-${row.recordId ?? row.studentId ?? "r"}-${row.internshipId ?? row.monthNumber ?? row.date ?? ""}-${index}`} className={`border-b border-slate-200 ${isTotal ? "bg-slate-100/90 font-bold text-slate-900" : "hover:bg-slate-50/50"}`}>
                          {current.fields.map(field => <td key={field.id} className="whitespace-pre-wrap p-3">{field.id === "attendanceLatitude" ? <AttendanceLocations evidence={{ latitude: row.attendanceLatitude as number | null, longitude: row.attendanceLongitude as number | null, gpsAccuracyMeters: row.gpsAccuracyMeters as number | null }} /> : displayCell(field, row[field.id])}{attendanceOnly && field.id === "studentId" && <button data-button-variant="text" type="button" className="ml-2 underline" onClick={() => { setIds(String(row[field.id])); setPage(0); }}>View student</button>}</td>)}
                          {role === "MENTOR" && type === "ATTENDANCE" && typeof row.recordId === "number" && <td className="p-3"><MentorRecordDelete kind="attendance" id={row.recordId} description={`${display(row.studentName)} (${display(row.uid)}) - attendance date ${display(row.date)}`} onDeleted={() => { setNotice("Attendance record deleted."); setRequestKey(n => n + 1); }} /></td>}
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
                {!current.rows.length && <p className="p-4 text-slate-600">No records match these filters.</p>}
              </div>
            )}
            <div className="mt-4 flex items-center gap-4"><button type="button" className={button} disabled={busy || page === 0} onClick={() => setPage(n => n - 1)}>Previous</button><span>Page {page + 1}</span><button type="button" className={button} disabled={busy || (page + 1) * 50 >= current.totalRows} onClick={() => setPage(n => n + 1)}>Next</button></div></>}
            </>)}
          </section>
        </div>

        {role === "ADMIN" && !attendanceOnly && (
          <div className="mt-10">
            <SavedReportsList
              onLoadReport={saved => {
                setLoadedSavedReport(saved);
                setMainTab("CUSTOM");
              }}
            />
          </div>
        )}
      </>
    )}
  </main>;
}
