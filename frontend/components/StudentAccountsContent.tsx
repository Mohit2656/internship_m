"use client";

import Link from "next/link";
import { ChangeEvent, useState } from "react";
import { AxiosError } from "axios";
import { api, ApiError } from "@/lib/api";

type Row = { row: number; name: string; uid: string; email: string; status: string; reason: string | null };
type ImportResult = { totalRows: number; accountsCreated: number; alreadyExisting: number; invalidRows: number; rows: Row[] };

export function StudentAccountsContent({ embedded = false }: { embedded?: boolean } = {}) {
  const [file, setFile] = useState<File | null>(null);
  const [result, setResult] = useState<ImportResult | null>(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState("");

  async function downloadTemplate() {
    setBusy("template");
    setError("");
    try {
      const response = await api.get("/admin/student-accounts/template", { responseType: "blob" });
      const url = URL.createObjectURL(response.data);
      const link = document.createElement("a");
      link.href = url;
      link.download = "student-account-import-template.xlsx";
      link.click();
      URL.revokeObjectURL(url);
    } catch {
      setError("Unable to download the Excel template.");
    } finally {
      setBusy("");
    }
  }

  function selectFile(event: ChangeEvent<HTMLInputElement>) {
    setFile(event.target.files?.[0] ?? null);
    setResult(null);
    setError("");
  }

  async function upload() {
    if (!file) {
      setError("Choose an .xlsx file first.");
      return;
    }
    setBusy("upload");
    setError("");
    try {
      const body = new FormData();
      body.append("file", file);
      const { data } = await api.post<ImportResult>("/admin/student-accounts/import", body, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      setResult(data);
    } catch (cause) {
      setError((cause as AxiosError<ApiError>).response?.data?.message ?? "Unable to import the student list.");
    } finally {
      setBusy("");
    }
  }

  const content = (
    <>
      {!embedded && (
        <>
          <p className="text-sm font-semibold text-blue-700">III Cell</p>
          <h1 className="mt-2 text-3xl font-bold tracking-tight">Student Account Management</h1>
          <p className="mt-2 text-slate-600">Create student accounts in bulk from the institutional student list.</p>
        </>
      )}
      <section className={`${embedded ? "" : "mt-8 "}rounded-2xl border border-slate-200 bg-white p-6 sm:p-8 dark:border-slate-800 dark:bg-slate-900`}>
        <h2 className="text-lg font-bold">Excel template</h2>
        <p className="mt-2 text-sm text-slate-600 dark:text-slate-400">Required columns: Name, UID, Email ID, Semester.</p>
        <button
          data-button-variant="outline"
          onClick={downloadTemplate}
          disabled={!!busy}
          className="mt-5 text-sm"
        >
          {busy === "template" ? "Preparing…" : "Download Excel Template"}
        </button>
      </section>
      <section className="mt-5 rounded-2xl border border-slate-200 bg-white p-6 sm:p-8 dark:border-slate-800 dark:bg-slate-900">
        <h2 className="text-lg font-bold">Upload student list</h2>
        <p className="mt-2 text-sm text-slate-600 dark:text-slate-400">
          Only .xlsx files are accepted. New students receive their UID as a temporary password and must change it on first sign-in.
        </p>
        <label className="mt-5 flex w-fit cursor-pointer items-center gap-3 rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-800">
          <span className="rounded-lg bg-slate-100 px-3 py-1.5 font-semibold text-slate-800 dark:bg-slate-700 dark:text-slate-200">
            Choose file
          </span>
          <span className="max-w-64 truncate text-slate-600 dark:text-slate-400">
            {file?.name ?? "No file chosen"}
          </span>
          <input
            type="file"
            accept=".xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            onChange={selectFile}
            className="sr-only"
          />
        </label>
        <button onClick={upload} disabled={!file || !!busy} className="mt-5 text-sm">
          {busy === "upload" ? "Importing…" : "Upload & Create Accounts"}
        </button>
      </section>
      <section className="mt-5 rounded-2xl border border-slate-200 bg-slate-50/70 p-6 sm:p-8 dark:border-slate-800 dark:bg-slate-900/60">
        <h2 className="text-lg font-bold text-slate-900 dark:text-slate-100">
          Student Credential &amp; Password Management
        </h2>
        <p className="mt-2 text-sm text-slate-600 dark:text-slate-400">
          To reset a student&apos;s password, view attendance, or deactivate student accounts, navigate to the Student Directory.
        </p>
        <Link
          href="/admin/students"
          className="ui-button mt-4 inline-flex items-center gap-1.5 text-sm"
        >
          Open Student Directory →
        </Link>
      </section>
      {error && (
        <p role="alert" className="mt-5 rounded-xl bg-red-50 px-4 py-3 text-sm text-red-700 dark:bg-red-950/40 dark:text-red-400">
          {error}
        </p>
      )}
      {result && (
        <section className="mt-5 rounded-2xl border border-slate-200 bg-white p-6 sm:p-8 dark:border-slate-800 dark:bg-slate-900">
          <h2 className="text-lg font-bold">Import Summary</h2>
          <dl className="mt-5 grid gap-4 sm:grid-cols-4">
            <div>
              <dt className="text-sm text-slate-500">Total Rows</dt>
              <dd className="text-2xl font-bold">{result.totalRows}</dd>
            </div>
            <div>
              <dt className="text-sm text-slate-500">Accounts Created</dt>
              <dd className="text-2xl font-bold text-emerald-700">{result.accountsCreated}</dd>
            </div>
            <div>
              <dt className="text-sm text-slate-500">Already Existing</dt>
              <dd className="text-2xl font-bold text-amber-700">{result.alreadyExisting}</dd>
            </div>
            <div>
              <dt className="text-sm text-slate-500">Invalid Rows</dt>
              <dd className="text-2xl font-bold text-red-700">{result.invalidRows}</dd>
            </div>
          </dl>
          {result.rows.some((row) => row.status !== "CREATED") && (
            <div className="mt-7 overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b text-slate-500">
                  <tr>
                    <th className="p-2">Row</th>
                    <th className="p-2">Name</th>
                    <th className="p-2">UID</th>
                    <th className="p-2">Email</th>
                    <th className="p-2">Status</th>
                    <th className="p-2">Reason</th>
                  </tr>
                </thead>
                <tbody>
                  {result.rows
                    .filter((row) => row.status !== "CREATED")
                    .map((row) => (
                      <tr key={row.row} className="border-b">
                        <td className="p-2">{row.row}</td>
                        <td className="p-2">{row.name}</td>
                        <td className="p-2">{row.uid}</td>
                        <td className="p-2">{row.email}</td>
                        <td className="p-2 font-semibold">{row.status}</td>
                        <td className="p-2">{row.reason}</td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </>
  );

  if (embedded) return content;
  return <main className="mx-auto max-w-6xl px-5 py-10 sm:px-8">{content}</main>;
}
