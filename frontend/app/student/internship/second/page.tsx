"use client";

import { useEffect, useState } from "react";
import axios from "axios";
import Link from "next/link";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { BackButton } from "@/components/BackButton";
import { InternshipDetailsForm } from "@/components/InternshipDetailsForm";
import { InternshipDetailsView } from "@/components/InternshipDetailsView";
import { InternshipLocationManager } from "@/components/InternshipLocationManager";
import { notifyStudentCompletionChanged } from "@/components/StudentCompletionGate";
import { api, ApiError } from "@/lib/api";
import {
  emptyInternshipDetails,
  InternshipDetails,
  InternshipDetailsFormData,
} from "@/lib/internship-details";
import { InternshipOnboarding } from "@/lib/internship-onboarding";

export default function SecondInternshipPage() {
  const [slot1, setSlot1] = useState<InternshipDetails | null>(null);
  const [existing, setExisting] = useState<InternshipDetails | null>(null);
  const [onboarding, setOnboarding] = useState<InternshipOnboarding | null>(null);
  const [requests, setRequests] = useState<{ id: number; status: "PENDING" | "APPROVED" | "REJECTED"; rejectionReason?: string | null; requestedAt?: string }[]>([]);
  const [geofenceRadiusMeters, setGeofenceRadiusMeters] = useState<number | null>(null);
  const [allowed, setAllowed] = useState(false);
  const [loading, setLoading] = useState(true);
  const [requesting, setRequesting] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    Promise.all([
      api.get<InternshipDetails[]>("/student/internship/all"),
      api.get<any[]>("/student/second-internship-requests"),
      api.get<InternshipOnboarding>("/student/internship-onboarding?internshipNumber=2").catch(() => ({ data: null })),
    ])
      .then(async ([d, r, ob]) => {
        const d1 = d.data.find((x) => x.internshipNumber === 1) ?? null;
        const slot2 = d.data.find((x) => x.internshipNumber === 2) ?? null;
        setSlot1(d1);
        setExisting(slot2);
        setRequests(Array.isArray(r.data) ? r.data : []);
        setAllowed(r.data.some((x) => x.status === "APPROVED"));
        setOnboarding(ob.data);
        if (slot2?.id) {
          try {
            const loc = await api.get<{ geofenceRadiusMeters?: number | null }>("/student/internship/location", {
              params: { internshipId: slot2.id },
            });
            setGeofenceRadiusMeters(loc.data?.geofenceRadiusMeters ?? null);
          } catch {
            setGeofenceRadiusMeters(null);
          }
        }
      })
      .catch(() => setError("Internship 2 permission could not be loaded."))
      .finally(() => setLoading(false));
  }, []);

  async function applyForSecond() {
    if (!slot1 || requesting) return;
    setRequesting(true);
    setError("");
    try {
      await api.post("/student/second-internship-requests");
      const [reqs, ob] = await Promise.all([
        api.get<any[]>("/student/second-internship-requests"),
        api.get<InternshipOnboarding>("/student/internship-onboarding?internshipNumber=2").catch(() => ({ data: null })),
      ]);
      setRequests(Array.isArray(reqs.data) ? reqs.data : []);
      setAllowed(reqs.data.some((x) => x.status === "APPROVED"));
      setOnboarding(ob.data);
    } catch (c) {
      if (axios.isAxiosError<ApiError>(c)) {
        setError(c.response?.data?.message ?? "Second internship request could not be submitted.");
      } else {
        setError("Second internship request could not be submitted.");
      }
    } finally {
      setRequesting(false);
    }
  }

  async function submit(data: InternshipDetailsFormData) {
    setSaving(true);
    setError("");
    setFieldErrors({});
    const payload = {
      ...data,
      companyName: data.companyName ? data.companyName.trim() : null,
      companyType: data.companyType || null,
      otherCompanyType: data.companyType === "OTHER" ? (data.otherCompanyType?.trim() || null) : null,
      companyAddress: data.companyAddress ? data.companyAddress.trim() : null,
      companyPhone: data.companyPhone ? data.companyPhone.trim() : null,
      industrySupervisorName: data.industrySupervisorName ? data.industrySupervisorName.trim() : null,
      industrySupervisorDesignation: data.industrySupervisorDesignation ? data.industrySupervisorDesignation.trim() : null,
      industrySupervisorContact: data.industrySupervisorContact ? data.industrySupervisorContact.trim() : null,
      durationMonths: data.durationMonths ? Number(data.durationMonths) : null,
      startDate: data.startDate || null,
      endDate: data.endDate || null,
      totalWeeks: data.totalWeeks ? Number(data.totalWeeks) : null,
      internshipMode: data.internshipMode || null,
      stipendPerMonth: String(data.stipendPerMonth ?? "").trim() !== "" ? Number(data.stipendPerMonth) : null,
      fullTimeEmploymentOffered: data.fullTimeEmploymentOffered === "true" ? true : data.fullTimeEmploymentOffered === "false" ? false : null,
      ppoPackage: data.fullTimeEmploymentOffered === "true" && String(data.ppoPackage ?? "").trim() !== "" ? Number(data.ppoPackage) : null,
      workplace: data.workplace || null,
    };
    try {
      const r = await api.post<InternshipDetails>("/student/internship/second", payload);
      setExisting(r.data);
      notifyStudentCompletionChanged();
      api.get<InternshipOnboarding>("/student/internship-onboarding?internshipNumber=2").then(ob => setOnboarding(ob.data)).catch(() => {});
    } catch (c) {
      if (axios.isAxiosError<ApiError>(c)) {
        setError(c.response?.data?.message ?? "Internship 2 could not be saved.");
        setFieldErrors(c.response?.data?.fieldErrors ?? {});
      }
    } finally {
      setSaving(false);
    }
  }

  const latestRequest = requests.length > 0 ? requests[0] : null;

  return (
    <ProtectedRoute role="STUDENT">
      <AppFrame>
        <main className="mx-auto max-w-5xl px-4 py-6 sm:px-8 sm:py-10">
          <BackButton fallbackHref="/student/internship" fallbackLabel="Back to Internships" />
          <p className="mt-4 text-sm font-semibold text-blue-700">Internship 2</p>
          <h1 className="mt-2 text-3xl font-bold">Second Internship</h1>
          {loading ? (
            <p className="mt-8">Loading…</p>
          ) : existing ? (
            <div className="mt-8 space-y-6">
              <InternshipDetailsView details={existing} />
              <InternshipLocationManager scope="student" internshipId={existing.id} />
              <div className="flex flex-wrap gap-3">
                <Link href="/student/internship/details?tab=2#edit" className="ui-button text-sm">
                  Edit Internship 2 Details
                </Link>
              </div>
            </div>
          ) : !slot1 ? (
            <section className="mt-8 rounded-2xl border border-amber-200 bg-amber-50 p-6 sm:p-8 text-amber-900">
              <h2 className="text-lg font-bold">Primary Internship Required</h2>
              <p className="mt-2 text-sm text-amber-800">
                Complete your primary mandatory internship registration before requesting a second internship slot.
              </p>
              <div className="mt-5">
                <Link href="/student/internship" className="ui-button text-sm">
                  Go to My Internships
                </Link>
              </div>
            </section>
          ) : !allowed && latestRequest?.status === "PENDING" ? (
            <section className="mt-8 rounded-2xl border border-amber-200 bg-amber-50 p-6 sm:p-8 text-amber-900">
              <h2 className="text-lg font-bold">Request Pending III Cell Approval</h2>
              <p className="mt-2 text-sm text-amber-800">
                Your second internship request has been submitted and is currently awaiting approval from the III Cell.
              </p>
              <div className="mt-5">
                <Link href="/student/internship?tab=2" className="ui-button text-sm" data-button-variant="outline">
                  View Status in My Internships
                </Link>
              </div>
            </section>
          ) : !allowed ? (
            <section className="mt-8 rounded-2xl border border-slate-200 bg-white p-6 sm:p-8">
              {latestRequest?.status === "REJECTED" && (
                <div className="mb-5 rounded-xl bg-red-50 p-4 text-sm text-red-900">
                  <p className="font-semibold">Previous Request Rejected</p>
                  <p className="mt-1 text-red-800">
                    Reason: {latestRequest.rejectionReason || "No rejection reason provided."}
                  </p>
                </div>
              )}
              <h2 className="text-xl font-bold text-slate-900">Apply for Second Internship</h2>
              <p className="mt-2 text-sm text-slate-600">
                III Cell approval is required before registering a second internship slot.
              </p>
              <div className="mt-6 flex flex-wrap gap-3">
                <button
                  type="button"
                  disabled={requesting}
                  onClick={() => void applyForSecond()}
                  className="ui-button text-sm"
                >
                  {requesting ? "Submitting Request…" : "Apply for Second Internship"}
                </button>
                <Link href="/student/internship?tab=2" className="ui-button text-sm" data-button-variant="outline">
                  View in My Internships
                </Link>
              </div>
            </section>
          ) : onboarding?.workflowStatus !== "DIARY_ISSUED" && onboarding?.workflowStatus !== "INTERNSHIP_DETAILS_COMPLETE" ? (
            <section className="mt-8 rounded-2xl border border-amber-200 bg-amber-50 p-8 text-amber-900">
              <h2 className="text-lg font-bold">Initial Internship Information Required</h2>
              <p className="mt-2 text-sm text-amber-800">
                Complete Step 1 (Source, Required Documents, and Diary Confirmation) before entering company details for Internship 2.
              </p>
              <div className="mt-6">
                <Link href="/student/internship?tab=2" className="ui-button text-sm">
                  Go to Initial Information Form
                </Link>
              </div>
            </section>
          ) : (
            <div className="mt-8">
              <InternshipDetailsForm
                initial={emptyInternshipDetails}
                saving={saving}
                fieldErrors={fieldErrors}
                geofenceRadiusMeters={geofenceRadiusMeters}
                onSubmit={submit}
              />
            </div>
          )}
          {error && (
            <p role="alert" className="mt-4 text-red-700">
              {error}
            </p>
          )}
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
