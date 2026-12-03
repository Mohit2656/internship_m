export type EditPermissionScope = "INTERNSHIP_DETAILS" | "STUDENT_PROFILE";
export type EditPermission = {
  scope: EditPermissionScope; internshipStarted: boolean; editable: boolean;
  status: "NOT_REQUIRED" | "LOCKED" | "ACTIVE" | "CONSUMED" | "REVOKED" | "EXPIRED";
  expiresAt: string | null;
};

export function permissionLabel(permission: EditPermission, role: "STUDENT" | "MENTOR" = "STUDENT"): string {
  if (role === "MENTOR") {
    if (permission.status === "NOT_REQUIRED") return "Editable by student until details are completed and saved";
    if (permission.editable) return `One edit active until ${new Date(permission.expiresAt!).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}`;
    if (permission.status === "EXPIRED") return "Locked — previous edit access expired. Grant edit access to allow edits.";
    if (permission.status === "CONSUMED") return "Locked — student saved previous changes. Grant edit access to allow edits.";
    if (permission.status === "REVOKED") return "Locked — edit access revoked. Grant edit access to allow edits.";
    return "Locked — student cannot edit until you grant access";
  }
  if (permission.status === "NOT_REQUIRED") return "Editable until details are completed and saved";
  if (permission.editable) return `One edit available until ${new Date(permission.expiresAt!).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}`;
  if (permission.status === "EXPIRED") return "Locked — previous edit access expired. Request access from mentor to edit.";
  if (permission.status === "CONSUMED") return "Locked — previous changes saved. Request access from mentor to edit again.";
  if (permission.status === "REVOKED") return "Locked — access revoked by mentor. Request access from mentor to edit.";
  return "Locked — ask your assigned mentor for edit access";
}
