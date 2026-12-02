"use client";

import { useCallback, useEffect, useState } from "react";
import { api } from "@/lib/api";

export interface SessionDriveItem {
  id: number;
  name?: string;
  label?: string;
  active?: boolean;
}

interface DriveConfigResponse {
  id: number | null;
  academicSessionId: number;
  driveName: string | null;
  primary: boolean;
  folderUrl: string | null;
  rootFolderId: string | null;
  rootFolderName: string | null;
  connectedEmail: string | null;
  connectionStatus: "CONNECTED" | "NOT_CONNECTED" | "CONNECTION_FAILED" | "FULL";
  storageLimitBytes: number | null;
  storageUsedBytes: number | null;
  storageAvailableBytes: number | null;
  usagePercent: number | null;
  storageWarningLevel: "NONE" | "WARNING_80" | "URGENT_90" | "FULL" | "UNAVAILABLE";
  full: boolean;
  quotaUnavailable: boolean;
  quotaCheckedAt: string | null;
  lastError: string | null;
  lastTestedAt: string | null;
  oauthConfigured: boolean;
  hasHistoricalEvidence: boolean;
}

function formatBytes(bytes: number | null | undefined): string {
  if (bytes === null || bytes === undefined || bytes < 0) return "—";
  if (bytes === 0) return "0 B";
  const units = ["B", "KB", "MB", "GB", "TB"];
  const idx = Math.min(units.length - 1, Math.floor(Math.log(bytes) / Math.log(1024)));
  const val = bytes / Math.pow(1024, idx);
  return `${val >= 10 ? val.toFixed(1) : val.toFixed(2)} ${units[idx]}`;
}

function StatusBadge({ status }: { status: DriveConfigResponse["connectionStatus"] }) {
  if (status === "CONNECTED") {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-2.5 py-1 text-xs font-medium text-emerald-700 ring-1 ring-emerald-200">
        <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
        Connected
      </span>
    );
  }
  if (status === "FULL") {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full bg-rose-100 px-2.5 py-1 text-xs font-semibold text-rose-800 ring-1 ring-rose-300">
        <span className="h-1.5 w-1.5 rounded-full bg-rose-600" />
        Full
      </span>
    );
  }
  if (status === "CONNECTION_FAILED") {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full bg-rose-50 px-2.5 py-1 text-xs font-medium text-rose-700 ring-1 ring-rose-200">
        <span className="h-1.5 w-1.5 rounded-full bg-rose-500" />
        Connection Failed
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1.5 rounded-full bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-600 ring-1 ring-slate-200">
      <span className="h-1.5 w-1.5 rounded-full bg-slate-400" />
      Not Connected
    </span>
  );
}

function StorageBar({ cfg }: { cfg: DriveConfigResponse }) {
  if (cfg.connectionStatus === "NOT_CONNECTED") return null;

  if (cfg.quotaUnavailable) {
    return (
      <div className="mt-3 rounded-lg border border-slate-200 bg-white px-3 py-2 text-[11px] text-slate-600">
        <span className="font-medium text-slate-700">Storage Quota:</span> Institutional / Shared Quota (limit not reported by Google)
        {cfg.storageUsedBytes !== null && (
          <span className="ml-2 text-slate-500">· Used: {formatBytes(cfg.storageUsedBytes)}</span>
        )}
      </div>
    );
  }

  if (cfg.storageLimitBytes === null || cfg.storageLimitBytes <= 0) return null;

  const pct = Math.min(100, Math.max(0, cfg.usagePercent ?? 0));
  const barColor =
    cfg.storageWarningLevel === "FULL" || cfg.storageWarningLevel === "URGENT_90"
      ? "bg-rose-600"
      : cfg.storageWarningLevel === "WARNING_80"
      ? "bg-amber-500"
      : "bg-emerald-500";

  return (
    <div className="mt-3 rounded-lg border border-slate-200 bg-white p-3">
      <div className="flex flex-wrap items-center justify-between gap-2 text-[11px]">
        <div className="font-medium text-slate-700">
          Storage: {formatBytes(cfg.storageUsedBytes)} used of {formatBytes(cfg.storageLimitBytes)} ({pct.toFixed(1)}%)
        </div>
        <div className="text-slate-600">Available: {formatBytes(cfg.storageAvailableBytes)}</div>
      </div>
      <div className="mt-1.5 h-2 w-full overflow-hidden rounded-full bg-slate-100">
        <div className={`h-full transition-all ${barColor}`} style={{ width: `${pct}%` }} />
      </div>
      {cfg.storageWarningLevel === "WARNING_80" && (
        <p className="mt-1.5 text-[11px] font-medium text-amber-700">
          Storage Warning: Over 80% used. Consider adding another Google Drive to avoid interruption.
        </p>
      )}
      {cfg.storageWarningLevel === "URGENT_90" && (
        <p className="mt-1.5 text-[11px] font-semibold text-rose-700">
          Urgent Storage Warning: Over 90% used. Add and authorize a backup Google Drive soon.
        </p>
      )}
      {cfg.storageWarningLevel === "FULL" && (
        <p className="mt-1.5 text-[11px] font-semibold text-rose-700">
          Drive Full: New uploads will automatically switch to another connected Drive with space, or queue safely until one is added.
        </p>
      )}
    </div>
  );
}

