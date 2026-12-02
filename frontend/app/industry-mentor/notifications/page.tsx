"use client";

import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { NotificationsContent } from "@/components/NotificationsContent";

export default function IndustryMentorNotificationsPage() {
  return (
    <ProtectedRoute role="INDUSTRY_MENTOR">
      <AppFrame>
        <NotificationsContent role="INDUSTRY_MENTOR" />
      </AppFrame>
    </ProtectedRoute>
  );
}
