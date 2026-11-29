"use client";

import axios from "axios";
import Link from "next/link";
import { ChangeEvent, useCallback, useEffect, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { InternshipSlotsSection } from "@/components/InternshipSlotsSection";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { BackButton } from "@/components/BackButton";
import { DocumentPreviewModal } from "@/components/DocumentPreviewModal";
import { StudentCompletionGate } from "@/components/StudentCompletionGate";
import { WorkflowBadge } from "@/components/WorkflowBadge";
import { ApiError, api } from "@/lib/api";
import {
  DocumentType,
  fileSize,
  InternshipOnboarding,
  InternshipSource,
  sourceOptions,
} from "@/lib/internship-onboarding";
import {
  getSelectedInternship,
  setSelectedInternship,
} from "@/lib/internship-selection";
import { internshipDisplayLabel } from "@/lib/internship-label";

type SecondRequest = {
  id: number;
  status: "PENDING" | "APPROVED" | "REJECTED";
  rejectionReason: string | null;
};

export default function InternshipOnboardingPage() {
  const [activeTab, setActiveTab] = useState<1 | 2>(1);
  const [onboarding, setOnboarding] = useState<InternshipOnboarding | null>(null);
  const [secondRequest, setSecondRequest] = useState<SecondRequest | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState("");
  const [error, setError] = useState("");
  const [diaryConfirmed, setDiaryConfirmed] = useState(false);
  const [previewDoc, setPreviewDoc] = useState<{ id: number; name: string; contentType: string | null } | null>(null);

  const load = useCallback(async (tabNumber: 1 | 2) => {
    setLoading(true);
    setError("");
    try {
      const [obRes, reqsRes] = await Promise.all([
        api.get<InternshipOnboarding>("/student/internship-onboarding", {
          params: { internshipNumber: tabNumber },
        }),
        api.get<SecondRequest[]>("/student/second-internship-requests").catch(() => ({ data: [] as SecondRequest[] })),
      ]);
      setOnboarding(obRes.data);
      if (reqsRes.data.length > 0) {
        setSecondRequest(reqsRes.data[0]);
      } else {
        setSecondRequest(null);
      }
    } catch {
      setError("Internship onboarding could not be loaded.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const params = typeof window !== "undefined" ? new URLSearchParams(window.location.search) : null;
    const tabParam = params?.get("tab") || params?.get("internshipNumber");
    const tab = tabParam === "2" ? 2 : tabParam === "1" ? 1 : getSelectedInternship();
    setActiveTab(tab);
    setSelectedInternship(tab);
    setDiaryConfirmed(false);
    void load(tab);
  }, [load]);

  function handleTabChange(tab: 1 | 2) {
    setActiveTab(tab);
    setSelectedInternship(tab);
    setDiaryConfirmed(false);
    void load(tab);
  }

  function message(cause: unknown) {
    return axios.isAxiosError<ApiError>(cause)
      ? cause.response?.data?.message ?? "The request could not be completed."
      : "The request could not be completed.";
  }

  async function secure() {
    setBusy("secure");
    setError("");
    try {
      const res = await api.post<InternshipOnboarding>(
        "/student/internship-onboarding/secure",
        {},
        { params: { internshipNumber: activeTab } }
      );
      setOnboarding(res.data);
    } catch (cause) {
      setError(message(cause));
    } finally {
      setBusy("");
    }
  }

  async function selectSource(source: InternshipSource) {
    setBusy("source");
    setError("");
    try {
      const res = await api.put<InternshipOnboarding>(
        "/student/internship-onboarding/source",
        { source },
        { params: { internshipNumber: activeTab } }
      );
      setOnboarding(res.data);
    } catch (cause) {
      setError(message(cause));
    } finally {
      setBusy("");
    }
  }

  async function upload(type: DocumentType, event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file) return;
    setBusy(type);
    setError("");
    const body = new FormData();
    body.append("file", file);
    try {
      const res = await api.post<InternshipOnboarding>(
        `/student/internship-onboarding/documents/${type}`,
        body,
        {
          headers: { "Content-Type": "multipart/form-data" },
          params: { internshipNumber: activeTab },
        }
      );
      setOnboarding(res.data);
    } catch (cause) {
      setError(message(cause));
    } finally {
      setBusy("");
    }
  }

  async function confirmDiary() {
    setBusy("diary");
    setError("");
    try {
      const res = await api.post<InternshipOnboarding>(
        "/student/internship-onboarding/diary/confirm",
        {},
        { params: { internshipNumber: activeTab } }
      );
      setOnboarding(res.data);
    } catch (cause) {
      setError(message(cause));
    } finally {
      setBusy("");
    }
  }

  const slot2Blocked =
    activeTab === 2 &&
    (!secondRequest || secondRequest.status !== "APPROVED") &&
    onboarding?.workflowStatus === "NOT_SECURED";
  const hasApprovedSecondInternship = secondRequest?.status === "APPROVED";
  const activeInternshipLabel = internshipDisplayLabel(activeTab, hasApprovedSecondInternship);

  return (
    <ProtectedRoute role="STUDENT">
      <AppFrame>
        <StudentCompletionGate mode="core" sectionTitle="My Internships">
          <main className="mx-auto max-w-5xl px-4 py-6 sm:px-8 sm:py-10">
          <BackButton fallbackHref="/student/dashboard" fallbackLabel="Back to Dashboard" fixedFallback />
          <div className="mt-5">
            <p className="text-sm font-semibold text-blue-700">Internship registration</p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-950">Internship Onboarding &amp; Documents</h1>
            <p className="mt-2 text-slate-600">
              Complete required documentation and confirm diary receipt before entering company details.
            </p>
          </div>

          {/* Internship Slots & Requests */}
          <div className="mt-8">
            <InternshipSlotsSection
              activeTab={activeTab}
              onTabChange={handleTabChange}
              onOnboardingUpdated={() => void load(activeTab)}
            />
          </div>

          {error && <p role="alert" className="mt-6 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}

          {loading || !onboarding ? (
            <p className="py-20 text-center text-sm text-slate-500">Loading internship status…</p>
          ) : slot2Blocked ? (
            <div className="mt-8 rounded-2xl border border-amber-200 bg-amber-50 p-8 text-amber-900">
              <h2 className="font-bold text-lg">III Cell Approval Required for Internship 2</h2>
              <p className="mt-2 text-sm text-amber-800">
                You must have an approved request from the III Cell before starting the onboarding and documentation process for a second internship.
              </p>
              <div className="mt-6">
                <Link href="/student/internship/details?tab=2" className="ui-button text-sm">
                  View Internship 2 Request Status
                </Link>
              </div>
            </div>
          ) : (
            <div className="mt-8 space-y-5">
              {/* Status Header */}
              <section className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8">
                <div className="flex items-start justify-between gap-4">
                  <div>
                    <p className="text-xs font-bold uppercase tracking-[0.18em] text-slate-500">
                      {activeInternshipLabel} Status
                    </p>
                    <h2 className="mt-2 text-xl font-bold">Preparation &amp; Document Verification</h2>
                  </div>
                  <WorkflowBadge status={onboarding.workflowStatus} />
                </div>
                {onboarding.workflowStatus === "NOT_SECURED" && (
                  <div className="mt-6">
                    <p className="text-sm text-slate-600">
                      Once you have secured an offer for {activeInternshipLabel.toLowerCase()}, begin the registration workflow here.
                    </p>
                    <button
                      disabled={!!busy}
                      onClick={secure}
                      className="ui-button mt-4 text-sm"
                    >
                      {busy === "secure" ? "Starting…" : `Start Internship ${activeTab} Registration`}
                    </button>
                  </div>
                )}
              </section>

              {/* Step 1: Source */}
              {onboarding.id && (
                <section className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8">
                  <h2 className="text-lg font-bold">1. Internship Source</h2>
                  <p className="mt-2 text-sm text-slate-600">Select how this internship was secured.</p>
                  <div className="mt-4 grid gap-3 sm:grid-cols-3">
                    {sourceOptions.map((option) => (
                      <button
                        data-button-variant="outline"
                        key={option.value}
                        aria-pressed={onboarding.source === option.value}
                        disabled={!!busy}
                        onClick={() => selectSource(option.value)}
                        className={`rounded-xl border px-4 py-4 text-left text-sm font-semibold disabled:opacity-50 transition-colors ${
                          onboarding.source === option.value
                            ? "border-blue-700 bg-blue-50 text-blue-800"
                            : "border-slate-300 hover:border-blue-400"
                        }`}
                      >
                        <span className="mr-2">{onboarding.source === option.value ? "●" : "○"}</span>
                        {option.label}
                      </button>
                    ))}
                  </div>
                </section>
              )}

              {/* Step 2: Documents */}
              {onboarding.source && (
                <section className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8">
                  <div className="flex flex-wrap items-end justify-between gap-2">
                    <div>
                      <h2 className="text-lg font-bold">2. Required Documents</h2>
                      <p className="mt-2 text-sm text-slate-600">PDF, JPEG, or PNG · maximum 10 MB each</p>
                    </div>
                    <p className="text-sm font-bold text-blue-700">
                      {onboarding.documentsCompleted} of {onboarding.documentsRequired} completed
                    </p>
                  </div>
                  <div className="mt-5 divide-y divide-slate-100 rounded-xl border border-slate-200">
                    {onboarding.documents.map((document) => (
                      <div
                        key={document.documentType}
                        className="flex flex-col gap-3 px-4 py-4 sm:flex-row sm:items-center sm:justify-between"
                      >
                        <div className="min-w-0 flex-1">
                          <p className="text-sm font-semibold">
                            <span className={document.uploaded ? "text-emerald-600" : "text-slate-400"}>
                              {document.uploaded ? "✓" : "○"}
                            </span>{" "}
                            {document.documentTypeLabel}
                          </p>
                          <p className="mt-1 truncate text-xs text-slate-500">
                            {document.uploaded
                              ? `${document.originalFileName} · ${fileSize(document.fileSize)}`
                              : "Required"}
                          </p>
                        </div>
                        <div className="flex flex-wrap items-center gap-2 sm:shrink-0">
                          {document.uploaded && document.id && (
                            <button
                              type="button"
                              data-button-variant="outline"
                              disabled={!!busy}
                              onClick={() => setPreviewDoc({ id: document.id!, name: document.originalFileName || document.documentTypeLabel, contentType: document.contentType ?? null })}
                              className="text-xs"
                            >
                              View
                            </button>
                          )}
                          <label
                            data-button-variant={document.uploaded ? "outline" : undefined}
                            aria-disabled={!!busy || undefined}
                            className={`ui-button cursor-pointer text-xs ${
                              busy ? "pointer-events-none opacity-50" : ""
                            }`}
                          >
                            {busy === document.documentType ? "Uploading…" : document.uploaded ? "Replace" : "Upload"}
                            <input
                              type="file"
                              disabled={!!busy}
                              accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                              onChange={(event) => upload(document.documentType, event)}
                              className="sr-only"
                            />
                          </label>
                        </div>
                      </div>
                    ))}
                  </div>
                </section>
              )}

              {/* Step 3: Internship Diary */}
              {onboarding.source && (
                <section className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8">
                  <h2 className="text-lg font-bold">3. Internship Diary</h2>
                  {onboarding.diaryIssued ? (
                    <div className="mt-4 rounded-xl bg-emerald-50 p-4">
                      <p className="font-semibold text-emerald-800">✓ Internship Diary received</p>
                      <p className="mt-1 text-sm text-emerald-700">
                        Confirmed {onboarding.diaryIssuedAt && new Date(onboarding.diaryIssuedAt).toLocaleString()}
                      </p>
                      <Link
                        href={activeTab === 2 ? "/student/internship/details?tab=2" : "/student/internship/details"}
                        className="ui-button mt-5 inline-block text-sm"
                      >
                        {onboarding.workflowStatus === "INTERNSHIP_DETAILS_COMPLETE"
                          ? "View Internship Details"
                          : "Continue to Internship Details"}
                      </Link>
                    </div>
                  ) : (
                    <div className="mt-4">
                      <label className="flex items-start gap-3 text-sm font-medium">
                        <input
                          type="checkbox"
                          checked={diaryConfirmed}
                          onChange={(event) => setDiaryConfirmed(event.target.checked)}
                          className="mt-0.5 h-4 w-4"
                        />
                        I confirm that I have received my Internship Diary for {activeInternshipLabel}.
                      </label>
                      <button
                        disabled={!diaryConfirmed || !!busy}
                        onClick={confirmDiary}
                        className="ui-button mt-4 text-sm"
                      >
                        {busy === "diary" ? "Confirming…" : "Confirm Diary Received"}
                      </button>
                    </div>
                  )}
                </section>
              )}
            </div>
          )}
        </main>
        {previewDoc && (
          <DocumentPreviewModal
            contentType={previewDoc.contentType}
            downloadUrl={`/student/internship-onboarding/documents/${previewDoc.id}/download`}
            viewUrl={`/student/internship-onboarding/documents/${previewDoc.id}/view`}
            fileName={previewDoc.name}
            onClose={() => setPreviewDoc(null)}
          />
        )}
        </StudentCompletionGate>
      </AppFrame>
    </ProtectedRoute>
  );
}