export function AcademicSessionDriveConfig({ sessions }: { sessions: SessionDriveItem[] }) {
  const [drivesBySession, setDrivesBySession] = useState<Record<number, DriveConfigResponse[]>>({});
  const [edits, setEdits] = useState<Record<number, { driveName: string; folderUrl: string }>>({});
  const [addingSession, setAddingSession] = useState<number | null>(null);
  const [newDriveForm, setNewDriveForm] = useState<{ driveName: string; folderUrl: string }>({
    driveName: "",
    folderUrl: "",
  });
  const [busyKey, setBusyKey] = useState<string | null>(null);
  const [banner, setBanner] = useState<{ type: "ok" | "err"; text: string } | null>(null);

  const loadSessionDrives = useCallback(async (sessionId: number) => {
    try {
      const { data } = await api.get<DriveConfigResponse[]>(`/admin/academic-sessions/${sessionId}/drives`);
      setDrivesBySession((prev) => ({ ...prev, [sessionId]: data }));
      setEdits((prev) => {
        const next = { ...prev };
        for (const d of data) {
          if (d.id && !next[d.id]) {
            next[d.id] = {
              driveName: d.driveName ?? "",
              folderUrl: d.folderUrl ?? "",
            };
          }
        }
        return next;
      });
    } catch {
      // ignore individual session errors
    }
  }, []);

  const loadAll = useCallback(async () => {
    if (!sessions.length) return;
    await Promise.all(sessions.map((s) => loadSessionDrives(s.id)));
  }, [sessions, loadSessionDrives]);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  useEffect(() => {
    if (typeof window === "undefined") return;
    const params = new URLSearchParams(window.location.search);
    const driveStatus = params.get("drive") || params.get("driveStatus");
    const driveError = params.get("driveError");
    if (driveStatus === "connected") {
      setBanner({ type: "ok", text: "Google Drive account connected successfully." });
      void loadAll();
    } else if (driveStatus === "failed" || driveError) {
      setBanner({ type: "err", text: driveError || "Google Drive OAuth connection failed." });
    }
  }, [loadAll]);

  const errMsg = (err: unknown, fallback: string) =>
    (err as { response?: { data?: { message?: string } } })?.response?.data?.message || fallback;

  const handleAddDrive = async (sessionId: number) => {
    setBanner(null);
    setBusyKey(`add-${sessionId}`);
    try {
      const { data } = await api.post<DriveConfigResponse>(`/admin/academic-sessions/${sessionId}/drives`, {
        driveName: newDriveForm.driveName.trim() || undefined,
        folderUrl: newDriveForm.folderUrl.trim(),
      });
      if (data.id) {
        setEdits((prev) => ({
          ...prev,
          [data.id!]: { driveName: data.driveName ?? "", folderUrl: data.folderUrl ?? "" },
        }));
      }
      setAddingSession(null);
      setNewDriveForm({ driveName: "", folderUrl: "" });
      await loadSessionDrives(sessionId);
      setBanner({ type: "ok", text: "Google Drive added. Now click Connect Google Drive to authorize it." });
    } catch (err) {
      setBanner({ type: "err", text: errMsg(err, "Could not add Google Drive.") });
    } finally {
      setBusyKey(null);
    }
  };

  const handleUpdateDrive = async (sessionId: number, driveId: number) => {
    setBanner(null);
    setBusyKey(`save-${driveId}`);
    try {
      const edit = edits[driveId] ?? { driveName: "", folderUrl: "" };
      await api.put(`/admin/academic-sessions/${sessionId}/drives/${driveId}`, {
        driveName: edit.driveName.trim() || undefined,
        folderUrl: edit.folderUrl.trim(),
      });
      await loadSessionDrives(sessionId);
      setBanner({ type: "ok", text: "Google Drive configuration updated." });
    } catch (err) {
      setBanner({ type: "err", text: errMsg(err, "Failed to update Google Drive.") });
    } finally {
      setBusyKey(null);
    }
  };

  const handleConnect = async (sessionId: number, driveId: number) => {
    setBanner(null);
    setBusyKey(`connect-${driveId}`);
    try {
      const { data } = await api.get<{ url: string }>(
        `/admin/academic-sessions/${sessionId}/drives/${driveId}/oauth-url`
      );
      window.location.href = data.url;
    } catch (err) {
      setBanner({ type: "err", text: errMsg(err, "Could not start Google Drive OAuth flow.") });
      setBusyKey(null);
    }
  };

  const handleTest = async (sessionId: number, driveId: number) => {
    setBanner(null);
    setBusyKey(`test-${driveId}`);
    try {
      const { data } = await api.post<DriveConfigResponse>(
        `/admin/academic-sessions/${sessionId}/drives/${driveId}/test`
      );
      await loadSessionDrives(sessionId);
      if (data.connectionStatus === "CONNECTED") {
        setBanner({ type: "ok", text: `Connection verified for ${data.rootFolderName || data.rootFolderId}.` });
      } else {
        setBanner({ type: "err", text: data.lastError || "Connection test failed." });
      }
    } catch (err) {
      setBanner({ type: "err", text: errMsg(err, "Connection test failed.") });
    } finally {
      setBusyKey(null);
    }
  };

  const handleSetPrimary = async (sessionId: number, driveId: number) => {
    setBanner(null);
    setBusyKey(`primary-${driveId}`);
    try {
      await api.post(`/admin/academic-sessions/${sessionId}/drives/${driveId}/set-primary`);
      await loadSessionDrives(sessionId);
      setBanner({ type: "ok", text: "Primary upload destination updated." });
    } catch (err) {
      setBanner({ type: "err", text: errMsg(err, "Could not switch primary Drive.") });
    } finally {
      setBusyKey(null);
    }
  };

  const handleDelete = async (sessionId: number, driveId: number) => {
    setBanner(null);
    setBusyKey(`del-${driveId}`);
    try {
      await api.delete(`/admin/academic-sessions/${sessionId}/drives/${driveId}`);
      await loadSessionDrives(sessionId);
      setBanner({ type: "ok", text: "Google Drive connection removed." });
    } catch (err) {
      setBanner({ type: "err", text: errMsg(err, "Could not remove Google Drive.") });
    } finally {
      setBusyKey(null);
    }
  };

  if (!sessions.length) return null;

  return (
    <section className="mt-6 rounded-2xl border border-slate-200 bg-white p-5">
      <div>
        <h2 className="text-base font-semibold text-slate-900">Google Drive Attendance Evidence Configuration</h2>
        <p className="mt-1 text-xs text-slate-600">
          Connect one or more Google Drives per academic session with independent Google accounts. When the primary Drive fills up,
          uploads automatically switch to another connected Drive in the same session while keeping all previous photographs accessible.
        </p>
      </div>

      {banner && (
        <div
          className={`mt-4 rounded-xl border px-3.5 py-2.5 text-xs ${
            banner.type === "ok"
              ? "border-emerald-200 bg-emerald-50 text-emerald-800"
              : "border-rose-200 bg-rose-50 text-rose-800"
          }`}
        >
          {banner.text}
        </div>
      )}

      <div className="mt-4 space-y-5">
        {sessions.map((s) => {
          const drives = drivesBySession[s.id] ?? [];
          const sessionName = s.label || s.name || `Session #${s.id}`;
          const allFull =
            drives.length > 0 &&
            drives.every((d) => d.full || d.connectionStatus === "FULL" || d.connectionStatus === "NOT_CONNECTED") &&
            drives.some((d) => d.full || d.connectionStatus === "FULL");

          return (
            <div key={s.id} className="rounded-xl border border-slate-200 bg-slate-50/70 p-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold text-slate-900">{sessionName}</span>
                  {s.active && (
                    <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[11px] font-medium text-indigo-700">
                      Active Session
                    </span>
                  )}
                  <span className="text-[11px] text-slate-500">({drives.length} Drive{drives.length === 1 ? "" : "s"})</span>
                </div>

                <button
                  type="button"
                  onClick={() => {
                    setAddingSession(addingSession === s.id ? null : s.id);
                    setNewDriveForm({ driveName: `Google Drive ${drives.length + 1}`, folderUrl: "" });
                  }}
                  className="rounded-lg bg-slate-900 px-3 py-1.5 text-xs font-medium text-white hover:bg-slate-800"
                >
                  + Add Google Drive
                </button>
              </div>

              {allFull && (
                <div className="mt-3 rounded-lg border border-rose-300 bg-rose-50 px-3 py-2 text-xs font-medium text-rose-800">
                  All connected Google Drives for {sessionName} are full. New attendance evidence is safely queued in temporary storage — add and authorize another Google Drive to resume uploads automatically.
                </div>
              )}

              {addingSession === s.id && (
                <div className="mt-3 rounded-xl border border-indigo-200 bg-white p-3.5">
                  <div className="text-xs font-semibold text-slate-800">Add New Google Drive Destination</div>
                  <div className="mt-2 grid gap-2 sm:grid-cols-3">
                    <input
                      type="text"
                      value={newDriveForm.driveName}
                      onChange={(e) => setNewDriveForm((prev) => ({ ...prev, driveName: e.target.value }))}
                      placeholder="Drive Name (e.g., Overflow Drive 2)"
                      className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900 focus:border-indigo-500 focus:outline-none"
                    />
                    <input
                      type="url"
                      value={newDriveForm.folderUrl}
                      onChange={(e) => setNewDriveForm((prev) => ({ ...prev, folderUrl: e.target.value }))}
                      placeholder="https://drive.google.com/drive/folders/..."
                      className="sm:col-span-2 rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900 focus:border-indigo-500 focus:outline-none"
                    />
                  </div>
                  <div className="mt-2.5 flex gap-2">
                    <button
                      type="button"
                      disabled={busyKey === `add-${s.id}` || !newDriveForm.folderUrl.trim()}
                      onClick={() => void handleAddDrive(s.id)}
                      className="rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-700 disabled:opacity-50"
                    >
                      {busyKey === `add-${s.id}` ? "Adding..." : "Save New Drive"}
                    </button>
                    <button
                      type="button"
                      onClick={() => setAddingSession(null)}
                      className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
                    >
                      Cancel
                    </button>
                  </div>
                </div>
              )}

              {drives.length === 0 ? (
                <p className="mt-3 text-xs text-slate-500">
                  No Google Drive configured for this session yet. Click <strong>+ Add Google Drive</strong> to set up the primary folder.
                </p>
              ) : (
                <div className="mt-3 space-y-3">
                  {drives.map((cfg) => {
                    const driveId = cfg.id!;
                    const edit = edits[driveId] ?? { driveName: cfg.driveName ?? "", folderUrl: cfg.folderUrl ?? "" };
                    return (
                      <div key={driveId} className="rounded-xl border border-slate-200 bg-white p-3.5">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <div className="flex flex-wrap items-center gap-2">
                            <span className="text-xs font-semibold text-slate-900">
                              {cfg.driveName || cfg.rootFolderName || `Drive #${driveId}`}
                            </span>
                            {cfg.primary && (
                              <span className="rounded-full bg-blue-50 px-2 py-0.5 text-[11px] font-semibold text-blue-700 ring-1 ring-blue-200">
                                Primary Destination
                              </span>
                            )}
                            {cfg.hasHistoricalEvidence && (
                              <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[10px] font-medium text-slate-600">
                                Holds Historical Evidence
                              </span>
                            )}
                          </div>
                          <StatusBadge status={cfg.connectionStatus} />
                        </div>

                        <div className="mt-2.5 grid gap-2 sm:grid-cols-3">
                          <input
                            type="text"
                            value={edit.driveName}
                            onChange={(e) =>
                              setEdits((prev) => ({
                                ...prev,
                                [driveId]: { ...edit, driveName: e.target.value },
                              }))
                            }
                            placeholder="Drive Display Name"
                            className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900 focus:border-indigo-500 focus:outline-none"
                          />
                          <input
                            type="url"
                            value={edit.folderUrl}
                            onChange={(e) =>
                              setEdits((prev) => ({
                                ...prev,
                                [driveId]: { ...edit, folderUrl: e.target.value },
                              }))
                            }
                            placeholder="https://drive.google.com/drive/folders/..."
                            className="sm:col-span-2 rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900 focus:border-indigo-500 focus:outline-none"
                          />
                        </div>

                        <div className="mt-2.5 flex flex-wrap gap-2">
                          <button
                            type="button"
                            disabled={busyKey !== null}
                            onClick={() => void handleUpdateDrive(s.id, driveId)}
                            className="rounded-lg bg-slate-900 px-2.5 py-1.5 text-xs font-medium text-white hover:bg-slate-800 disabled:opacity-50"
                          >
                            {busyKey === `save-${driveId}` ? "Saving..." : "Update"}
                          </button>
                          <button
                            type="button"
                            disabled={busyKey !== null}
                            onClick={() => void handleConnect(s.id, driveId)}
                            className="rounded-lg border border-indigo-200 bg-indigo-50 px-2.5 py-1.5 text-xs font-medium text-indigo-700 hover:bg-indigo-100 disabled:opacity-50"
                          >
                            {busyKey === `connect-${driveId}` ? "Redirecting..." : "Connect Google Drive"}
                          </button>
                          <button
                            type="button"
                            disabled={busyKey !== null}
                            onClick={() => void handleTest(s.id, driveId)}
                            className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                          >
                            {busyKey === `test-${driveId}` ? "Testing..." : "Test Connection"}
                          </button>
                          {!cfg.primary && (
                            <button
                              type="button"
                              disabled={busyKey !== null || cfg.full}
                              onClick={() => void handleSetPrimary(s.id, driveId)}
                              className="rounded-lg border border-blue-200 bg-blue-50 px-2.5 py-1.5 text-xs font-medium text-blue-700 hover:bg-blue-100 disabled:opacity-50"
                            >
                              {busyKey === `primary-${driveId}` ? "Switching..." : "Set as Primary"}
                            </button>
                          )}
                          <button
                            type="button"
                            disabled={busyKey !== null || cfg.hasHistoricalEvidence}
                            title={
                              cfg.hasHistoricalEvidence
                                ? "Cannot remove: this Drive holds historical attendance evidence"
                                : "Remove Drive configuration"
                            }
                            onClick={() => void handleDelete(s.id, driveId)}
                            className="rounded-lg border border-rose-200 bg-white px-2.5 py-1.5 text-xs font-medium text-rose-700 hover:bg-rose-50 disabled:opacity-40"
                          >
                            Remove
                          </button>
                        </div>

                        <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-1 text-[11px] text-slate-600">
                          {cfg.rootFolderId && (
                            <span>
                              Folder ID: <code className="rounded bg-slate-100 px-1 py-0.5 text-slate-800">{cfg.rootFolderId}</code>
                              {cfg.rootFolderName ? ` (${cfg.rootFolderName})` : ""}
                            </span>
                          )}
                          {cfg.connectedEmail && <span>Account: {cfg.connectedEmail}</span>}
                          {cfg.lastTestedAt && <span>Tested: {new Date(cfg.lastTestedAt).toLocaleString()}</span>}
                        </div>

                        <StorageBar cfg={cfg} />

                        {cfg.lastError && (
                          <p className="mt-2 text-xs text-rose-700">Error: {cfg.lastError}</p>
                        )}
                        {!cfg.oauthConfigured && (
                          <p className="mt-2 text-[11px] text-amber-700">
                            Google OAuth client credentials are not configured on the backend (`GOOGLE_DRIVE_CLIENT_ID` / `GOOGLE_DRIVE_CLIENT_SECRET`).
                          </p>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          );
        })}
      </div>
    </section>
  );
}
