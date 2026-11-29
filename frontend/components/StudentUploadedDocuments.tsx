"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { DocumentPreviewModal } from "@/components/DocumentPreviewModal";
import { api } from "@/lib/api";
import { downloadDocument, fileSize, InternshipOnboarding } from "@/lib/internship-onboarding";

export function StudentUploadedDocuments() {
  const [slots, setSlots] = useState<{ label: string; tab: 1 | 2; data: InternshipOnboarding }[]>([]);
  const [loadingUploaded, setLoadingUploaded] = useState(true);
  const [previewDoc, setPreviewDoc] = useState<{ id: number; name: string; contentType: string | null } | null>(null);

  useEffect(() => {
    let active = true;
    Promise.all([
      api.get<InternshipOnboarding>("/student/internship-onboarding", { params: { internshipNumber: 1 } }).then((r) => r.data).catch(() => null),
      api.get<InternshipOnboarding>("/student/internship-onboarding", { params: { internshipNumber: 2 } }).then((r) => r.data).catch(() => null),
    ])
      .then(([ob1, ob2]) => {
        if (!active) return;
        const next: { label: string; tab: 1 | 2; data: InternshipOnboarding }[] = [];
        if (ob1 && ob1.workflowStatus !== "NOT_SECURED") {
          next.push({ label: ob2 && ob2.workflowStatus !== "NOT_SECURED" ? "Internship 1" : "Mandatory Internship", tab: 1, data: ob1 });
        }
        if (ob2 && ob2.workflowStatus !== "NOT_SECURED") {
          next.push({ label: "Internship 2", tab: 2, data: ob2 });
        }
        setSlots(next);
      })
      .finally(() => {
        if (active) setLoadingUploaded(false);
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <section className="mt-10 space-y-5" aria-labelledby="uploaded-documents-heading">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 id="uploaded-documents-heading" className="text-xl font-bold text-slate-950">Uploaded Onboarding Documents</h2>
          <p className="mt-1 text-sm text-slate-600">Preview or download the documents submitted for your internship registration.</p>
        </div>
        <Link href="/student/internship" className="ui-button text-xs" data-button-variant="outline">
          Manage Uploads
        </Link>
      </div>

      {loadingUploaded ? (
        <p className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-500">Loading your uploaded documents…</p>
      ) : slots.length === 0 ? (
        <p className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-600">
          No active internship registration found yet. Once you start registration under{" "}
          <Link href="/student/internship" className="font-semibold text-blue-700 hover:underline">My Internships</Link>, your uploaded documents will appear here.
        </p>
      ) : (
        <div className="space-y-4">
          {slots.map(({ label, tab, data }) => (
            <div key={tab} className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h3 className="text-base font-bold text-slate-950">{label}</h3>
                <span className="text-xs font-semibold text-blue-700">
                  {data.documentsCompleted} of {data.documentsRequired} uploaded
                </span>
              </div>
              <div className="mt-4 divide-y divide-slate-100 rounded-xl border border-slate-200">
                {data.documents.map((doc) => (
                  <div key={doc.documentType} className="flex flex-col gap-3 px-4 py-3 text-sm sm:flex-row sm:items-center sm:justify-between">
                    <div className="min-w-0 flex-1">
                      <p className="font-semibold text-slate-900">
                        <span className={doc.uploaded ? "text-emerald-600" : "text-slate-400"}>{doc.uploaded ? "✓" : "○"}</span>{" "}
                        {doc.documentTypeLabel}
                      </p>
                      <p className="mt-0.5 truncate text-xs text-slate-500">
                        {doc.uploaded ? `${doc.originalFileName} · ${fileSize(doc.fileSize)}` : "Not uploaded yet"}
                      </p>
                    </div>
                    {doc.uploaded && doc.id ? (
                      <div className="flex flex-wrap items-center gap-2 sm:shrink-0">
                        <button
                          type="button"
                          data-button-variant="outline"
                          className="text-xs"
                          onClick={() => setPreviewDoc({ id: doc.id!, name: doc.originalFileName || doc.documentTypeLabel, contentType: doc.contentType ?? null })}
                        >
                          View
                        </button>
                        <button
                          type="button"
                          data-button-variant="outline"
                          className="text-xs"
                          onClick={() => void downloadDocument(`/student/internship-onboarding/documents/${doc.id}/download`, doc.originalFileName || "document")}
                        >
                          Download
                        </button>
                      </div>
                    ) : (
                      <Link href={`/student/internship?tab=${tab}`} className="text-xs font-semibold text-blue-700 hover:underline">
                        Upload →
                      </Link>
                    )}
                  </div>
                ))}
              </div>
            </div>
          ))}
        </div>
      )}

      {previewDoc && (
        <DocumentPreviewModal
          contentType={previewDoc.contentType}
          downloadUrl={`/student/internship-onboarding/documents/${previewDoc.id}/download`}
          viewUrl={`/student/internship-onboarding/documents/${previewDoc.id}/view`}
          fileName={previewDoc.name}
          onClose={() => setPreviewDoc(null)}
        />
      )}
    </section>
  );
}

