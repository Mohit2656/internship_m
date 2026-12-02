"use client";

import { AppFrame } from "@/components/AppFrame";
import { ChangePasswordForm } from "@/components/ChangePasswordForm";
import { ProtectedRoute } from "@/components/ProtectedRoute";

export default function IndustryMentorChangePasswordPage() {
  return (
    <ProtectedRoute role="INDUSTRY_MENTOR">
      <AppFrame>
        <ChangePasswordForm destination="/industry-mentor/dashboard" />
      </AppFrame>
    </ProtectedRoute>
  );
}
