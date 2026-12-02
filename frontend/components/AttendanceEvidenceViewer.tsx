"use client";

import { useState } from "react";
import { api } from "@/lib/api";

interface EvidenceArchiveItem {
  id: number;
  attendanceId: number;
  evidenceKind: string;
  submissionMethod: string;
  fileName: string;
  mimeType: string;
  fileSizeBytes: number | null;
  uploadStatus: "PENDING" | "UPLOADING" | "UPLOADED" | "FAILED";
  readyForUpload: boolean;
  lastError: string | null;
  uploadedAt: string | null;
}

const KIND_LABELS: Record<string, string> = {
  CAMERA_PHOTO: "Camera Photo",
  GEOTAGGED_PHOTO: "Geotagged Photo",
  ONLINE_PHOTO: "Online Attendance Photo",
  ONLINE_WORK_JSON: "Online Work Summary (JSON)",
  ONLINE_WORK_ATTACHMENT: "Online Work Attachment",
};

function statusStyle(status: EvidenceArchiveItem["uploadStatus"]) {
  if (status === "UPLOADED") return "bg-emerald-50 text-emerald-700 border-emerald-200";
  if (status === "FAILED") return "bg-rose-50 text-rose-700 border-rose-200";
  return "bg-amber-50 text-amber-700 border-amber-200";
}

export function AttendanceEvidenceViewer({
  role,
  attendanceId,
}: {
  role: "ADMIN" | "MENTOR";
  attendanceId: number;
}) {
  const [open, setOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [items, setItems] = useState<EvidenceArchiveItem[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [previewTitle, setPreviewTitle] = useState<string>("");

  const prefix = role === "ADMIN" ? "admin" : "mentor";

  const toggle = async () => {
    if (open) {
      setOpen(false);
      setPreviewUrl(null);
      return;
    }
    setOpen(true);
    if (items !== null) return;
    setLoading(true);
    setError(null);
    try {
      const { data } = await api.get<EvidenceArchiveItem[]>(
        `/${prefix}/attendance/${attendanceId}/evidence/archives`
      );
      setItems(data);
    } catch {
      setError("Could not load Drive evidence status.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="mt-1.5">
      <button
        type="button"
        onClick={() => void toggle()}
        className="inline-flex items-center gap-1 rounded-md border border-slate-200 bg-white px-2 py-0.5 text-[11px] font-medium text-slate-700 hover:bg-slate-50"
      >
        {open ? "Hide Evidence" : "View Evidence"}
      </button>

      {open && (
        <div className="mt-2 rounded-lg border border-slate-200 bg-slate-50 p-2.5 text-xs">
          {loading && <div className="text-slate-500">Loading evidence...</div>}
          {error && <div className="text-rose-700">{error}</div>}
          {!loading && !error && items && items.length === 0 && (
            <div className="text-slate-500">No Drive evidence archived for this record.</div>
          )}
          {!loading && !error && items && items.length > 0 && (
            <div className="space-y-2">
              {items.map((item) => {
                const contentUrl = `/api/v1/${prefix}/attendance/evidence/${item.id}/content`;
                const isImage = item.mimeType?.startsWith("image/");
                return (
                  <div key={item.id} className="rounded-md border border-slate-200 bg-white p-2">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div>
                        <span className="font-medium text-slate-800">
                          {KIND_LABELS[item.evidenceKind] || item.evidenceKind}
                        </span>
                        <span className="ml-2 font-mono text-[10px] text-slate-500">{item.fileName}</span>
                      </div>
                      <span
                        className={`rounded-full border px-2 py-0.5 text-[10px] font-medium ${statusStyle(
                          item.uploadStatus
                        )}`}
                      >
                        {item.uploadStatus === "UPLOADED"
                          ? "Uploaded to Drive"
                          : item.uploadStatus === "FAILED"
                          ? "Upload Failed"
                          : item.readyForUpload
                          ? "Queued / Uploading"
                          : "Awaiting Mentor Approval"}
                      </span>
                    </div>

                    {item.lastError && item.uploadStatus !== "UPLOADED" && (
                      <p className="mt-1 text-[11px] text-rose-700">{item.lastError}</p>
                    )}

                    {item.uploadStatus === "UPLOADED" && (
                      <div className="mt-1.5 flex flex-wrap gap-2">
                        {isImage && (
                          <button
                            type="button"
                            onClick={() => {
                              setPreviewUrl(contentUrl);
                              setPreviewTitle(item.fileName);
                            }}
                            className="rounded border border-indigo-200 bg-indigo-50 px-2 py-0.5 text-[11px] font-medium text-indigo-700 hover:bg-indigo-100"
                          >
                            Preview Photo
                          </button>
                        )}
                        <a
                          href={contentUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-[11px] font-medium text-slate-700 hover:bg-slate-100"
                        >
                          Open / Download
                        </a>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}

          {previewUrl && (
            <div className="mt-2 rounded-md border border-slate-200 bg-white p-2">
              <div className="mb-1.5 flex items-center justify-between">
                <span className="font-mono text-[11px] text-slate-600">{previewTitle}</span>
                <button
                  type="button"
                  onClick={() => setPreviewUrl(null)}
                  className="text-[11px] font-medium text-slate-500 hover:text-slate-800"
                >
                  Close
                </button>
              </div>
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img
                src={previewUrl}
                alt={previewTitle}
                className="max-h-64 w-auto rounded border border-slate-100 object-contain"
              />
            </div>
          )}
        </div>
      )}
    </div>
  );
}
