"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { api } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { formatDateTime } from "@/lib/monthly-progress";
import { AppNotification, NotificationInbox, NotificationRole, notificationRolePath, syncNotificationCount } from "@/lib/notifications";

export function LoginNotificationModal() {
  const pathname = usePathname();
  const { user } = useAuth();
  const [isOpen, setIsOpen] = useState(false);
  const [inbox, setInbox] = useState<NotificationInbox | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    // Only trigger on dashboard pages
    if (!pathname || !pathname.includes("/dashboard") || !user) return;

    const needsLoginPopup =
      sessionStorage.getItem("ims:show_login_notifications") === "true" ||
      !sessionStorage.getItem("ims:dashboard_notifications_shown");

    if (!needsLoginPopup) return;

    // Mark as shown for this session
    sessionStorage.setItem("ims:dashboard_notifications_shown", "true");
    sessionStorage.removeItem("ims:show_login_notifications");

    const rolePath = notificationRolePath((user.role as NotificationRole) || "STUDENT");
    setLoading(true);
    api
      .get<NotificationInbox>(`${rolePath}/notifications`)
      .then(({ data }) => {
        setInbox(data);
        setIsOpen(true);
      })
      .catch(() => {
        // Still open popup so student sees welcome / no notification state
        setIsOpen(true);
      })
      .finally(() => setLoading(false));
  }, [pathname, user]);

  if (!isOpen) return null;

  const rolePath = notificationRolePath((user?.role as NotificationRole) || "STUDENT");
  const notifications = inbox?.content || [];
  const unreadCount = inbox?.unreadCount || 0;

  const markAllRead = async () => {
    try {
      await api.patch(`${rolePath}/notifications/read-all`);
      syncNotificationCount();
      if (inbox) {
        setInbox({
          ...inbox,
          unreadCount: 0,
          content: inbox.content.map((n) => ({ ...n, readAt: new Date().toISOString() })),
        });
      }
    } catch {}
  };

  return (
    <div
      role="presentation"
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs animate-in fade-in duration-200"
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="login-notification-title"
        className="relative w-full max-w-lg rounded-2xl bg-white p-6 shadow-2xl border border-slate-200 dark:border-slate-800 dark:bg-slate-900 transition-all"
      >
        {/* Header */}
        <div className="flex items-center justify-between border-b border-slate-100 pb-3 dark:border-slate-800">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-blue-50 text-blue-700 dark:bg-blue-950/50 dark:text-blue-400">
              <svg className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={2}
                  d="M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9"
                />
              </svg>
            </div>
            <div>
              <h2
                id="login-notification-title"
                className="text-base font-bold text-slate-900 dark:text-slate-100"
              >
                Notifications
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {unreadCount > 0
                  ? `${unreadCount} unread update${unreadCount === 1 ? "" : "s"}`
                  : "Welcome back to your dashboard"}
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => setIsOpen(false)}
            aria-label="Close notification popup"
            className="modal-close-btn flex h-8 w-8 items-center justify-center rounded-lg border-0 bg-transparent text-slate-400 hover:bg-slate-100 hover:text-slate-600 dark:hover:bg-slate-800 dark:hover:text-slate-200 transition-colors cursor-pointer"
          >
            <svg
              className="h-5 w-5"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth={2}
            >
              <path strokeLinecap="round" strokeLinejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        {/* Notifications List */}
        <div className="mt-4 max-h-80 overflow-y-auto space-y-2.5 pr-1">
          {loading ? (
            <p className="py-8 text-center text-xs text-slate-500">Checking for new updates…</p>
          ) : notifications.length === 0 ? (
            <div className="py-8 text-center">
              <svg
                className="mx-auto h-15 w-15 text-emerald-600 dark:text-emerald-400"
                viewBox="0 0 24 24"
                fill="currentColor"
                aria-hidden="true"
              >
                <path
                  fillRule="evenodd"
                  clipRule="evenodd"
                  d="M2.25 12c0-5.385 4.365-9.75 9.75-9.75s9.75 4.365 9.75 9.75-4.365 9.75-9.75 9.75S2.25 17.385 2.25 12zm13.36-1.814a.75.75 0 10-1.22-.872l-3.236 4.53L9.53 12.22a.75.75 0 00-1.06 1.06l2.25 2.25a.75.75 0 001.14-.094l3.75-5.25z"
                />
              </svg>
              <p className="mt-3 text-xs font-semibold text-slate-700 dark:text-slate-300">
                You're all caught up!
              </p>
              <p className="mt-0.5 text-[11px] text-slate-400">No new notifications right now.</p>
            </div>
          ) : (
            notifications.slice(0, 6).map((item) => {
              const isUnread = !item.readAt;
              const isAttendanceChange =
                item.title?.toLowerCase().includes("attendance changed by mentor") ||
                item.type?.startsWith("ATTENDANCE_");
              return (
                <div
                  key={item.id}
                  className={`rounded-xl border p-3 text-xs transition-colors ${
                    isUnread
                      ? "border-blue-200 bg-blue-50/50 dark:border-blue-900/40 dark:bg-blue-950/30"
                      : "border-slate-100 bg-slate-50/40 dark:border-slate-800 dark:bg-slate-850"
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-center gap-2">
                      {isUnread && <span className="h-2 w-2 rounded-full bg-blue-600 shrink-0" />}
                      <span
                        className={`font-semibold ${
                          isAttendanceChange
                            ? "text-blue-900 dark:text-blue-300"
                            : "text-slate-900 dark:text-slate-100"
                        }`}
                      >
                        {item.title}
                      </span>
                    </div>
                    <span className="shrink-0 text-[10px] text-slate-400 whitespace-nowrap">
                      {formatDateTime(item.createdAt)}
                    </span>
                  </div>

                  {item.message && (
                    <p className="mt-1 text-slate-600 dark:text-slate-300 text-[11px] leading-relaxed">
                      {item.message}
                    </p>
                  )}

                  {item.actionUrl && (
                    <div className="mt-2 text-right">
                      <Link
                        href={item.actionUrl}
                        onClick={() => setIsOpen(false)}
                        className="text-[11px] font-semibold text-blue-700 hover:underline dark:text-blue-400"
                      >
                        View details →
                      </Link>
                    </div>
                  )}
                </div>
              );
            })
          )}
        </div>

        {/* Footer */}
        <div className="mt-5 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-3 dark:border-slate-800">
          <div>
            {unreadCount > 0 && (
              <button
                type="button"
                onClick={markAllRead}
                className="plain-link-btn text-xs font-semibold text-blue-700 hover:underline dark:text-blue-400"
              >
                Mark all as read
              </button>
            )}
          </div>
          <div className="flex items-center gap-2">
            <Link
              href={`${rolePath}/notifications`}
              onClick={() => setIsOpen(false)}
              className="compact-btn border border-[#1d4ed8] bg-[#eff6ff] text-[#1d4ed8] hover:border-[#1d4ed8] hover:bg-[#dbeafe] hover:text-[#1e3a8a] dark:border-[#80b7ff] dark:bg-[#182c48] dark:text-[#80b7ff] dark:hover:bg-[#243f62] dark:hover:text-[#dbeafe]"
            >
              View all
            </Link>
            <button
              type="button"
              onClick={() => setIsOpen(false)}
              className="compact-btn border border-[#1d4ed8] bg-[#114f87] text-white hover:border-[#1e40af] hover:bg-[#1e40af] active:border-[#1e3a8a] active:bg-[#1e3a8a] dark:border-[#60a5fa] dark:bg-[#1d4ed8] dark:hover:border-[#3b82f6] dark:hover:bg-[#1e40af]"
            >
              Got it
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
