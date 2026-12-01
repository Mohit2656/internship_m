"use client";

import { FormEvent, useState } from "react";
import { formatPpoPackageSummary, InternshipDetailsFormData, internshipWeeks } from "@/lib/internship-details";
import { OpenStreetMapWorkplacePicker } from "@/components/OpenStreetMapWorkplacePicker";

const WEEKDAYS: [string, string][] = [
  ["MONDAY", "Monday"],
  ["TUESDAY", "Tuesday"],
  ["WEDNESDAY", "Wednesday"],
  ["THURSDAY", "Thursday"],
  ["FRIDAY", "Friday"],
  ["SATURDAY", "Saturday"],
  ["SUNDAY", "Sunday"]
];

export function InternshipDetailsForm({ initial, saving, fieldErrors, geofenceRadiusMeters, workplaceCoordinatesLocked = false, onCancel, onSubmit }: { initial: InternshipDetailsFormData; saving: boolean; fieldErrors: Record<string,string>; geofenceRadiusMeters?: number | null; workplaceCoordinatesLocked?: boolean; onCancel?: () => void; onSubmit: (data: InternshipDetailsFormData) => void }) {
  const [data, setData] = useState<InternshipDetailsFormData>({
    ...initial,
    workingDays: initial.workingDays ?? ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
    workingDaysPerWeek: initial.workingDays?.length ? String(initial.workingDays.length) : (initial.workingDaysPerWeek || "5"),
  });
  const [locationPending, setLocationPending] = useState(false);
  const needsWorkplace = data.internshipMode === "OFFICE_REPORTING" || data.internshipMode === "HYBRID";
  const weeks = data.startDate && data.endDate ? internshipWeeks(data.startDate, data.endDate) : null;
  const dateError = data.startDate && data.endDate && weeks === null ? "End date must be after start date." : weeks && weeks > 520 ? "Internship duration cannot exceed 520 weeks (10 years)." : "";
  const otherTypeError = data.companyType === "OTHER" && !data.otherCompanyType?.trim() ? "Please specify your company type." : "";
  const scheduleError = (!data.workingDays || data.workingDays.length === 0) ? "Select at least one working day for your company schedule." : "";
  const rawPpo = String(data.ppoPackage ?? "").trim();
  const parsedPpo = rawPpo !== "" ? Number(rawPpo) : NaN;
  const ppoError = data.fullTimeEmploymentOffered === "true"
    ? (!rawPpo
      ? "Please enter your offered PPO annual package amount in INR."
      : !Number.isFinite(parsedPpo) || parsedPpo <= 0
        ? "PPO package amount must be greater than zero."
        : "")
    : "";
  const ppoSummary = data.fullTimeEmploymentOffered === "true" ? formatPpoPackageSummary?.(rawPpo) ?? null : null;
  const set = (field: keyof InternshipDetailsFormData, value: string) => setData(current => ({...current, [field]: value}));

  function toggleDay(day: string) {
    const current = data.workingDays ?? [];
    const next = current.includes(day)
      ? current.filter(d => d !== day)
      : [...current, day];
    setData(c => ({
      ...c,
      workingDays: next,
      workingDaysPerWeek: String(next.length)
    }));
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    if (locationPending || !!dateError || !!otherTypeError || !!scheduleError || !!ppoError) return;
    onSubmit({
      ...data,
      totalWeeks: weeks != null ? String(weeks) : (data.totalWeeks || ""),
      otherCompanyType: data.companyType === "OTHER" ? data.otherCompanyType.trim() : "",
      ppoPackage: data.fullTimeEmploymentOffered === "true" ? String(data.ppoPackage ?? "").trim() : "",
      workingDaysPerWeek: String(data.workingDays?.length ?? 5),
      workingDays: data.workingDays && data.workingDays.length > 0 ? data.workingDays : ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"]
    });
  }
  return <form onSubmit={submit} className="space-y-5"><FormSection title="1. Company Information"><Field label="Company Name" error={fieldErrors.companyName}><input maxLength={200} value={data.companyName} onChange={event => set("companyName", event.target.value)} className="input"/></Field><Field label="Type of Company" error={fieldErrors.companyType}><select value={data.companyType} onChange={event => set("companyType", event.target.value)} className="input"><option value="">Select company type</option><option value="IT">IT</option><option value="MANUFACTURING">Manufacturing</option><option value="CORE">Core</option><option value="OTHER">Other / Specify</option></select></Field>{data.companyType === "OTHER" && <Field label="Other Company Type (Specify)" error={fieldErrors.otherCompanyType || otherTypeError}><input maxLength={100} placeholder="Specify company type" value={data.otherCompanyType} onChange={event => set("otherCompanyType", event.target.value)} className="input"/></Field>}<Field wide label="Address of Company" error={fieldErrors.companyAddress}><textarea maxLength={1000} rows={3} value={data.companyAddress} onChange={event => set("companyAddress", event.target.value)} className="input resize-y"/></Field><Field label="Company Phone Number" error={fieldErrors.companyPhone}><input type="tel" value={data.companyPhone} onChange={event => set("companyPhone", event.target.value)} className="input"/></Field></FormSection>
    <FormSection title="2. Industry Supervisor"><Field label="Supervisor Name" error={fieldErrors.industrySupervisorName}><input maxLength={150} value={data.industrySupervisorName} onChange={event => set("industrySupervisorName", event.target.value)} className="input"/></Field><Field label="Designation" error={fieldErrors.industrySupervisorDesignation}><input maxLength={150} value={data.industrySupervisorDesignation} onChange={event => set("industrySupervisorDesignation", event.target.value)} className="input"/></Field><Field label="Contact Number" error={fieldErrors.industrySupervisorContact}><input type="tel" value={data.industrySupervisorContact} onChange={event => set("industrySupervisorContact", event.target.value)} className="input"/></Field></FormSection>
    <FormSection title="3. Internship Duration"><Field label="Duration in Months" error={fieldErrors.durationMonths}><input type="number" min="1" step="1" value={data.durationMonths} onChange={event => set("durationMonths", event.target.value)} className="input"/>{weeks != null && <span className="mt-2 block text-xs text-slate-500">Date range covers {weeks} week{weeks === 1 ? "" : "s"} (~{Math.max(1, Math.round(weeks / 4.33))} month{Math.max(1, Math.round(weeks / 4.33)) === 1 ? "" : "s"}).</span>}</Field><Field label="Start Date" error={fieldErrors.startDate}><input type="date" value={data.startDate} onChange={event => set("startDate", event.target.value)} className="input"/></Field><Field label="End Date" error={fieldErrors.endDate || dateError}><input type="date" min={data.startDate || undefined} value={data.endDate} onChange={event => set("endDate", event.target.value)} className="input"/></Field><Field label="Total Number of Weeks (calculated)" error={fieldErrors.totalWeeks}><input aria-label="Calculated internship weeks" readOnly type="number" value={weeks ?? ""} className="input bg-slate-50"/><span className="mt-2 block text-xs text-slate-500">Both dates count. Total weeks = days ÷ 7, rounded up. The last week ends on your internship end date. Weekly records are created after registration is complete.</span></Field></FormSection>
    <FormSection title="4. Internship Arrangement"><Field label="Internship Mode" error={fieldErrors.internshipMode}><select value={data.internshipMode} onChange={event => set("internshipMode", event.target.value)} className="input"><option value="">Select internship mode</option><option value="OFFICE_REPORTING">Office Reporting</option><option value="HYBRID">Hybrid</option><option value="ONLINE">Online</option><option value="COLLEGE_REPORTING">College Reporting</option></select></Field><Field label="Stipend Per Month (₹)" error={fieldErrors.stipendPerMonth}><input type="number" min="0" step="0.01" value={data.stipendPerMonth} onChange={event => set("stipendPerMonth", event.target.value)} className="input"/></Field><Field wide label="Full-Time Employment Opportunity after Internship - (PPO)" error={fieldErrors.fullTimeEmploymentOffered}><div className="flex gap-3">{[["true","Yes"],["false","No"]].map(([value,label]) => <label key={value} className={`cursor-pointer rounded-xl border px-5 py-3 text-sm font-semibold ${data.fullTimeEmploymentOffered === value ? "border-blue-700 bg-blue-50 text-blue-800" : "border-slate-300"}`}><input type="radio" name="employment" value={value} checked={data.fullTimeEmploymentOffered === value} onChange={event => setData(current => ({ ...current, fullTimeEmploymentOffered: event.target.value as "" | "true" | "false", ppoPackage: event.target.value === "true" ? current.ppoPackage : "" }))} className="mr-2"/>{label}</label>)}</div></Field>{data.fullTimeEmploymentOffered === "true" && <Field wide label="PPO Annual Package / CTC (₹)" error={fieldErrors.ppoPackage || ppoError}><input type="number" min="1" step="0.01" placeholder="Enter annual package in INR (e.g., 1200000 for 12 LPA)" value={data.ppoPackage ?? ""} onChange={event => set("ppoPackage", event.target.value)} className="input"/><span className="mt-2 block text-xs text-slate-500">Enter total annual CTC in INR (e.g., 1200000 = ₹12.00 LPA).{ppoSummary ? ` Entered package: ${ppoSummary}.` : ""}</span></Field>}</FormSection>
    <section className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8">
      <h2 className="text-lg font-bold">5. Company Working Schedule</h2>
      <p className="mt-1 text-sm text-slate-600">Specify your company&apos;s weekly schedule. Attendance and absence eligibility are calculated strictly against these working days.</p>
      <div className="mt-4">
        <label className="block text-sm font-semibold text-slate-800">Working Weekdays (Monday through Sunday)</label>
        <div className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-4 md:grid-cols-7">
          {WEEKDAYS.map(([day, label]) => {
            const checked = (data.workingDays ?? []).includes(day);
            return (
              <label key={day} className={`flex cursor-pointer items-center justify-center rounded-xl border p-3 text-center text-sm font-medium transition-colors ${checked ? "border-blue-600 bg-blue-50 font-semibold text-blue-900" : "border-slate-200 bg-white text-slate-700 hover:bg-slate-50"}`}>
                <input type="checkbox" className="sr-only" checked={checked} onChange={() => toggleDay(day)} />
                {label}
              </label>
            );
          })}
        </div>
        {scheduleError && <p role="alert" className="mt-2 text-xs text-red-700">{scheduleError}</p>}
        <div className="mt-4 flex items-center justify-between rounded-xl bg-slate-50 px-4 py-3 text-sm">
          <span className="text-slate-600">Calculated working days:</span>
          <span className="font-bold text-slate-900">{data.workingDays?.length ?? 0} days per week</span>
        </div>
      </div>
    </section>
    <section className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8"><h2 className="text-lg font-bold">6. Workplace location</h2><p className="mt-2 text-sm text-slate-600">{workplaceCoordinatesLocked ? "Location approved by mentor — coordinates locked. Approved workplace coordinates cannot be edited by students." : "Select the real office or reporting entrance for attendance verification—not only the city or a nearby landmark. Your confirmed pin requires approval from your assigned mentor."}</p><div className="mt-5"><OpenStreetMapWorkplacePicker value={data.workplace ?? null} address={data.companyAddress} onAddressChange={companyAddress => set("companyAddress", companyAddress)} name={data.companyName} geofenceRadiusMeters={geofenceRadiusMeters} disabled={saving || workplaceCoordinatesLocked} onPendingChange={setLocationPending} onSelect={workplace => setData(current => ({ ...current, workplace }))}/></div>{needsWorkplace && !data.workplace && <p className="mt-2 text-sm text-amber-800">Note: Select and confirm the workplace entrance on the map before finalizing registration for office or hybrid internships.</p>}{fieldErrors.workplace && <p role="alert" className="mt-2 text-sm text-red-700">{fieldErrors.workplace}</p>}</section>
    <div className="flex gap-3"><button disabled={saving || locationPending || !!dateError || !!otherTypeError || !!scheduleError || !!ppoError} className="text-sm">{saving ? "Saving…" : "Save Internship Details"}</button>{onCancel && <button data-button-variant="outline" type="button" onClick={onCancel} className="text-sm">Cancel</button>}</div>
  </form>;
}

function FormSection({ title, children }: { title: string; children: React.ReactNode }) { return <section className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8"><h2 className="text-lg font-bold">{title}</h2><div className="mt-5 grid gap-5 sm:grid-cols-2">{children}</div></section>; }
function Field({ label, error, wide, children }: { label: string; error?: string; wide?: boolean; children: React.ReactNode }) { return <label className={wide ? "sm:col-span-2" : ""}><span className="mb-2 block text-sm font-semibold">{label}</span>{children}{error && <span className="mt-1 block text-xs text-red-700">{error}</span>}</label>; }
