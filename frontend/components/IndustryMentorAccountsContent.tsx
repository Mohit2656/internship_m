"use client";

import { FormEvent, useCallback, useEffect, useRef, useState } from "react";
import { AxiosError } from "axios";
import { IndustryMentorAssignmentManager } from "@/components/IndustryMentorAssignmentManager";
import { ResetPasswordButton } from "@/components/ResetPasswordButton";
import { api, ApiError } from "@/lib/api";
import {
  IndustryMentorAccount,
  IndustryMentorAccountInput,
} from "@/lib/industry-mentor-accounts";

const emptyForm: IndustryMentorAccountInput = {
  email: "",
  password: "",
  name: "",
  companyName: "",
};

export function IndustryMentorAccountsContent({ embedded = false }: { embedded?: boolean } = {}) {
  const [accounts, setAccounts] = useState<IndustryMentorAccount[]>([]);
  const [selectedMentor, setSelectedMentor] = useState<IndustryMentorAccount | null>(null);
  const assignmentSectionRef = useRef<HTMLDivElement>(null);
  const [form, setForm] = useState<IndustryMentorAccountInput>(emptyForm);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [deactivatingId, setDeactivatingId] = useState<number | null>(null);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const load = useCallback(async () => {
    try {
      const { data } = await api.get<IndustryMentorAccount[]>("/admin/industry-mentor-accounts");
      setAccounts(data);
    } catch {
      setError("Unable to load industry mentor accounts.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  function update(field: keyof IndustryMentorAccountInput, value: string) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError("");
    setSuccess("");
    setSaving(true);
    try {
      const payload: IndustryMentorAccountInput = {
        email: form.email.trim(),
        password: form.password,
        ...(form.name?.trim() ? { name: form.name.trim() } : {}),
        ...(form.companyName?.trim() ? { companyName: form.companyName.trim() } : {}),
      };
      const { data } = await api.post<IndustryMentorAccount>("/admin/industry-mentor-accounts", payload);
      setAccounts((current) => [data, ...current.filter((item) => item.userId !== data.userId)]);
      setForm(emptyForm);
      setSuccess(`Industry mentor account created for ${data.email}. They can now sign in with the provided credentials.`);
    } catch (cause) {
      const response = (cause as AxiosError<ApiError>).response?.data;
      const fields = response?.fieldErrors ? Object.values(response.fieldErrors).join(" ") : "";
      setError(fields || response?.message || "Unable to create the industry mentor account.");
    } finally {
      setSaving(false);
    }
  }

  function openAssignmentSection(mentor: IndustryMentorAccount) {
    setSelectedMentor(mentor);
    requestAnimationFrame(() => {
      assignmentSectionRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
    });
  }

  function updateCount(mentorUserId: number, count: number) {
    setAccounts((current) =>
      current.map((item) => (item.userId === mentorUserId ? { ...item, assignedStudentCount: count } : item))
    );
    setSelectedMentor((current) =>
      current?.userId === mentorUserId ? { ...current, assignedStudentCount: count } : current
    );
  }

  async function deactivate(account: IndustryMentorAccount) {
    if (!window.confirm(`Deactivate industry mentor account for ${account.email}? Login will be disabled.`)) {
      return;
    }
    setError("");
    setSuccess("");
    setDeactivatingId(account.userId);
    try {
      await api.delete(`/admin/industry-mentor-accounts/${account.userId}`);
      setAccounts((current) => current.filter((item) => item.userId !== account.userId));
      setSelectedMentor((current) => (current?.userId === account.userId ? null : current));
      setSuccess(`${account.email} has been deactivated.`);
    } catch (cause) {
      const response = (cause as AxiosError<ApiError>).response?.data;
      setError(response?.message || "Unable to deactivate industry mentor account.");
    } finally {
      setDeactivatingId(null);
    }
  }

  const visibleAccounts = accounts.filter((item) => item.active);

  const content = (
    <>
      {!embedded && (
        <>
          <p className="text-sm font-semibold text-blue-700">III Cell workspace</p>
          <h1 className="mt-2 text-3xl font-bold tracking-tight">Industry Mentor Account Management</h1>
          <p className="mt-2 text-slate-600">Create and manage industry mentor login accounts for the active academic session.</p>
        </>
      )}
      <div className={`${embedded ? "" : "mt-8 "}grid gap-7 lg:grid-cols-[minmax(0,420px)_1fr]`}>
        <section className="rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
          <h2 className="text-xl font-bold">Create Industry Mentor</h2>
          <p className="mt-2 text-sm text-slate-600 dark:text-slate-400">
            Enter an email ID and password (minimum 8 characters) to provision an Industry Mentor account.
          </p>
          <form onSubmit={submit} className="mt-6 space-y-4">
            <label className="block">
              <span className="mb-1.5 block text-sm font-semibold">Email ID</span>
              <input
                type="email"
                required
                maxLength={254}
                value={form.email}
                onChange={(event) => update("email", event.target.value)}
                placeholder="mentor@company.com"
                className="w-full rounded-xl border border-slate-300 px-4 py-3 outline-none focus:border-blue-600 focus:ring-4 focus:ring-blue-100 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100"
              />
            </label>
            <label className="block">
              <span className="mb-1.5 block text-sm font-semibold">Password</span>
              <input
                type="password"
                required
                minLength={8}
                maxLength={72}
                value={form.password}
                onChange={(event) => update("password", event.target.value)}
                placeholder="Minimum 8 characters"
                className="w-full rounded-xl border border-slate-300 px-4 py-3 outline-none focus:border-blue-600 focus:ring-4 focus:ring-blue-100 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100"
              />
            </label>
            <label className="block">
              <span className="mb-1.5 block text-sm font-semibold">Name (Optional)</span>
              <input
                type="text"
                maxLength={150}
                value={form.name ?? ""}
                onChange={(event) => update("name", event.target.value)}
                placeholder="Industry mentor name"
                className="w-full rounded-xl border border-slate-300 px-4 py-3 outline-none focus:border-blue-600 focus:ring-4 focus:ring-blue-100 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100"
              />
            </label>
            <label className="block">
              <span className="mb-1.5 block text-sm font-semibold">Company Name (Optional)</span>
              <input
                type="text"
                maxLength={200}
                value={form.companyName ?? ""}
                onChange={(event) => update("companyName", event.target.value)}
                placeholder="Organization name"
                className="w-full rounded-xl border border-slate-300 px-4 py-3 outline-none focus:border-blue-600 focus:ring-4 focus:ring-blue-100 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100"
              />
            </label>

            {error && (
              <p role="alert" className="rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700 dark:bg-red-950/40 dark:text-red-400">
                {error}
              </p>
            )}
            {success && (
              <p role="status" className="rounded-lg bg-emerald-50 px-4 py-3 text-sm text-emerald-800 dark:bg-emerald-950/40 dark:text-emerald-400">
                {success}
              </p>
            )}
            <button disabled={saving} className="w-full">
              {saving ? "Creating…" : "Create Industry Mentor Account"}
            </button>
          </form>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
          <h2 className="text-xl font-bold">Existing Industry Mentors</h2>
          {loading ? (
            <p className="mt-6 text-slate-500">Loading industry mentors…</p>
          ) : visibleAccounts.length === 0 ? (
            <p className="mt-6 text-slate-500">No active industry mentor accounts in this session.</p>
          ) : (
            <div className="mt-5 space-y-3">
              {visibleAccounts.map((account) => (
                <article key={account.userId} className="rounded-xl border border-slate-200 p-4 dark:border-slate-800">
                  <div className="flex flex-wrap items-center justify-between gap-4">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <p className="font-semibold text-slate-900 dark:text-slate-100">
                          {account.name || account.email}
                        </p>
                        <span className="rounded-full bg-slate-100 px-2 py-1 text-xs font-semibold text-slate-700 dark:bg-slate-800 dark:text-slate-300">
                          Active
                        </span>
                      </div>
                      <p className="mt-1 break-words text-xs text-slate-500 dark:text-slate-400">{account.email}</p>
                      {account.companyName && (
                        <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">{account.companyName}</p>
                      )}
                    </div>
                    <div className="text-right">
                      <p className="text-xs uppercase tracking-wide text-slate-500 dark:text-slate-400">Assigned students</p>
                      <p className="text-xl font-bold">{account.assignedStudentCount ?? 0}</p>
                    </div>
                  </div>
                  <div className="mt-3 flex flex-wrap items-center gap-2">
                    <button
                      type="button"
                      onClick={() => openAssignmentSection(account)}
                      className="text-sm"
                    >
                      Manage Students
                    </button>
                    <ResetPasswordButton
                      userId={account.userId}
                      name={account.name || account.email}
                      email={account.email}
                      className="text-sm"
                    />
                    <button
                      type="button"
                      data-button-variant="outline"
                      disabled={deactivatingId === account.userId}
                      onClick={() => void deactivate(account)}
                      className="text-sm text-red-700"
                    >
                      {deactivatingId === account.userId ? "Deactivating…" : "Deactivate"}
                    </button>
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>
      </div>
      {selectedMentor && (
        <div ref={assignmentSectionRef} className="scroll-mt-24">
          <IndustryMentorAssignmentManager
            mentor={selectedMentor}
            onClose={() => setSelectedMentor(null)}
            onCountChanged={updateCount}
          />
        </div>
      )}
    </>
  );

  if (embedded) return content;
  return <main className="mx-auto max-w-7xl px-5 py-10 sm:px-8">{content}</main>;
}
