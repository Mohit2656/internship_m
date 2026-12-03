"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { api } from "@/lib/api";
import { EditPermission, EditPermissionScope, permissionLabel } from "@/lib/edit-permissions";

export function StudentEditPermissionStatus({ scope, onChange }: { scope: EditPermissionScope; onChange?: (editable: boolean) => void }) {
  const [permission, setPermission] = useState<EditPermission | null>(null);
  const onChangeRef = useRef(onChange); onChangeRef.current = onChange;
  useEffect(() => { api.get<EditPermission[]>("/student/edit-permissions").then(({ data }) => {
    const current = data.find(value => value.scope === scope) ?? null; setPermission(current); if (current) onChangeRef.current?.(current.editable);
  }).catch(() => setPermission(null)); }, [scope]);
  if (!permission) return null;
  return <p className={`mt-3 rounded-xl px-4 py-3 text-sm ${permission.editable ? "bg-emerald-50 text-emerald-800" : "bg-amber-50 text-amber-900"}`}>{permissionLabel(permission)}</p>;
}

export function MentorEditPermissionPanel({ studentId }: { studentId: number }) {
  const [permissions, setPermissions] = useState<EditPermission[]>([]);
  const [busy, setBusy] = useState<EditPermissionScope | null>(null);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const load = useCallback(
    () =>
      api
        .get<EditPermission[]>(`/mentor/students/${studentId}/edit-permissions`)
        .then(({ data }) => setPermissions(data))
        .catch(() => setError("Edit permissions could not be loaded.")),
    [studentId]
  );

  useEffect(() => {
    void load();
  }, [load]);

  async function change(scope: EditPermissionScope, enabled: boolean) {
    setBusy(scope);
    setError("");
    setSuccess("");
    try {
      const { data } = await api.put<EditPermission[]>(`/mentor/students/${studentId}/edit-permissions`, {
        scope,
        enabled,
      });
      setPermissions(data);
      setSuccess(enabled ? "One-time edit access granted to student (valid for 24 hours)." : "Edit access revoked.");
    } catch {
      setError("Edit permission could not be changed.");
    } finally {
      setBusy(null);
    }
  }

  const internshipPermission = permissions.find((p) => p.scope === "INTERNSHIP_DETAILS");

  return (
    <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h3 className="text-base font-bold text-slate-900">Internship Details Edit Access</h3>
          <p className="mt-1 text-xs text-slate-500">
            When locked, student requires mentor permission to edit and save changes. Access is consumed on save or expires in 24 hours.
          </p>
        </div>
        {internshipPermission && (
          <span
            className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
              internshipPermission.editable
                ? "bg-emerald-100 text-emerald-800 border border-emerald-200"
                : internshipPermission.status === "NOT_REQUIRED"
                ? "bg-blue-100 text-blue-800 border border-blue-200"
                : "bg-amber-100 text-amber-800 border border-amber-200"
            }`}
          >
            {internshipPermission.editable
              ? "Access Active"
              : internshipPermission.status === "NOT_REQUIRED"
              ? "Not Saved Yet"
              : "Locked"}
          </span>
        )}
      </div>

      {error && <p role="alert" className="mt-3 text-xs text-red-600 bg-red-50 p-2.5 rounded-lg">{error}</p>}
      {success && <p role="status" className="mt-3 text-xs text-emerald-700 bg-emerald-50 p-2.5 rounded-lg">{success}</p>}

      {internshipPermission && (
        <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200/80 bg-slate-50 p-4">
          <div>
            <p className="text-sm font-semibold text-slate-900">Current Status</p>
            <p className="mt-0.5 text-xs text-slate-600">{permissionLabel(internshipPermission, "MENTOR")}</p>
          </div>
          {internshipPermission.status !== "NOT_REQUIRED" && (
            <button
              type="button"
              disabled={busy === "INTERNSHIP_DETAILS"}
              onClick={() => void change("INTERNSHIP_DETAILS", !internshipPermission.editable)}
              className={`rounded-lg px-3 py-1.5 text-xs font-semibold shadow-xs transition-colors ${
                internshipPermission.editable
                  ? "border border-red-300 bg-white text-red-700 hover:bg-red-50"
                  : "bg-blue-600 text-white hover:bg-blue-700"
              }`}
            >
              {busy === "INTERNSHIP_DETAILS"
                ? "Updating..."
                : internshipPermission.editable
                ? "Revoke Edit Access"
                : "Grant Edit Access"}
            </button>
          )}
        </div>
      )}
    </section>
  );
}
