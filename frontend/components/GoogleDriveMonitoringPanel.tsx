"use client";

import { useCallback, useEffect, useState } from "react";
import { api } from "@/lib/api";

interface FailedArchiveItem {
  archiveId: number;
  studentName: string;
  uid: string;
  internshipNumber: number;
  attendanceDate: string;
  fileName: string;
  uploadStatus: string;
  retryCount: number;
  failureReason: string | null;
}

interface DriveMonitoringSummary {
  academicSessionId: number;
  connectionStatus: "CONNECTED" | "NOT_CONNECTED" | "CONNECTION_FAILED" | "FULL";
  activeDriveName: string | null;
  activeDriveEmail: string | null;
  allDrivesFull: boolean;
  totalEvidenceFiles: number;
  uploadedFiles: number;
  pendingUploads: number;
  failedUploads: number;
  tempStorageUsableBytes: number;
  tempStorageTotalBytes: number;
  tempStagingUsedBytes: number;
  lastSuccessfulUpload: string | null;
  failedItems: FailedArchiveItem[];
}

function formatBytes(bytes: number | null | undefined): string {
  if (bytes === null || bytes === undefined || bytes < 0) return "Unavailable";
  if (bytes === 0) return "0 B";
  const units = ["B", "KB", "MB", "GB", "TB"];
  const idx = Math.min(units.length - 1, Math.floor(Math.log(bytes) / Math.log(1024)));
  const val = bytes / Math.pow(1024, idx);
  return `${val >= 10 ? val.toFixed(1) : val.toFixed(2)} ${units[idx]}`;
}

