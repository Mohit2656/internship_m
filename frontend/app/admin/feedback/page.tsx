"use client";

import { useEffect, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { AcademicSessionPicker } from "@/components/AcademicSessionPicker";
import { AdminDirectMessages } from "@/components/AdminDirectMessages";
import { FeedbackDirectory } from "@/components/FeedbackDirectory";
import { useAcademicSessions } from "@/lib/academic-sessions";
import { api } from "@/lib/api";
import { IndustryMentorDirectMessage } from "@/lib/industry-mentor-accounts";

type AdminFeedbackTab = "student-feedback" | "direct-messages";

export default function AdminFeedbackPage() {
  const session = useAcademicSessions();
  const [activeTab, setActiveTab] = useState<AdminFeedbackTab>("student-feedback");
  const [initialMentorId, setInitialMentorId] = useState<number | null>(null);
  const [unreadDmCount, setUnreadDmCount] = useState(0);

  useEffect(() => {
    if (typeof window !== "undefined") {
      const params = new URLSearchParams(window.location.search);
      if (params.get("tab") === "direct-messages") {
        setActiveTab("direct-messages");
      }
      const mId = params.get("mentorId");
      if (mId && !Number.isNaN(Number(mId))) {
        setInitialMentorId(Number(mId));
      }
    }
  }, []);

  useEffect(() => {
    const params = session.selected ? { academicSessionId: session.selected } : undefined;
    api
      .get<IndustryMentorDirectMessage[]>("/admin/industry-updates/direct-messages", { params })
      .then(({ data }) => {
        setUnreadDmCount(
          data.filter((m) => m.senderRole === "INDUSTRY_MENTOR" && !m.read).length
        );
      })
      .catch(() => {});
  }, [session.selected]);

  return (
    <ProtectedRoute role="ADMIN">
      <AppFrame>
        <main className="mx-auto max-w-7xl px-5 py-8 sm:px-8">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <p className="text-sm font-semibold text-blue-700">III Cell monitoring</p>
              <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-950 dark:text-slate-100">
                Industry Mentor Feedback
              </h1>
              <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
                Review and acknowledge Industry Mentor feedback for students in the selected academic session.
              </p>
            </div>
            {session.ready && (
              <AcademicSessionPicker
                sessions={session.sessions}
                selected={session.selected}
                onChange={session.setSelected}
              />
            )}
          </div>
          <div className="mt-6 flex flex-wrap gap-2 border-b border-slate-200 pb-3" role="tablist">
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === "student-feedback"}
              onClick={() => setActiveTab("student-feedback")}
              className={`rounded-xl px-4 py-2 text-xs font-semibold transition ${
                activeTab === "student-feedback"
                  ? "bg-blue-700 text-white shadow-sm"
                  : "border border-slate-200 bg-white text-slate-700 hover:bg-slate-50"
              }`}
            >
              Student Feedback
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === "direct-messages"}
              onClick={() => setActiveTab("direct-messages")}
              className={`inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-semibold transition ${
                activeTab === "direct-messages"
                  ? "bg-blue-700 text-white shadow-sm"
                  : "border border-slate-200 bg-white text-slate-700 hover:bg-slate-50"
              }`}
            >
              <span>Direct Messages</span>
              {unreadDmCount > 0 && (
                <span className="rounded-full bg-rose-600 px-1.5 py-0.5 text-[10px] font-bold text-white">
                  {unreadDmCount} unread
                </span>
              )}
            </button>
          </div>

          <div className="mt-6">
            {activeTab === "student-feedback" ? (
              <FeedbackDirectory role="ADMIN" sessionId={session.selected} />
            ) : (
              <AdminDirectMessages
                sessionId={session.selected}
                initialMentorId={initialMentorId}
                onUnreadCountChange={setUnreadDmCount}
              />
            )}
          </div>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