export function GoogleDriveMonitoringPanel({ sessionId }: { sessionId: number | null | undefined }) {
  const [summary, setSummary] = useState<DriveMonitoringSummary | null>(null);
  const [loading, setLoading] = useState(false);
  const [retryingId, setRetryingId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!sessionId) {
      setSummary(null);
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const { data } = await api.get<DriveMonitoringSummary>("/admin/google-drive/monitoring", {
        params: { sessionId },
      });
      setSummary(data);
    } catch {
      setError("Could not load Google Drive upload monitoring metrics.");
    } finally {
      setLoading(false);
    }
  }, [sessionId]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleRetry = async (archiveId: number) => {
    setRetryingId(archiveId);
    setError(null);
    try {
      await api.post(`/admin/google-drive/retry/${archiveId}`);
      await load();
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message
        || "Retry failed.";
      setError(msg);
    } finally {
      setRetryingId(null);
    }
  };

  if (!sessionId) return null;

  return (
    <section className="rounded-2xl border border-slate-200 bg-white p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-base font-semibold text-slate-900">Google Drive Evidence Upload Monitoring</h2>
          <p className="mt-0.5 text-xs text-slate-600">
            Track asynchronous archival, active destination Drive, and backend temporary staging disk health.
          </p>
        </div>
        <button
          type="button"
          onClick={() => void load()}
          disabled={loading}
          className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
        >
          {loading ? "Refreshing..." : "Refresh"}
        </button>
      </div>

      {error && (
        <div className="mt-3 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2 text-xs text-rose-700">
          {error}
        </div>
      )}

      {summary?.allDrivesFull && (
        <div className="mt-3 rounded-xl border border-rose-300 bg-rose-50 px-3.5 py-2.5 text-xs font-medium text-rose-800">
          All Google Drives for this session are full. Pending evidence is safely held in temporary storage and will upload automatically as soon as you connect another Drive in Academic Sessions.
        </div>
      )}

      {summary && (
        <>
          <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-6">
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
              <div className="text-[11px] font-medium text-slate-500">Active Drive</div>
              <div className="mt-1 truncate text-xs font-semibold text-slate-900" title={summary.activeDriveEmail ?? ""}>
                {summary.activeDriveName || "Not Configured"}
              </div>
              <div className="mt-0.5 text-[10px] text-slate-500">
                {summary.connectionStatus === "CONNECTED"
                  ? "Connected"
                  : summary.connectionStatus === "FULL"
                  ? "Full"
                  : summary.connectionStatus === "CONNECTION_FAILED"
                  ? "Connection Failed"
                  : "Not Connected"}
              </div>
            </div>
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
              <div className="text-[11px] font-medium text-slate-500">Total Files</div>
              <div className="mt-1 text-lg font-semibold text-slate-900">{summary.totalEvidenceFiles}</div>
            </div>
            <div className="rounded-xl border border-emerald-200 bg-emerald-50/70 p-3">
              <div className="text-[11px] font-medium text-emerald-700">Uploaded</div>
              <div className="mt-1 text-lg font-semibold text-emerald-800">{summary.uploadedFiles}</div>
            </div>
            <div className="rounded-xl border border-amber-200 bg-amber-50/70 p-3">
              <div className="text-[11px] font-medium text-amber-700">Pending / Queued</div>
              <div className="mt-1 text-lg font-semibold text-amber-800">{summary.pendingUploads}</div>
            </div>
            <div className="rounded-xl border border-rose-200 bg-rose-50/70 p-3">
              <div className="text-[11px] font-medium text-rose-700">Failed</div>
              <div className="mt-1 text-lg font-semibold text-rose-800">{summary.failedUploads}</div>
            </div>
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
              <div className="text-[11px] font-medium text-slate-500">Temp Disk Free</div>
              <div className="mt-1 text-xs font-semibold text-slate-900">
                {formatBytes(summary.tempStorageUsableBytes)}
              </div>
              <div className="mt-0.5 text-[10px] text-slate-500">
                Staged: {formatBytes(summary.tempStagingUsedBytes)}
              </div>
            </div>
          </div>

          {summary.lastSuccessfulUpload && (
            <p className="mt-2.5 text-[11px] text-slate-500">
              Last successful upload: {new Date(summary.lastSuccessfulUpload).toLocaleString()}
            </p>
          )}

          {summary.failedItems.length > 0 && (
            <div className="mt-4 overflow-x-auto rounded-xl border border-slate-200">
              <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
                <thead className="bg-slate-50 text-[11px] font-semibold uppercase tracking-wide text-slate-600">
                  <tr>
                    <th className="px-3 py-2.5">Student</th>
                    <th className="px-3 py-2.5">Internship</th>
                    <th className="px-3 py-2.5">Date</th>
                    <th className="px-3 py-2.5">File</th>
                    <th className="px-3 py-2.5">Retries</th>
                    <th className="px-3 py-2.5">Failure Reason</th>
                    <th className="px-3 py-2.5 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 bg-white">
                  {summary.failedItems.map((item) => (
                    <tr key={item.archiveId}>
                      <td className="px-3 py-2.5 font-medium text-slate-900">
                        {item.studentName}
                        <span className="ml-1.5 text-[11px] font-normal text-slate-500">({item.uid})</span>
                      </td>
                      <td className="px-3 py-2.5 text-slate-700">#{item.internshipNumber}</td>
                      <td className="px-3 py-2.5 text-slate-700">{item.attendanceDate}</td>
                      <td className="px-3 py-2.5 font-mono text-[11px] text-slate-700">{item.fileName}</td>
                      <td className="px-3 py-2.5 text-slate-700">{item.retryCount}</td>
                      <td className="max-w-xs truncate px-3 py-2.5 text-rose-700" title={item.failureReason ?? ""}>
                        {item.failureReason || "Upload failed"}
                      </td>
                      <td className="px-3 py-2.5 text-right">
                        <button
                          type="button"
                          disabled={retryingId === item.archiveId}
                          onClick={() => void handleRetry(item.archiveId)}
                          className="rounded-lg bg-slate-900 px-2.5 py-1 text-[11px] font-medium text-white hover:bg-slate-800 disabled:opacity-50"
                        >
                          {retryingId === item.archiveId ? "Retrying..." : "Retry"}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </section>
  );
}
