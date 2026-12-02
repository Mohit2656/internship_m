"use client";

import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import { api } from "@/lib/api";
import {
  IndustryMentorAccount,
  IndustryMentorDirectMessage,
} from "@/lib/industry-mentor-accounts";

export function AdminDirectMessages({
  sessionId,
  initialMentorId = null,
  onUnreadCountChange,
}: {
  sessionId?: number | null;
  initialMentorId?: number | null;
  onUnreadCountChange?: (count: number) => void;
}) {
  const [mentors, setMentors] = useState<IndustryMentorAccount[]>([]);
  const [allMessages, setAllMessages] = useState<IndustryMentorDirectMessage[]>([]);
  const [selectedMentorId, setSelectedMentorId] = useState<number | null>(initialMentorId);
  const [threadMessages, setThreadMessages] = useState<IndustryMentorDirectMessage[]>([]);
  const [search, setSearch] = useState("");
  const [draft, setDraft] = useState("");
  const [loading, setLoading] = useState(true);
  const [threadLoading, setThreadLoading] = useState(false);
  const [sending, setSending] = useState(false);
  const [ackingId, setAckingId] = useState<number | null>(null);
  const [error, setError] = useState("");

  const loadDirectory = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = sessionId ? { academicSessionId: sessionId } : undefined;
      const [mentorsRes, msgsRes] = await Promise.all([
        api.get<IndustryMentorAccount[]>("/admin/industry-mentor-accounts", { params }),
        api.get<IndustryMentorDirectMessage[]>("/admin/industry-updates/direct-messages", { params }),
      ]);
      setMentors(mentorsRes.data);
      setAllMessages(msgsRes.data);
    } catch {
      setError("Unable to load Industry Mentors or direct messages.");
    } finally {
      setLoading(false);
    }
  }, [sessionId]);

  useEffect(() => {
    void loadDirectory();
  }, [loadDirectory]);

  useEffect(() => {
    if (onUnreadCountChange) {
      const totalUnread = allMessages.filter(
        (m) => m.senderRole === "INDUSTRY_MENTOR" && !m.read
      ).length;
      onUnreadCountChange(totalUnread);
    }
  }, [allMessages, onUnreadCountChange]);

  const loadThread = useCallback(async (industryMentorUserId: number) => {
    setThreadLoading(true);
    setError("");
    try {
      const { data } = await api.get<IndustryMentorDirectMessage[]>(
        "/admin/industry-updates/direct-messages",
        {
          params: {
            industryMentorUserId,
            ...(sessionId ? { academicSessionId: sessionId } : {}),
          },
        }
      );
      setThreadMessages(data);
      const hasUnread = data.some((m) => m.senderRole === "INDUSTRY_MENTOR" && !m.read);
      if (hasUnread) {
        await api.post(`/admin/industry-updates/direct-messages/${industryMentorUserId}/mark-read`);
        const nowIso = new Date().toISOString();
        setThreadMessages((prev) =>
          prev.map((m) =>
            m.senderRole === "INDUSTRY_MENTOR" && !m.read
              ? { ...m, read: true, readAt: nowIso }
              : m
          )
        );
        setAllMessages((prev) =>
          prev.map((m) =>
            m.industryMentorUserId === industryMentorUserId &&
            m.senderRole === "INDUSTRY_MENTOR" &&
            !m.read
              ? { ...m, read: true, readAt: nowIso }
              : m
          )
        );
      }
    } catch {
      setError("Unable to load conversation history.");
    } finally {
      setThreadLoading(false);
    }
  }, [sessionId]);

  useEffect(() => {
    if (initialMentorId) {
      setSelectedMentorId(initialMentorId);
      void loadThread(initialMentorId);
    }
  }, [initialMentorId, loadThread]);

  function selectMentor(userId: number) {
    setSelectedMentorId(userId);
    setDraft("");
    void loadThread(userId);
  }

  async function sendMessage(event: FormEvent) {
    event.preventDefault();
    if (!selectedMentorId) return;
    const text = draft.trim();
    if (!text) return;
    setSending(true);
    setError("");
    try {
      const { data } = await api.post<IndustryMentorDirectMessage>(
        `/admin/industry-updates/direct-messages/${selectedMentorId}`,
        { messageText: text }
      );
      setThreadMessages((prev) => [...prev, data]);
      setAllMessages((prev) => [...prev, data]);
      setDraft("");
    } catch {
      setError("Could not send message.");
    } finally {
      setSending(false);
    }
  }

  async function acknowledgeMessage(messageId: number) {
    setAckingId(messageId);
    setError("");
    try {
      const { data } = await api.post<IndustryMentorDirectMessage>(
        `/admin/industry-updates/direct-messages/${messageId}/acknowledge`
      );
      setThreadMessages((prev) => prev.map((m) => (m.id === messageId ? data : m)));
      setAllMessages((prev) => prev.map((m) => (m.id === messageId ? data : m)));
    } catch {
      setError("Could not acknowledge message.");
    } finally {
      setAckingId(null);
    }
  }

  const { countByMentor, unreadByMentor, totalUnread } = useMemo(() => {
    const counts = new Map<number, number>();
    const unreads = new Map<number, number>();
    let total = 0;
    for (const m of allMessages) {
      counts.set(m.industryMentorUserId, (counts.get(m.industryMentorUserId) ?? 0) + 1);
      if (m.senderRole === "INDUSTRY_MENTOR" && !m.read) {
        unreads.set(m.industryMentorUserId, (unreads.get(m.industryMentorUserId) ?? 0) + 1);
        total += 1;
      }
    }
    return { countByMentor: counts, unreadByMentor: unreads, totalUnread: total };
  }, [allMessages]);

  const filteredMentors = useMemo(() => {
    const q = search.trim().toLowerCase();
    const activeMentors = mentors.filter((m) => m.active);
    if (!q) return activeMentors;
    return activeMentors.filter((m) => {
      const name = (m.name ?? "").toLowerCase();
      const email = m.email.toLowerCase();
      const company = (m.companyName ?? "").toLowerCase();
      return name.includes(q) || email.includes(q) || company.includes(q);
    });
  }, [mentors, search]);

  const selectedMentor =
    mentors.find((m) => m.userId === selectedMentorId) ?? null;

  return (
    <div className="space-y-4">
      {error && (
        <div
          role="alert"
          className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700"
        >
          {error}
        </div>
      )}

      <div className="grid gap-5 lg:grid-cols-12">
        {/* Left: Industry Mentors List + Search */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <h2 className="text-base font-bold text-slate-950">Industry Mentors</h2>
              {totalUnread > 0 && (
                <span className="rounded-full bg-rose-600 px-2 py-0.5 text-[11px] font-bold text-white">
                  {totalUnread} unread
                </span>
              )}
            </div>
            <span className="text-xs font-medium text-slate-500">
              {filteredMentors.length} mentor{filteredMentors.length === 1 ? "" : "s"}
            </span>
          </div>

          <div className="mt-3">
            <input
              type="search"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search by name, email, or company..."
              aria-label="Search Industry Mentors"
              className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900"
            />
          </div>

          <div className="mt-3 max-h-[28rem] space-y-2 overflow-y-auto">
            {loading ? (
              <p className="py-4 text-xs text-slate-500">Loading Industry Mentors…</p>
            ) : filteredMentors.length === 0 ? (
              <p className="py-4 text-xs text-slate-500">
                No matching Industry Mentors found.
              </p>
            ) : (
              filteredMentors.map((mentor) => {
                const isSelected = mentor.userId === selectedMentorId;
                const msgCount = countByMentor.get(mentor.userId) ?? 0;
                const unreadCount = unreadByMentor.get(mentor.userId) ?? 0;
                return (
                  <button
                    key={mentor.userId}
                    type="button"
                    onClick={() => selectMentor(mentor.userId)}
                    className={`selection-item w-full rounded-xl border p-3.5 text-left transition ${
                      isSelected
                        ? "border-blue-600 bg-blue-50/80 ring-1 ring-blue-600 dark:border-blue-500 dark:bg-blue-950/40"
                        : "border-slate-200 bg-white hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:hover:bg-slate-800"
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0">
                        <div className="truncate text-sm font-semibold text-slate-900 dark:text-slate-100">
                          {mentor.name || mentor.email}
                        </div>
                        <div className="truncate text-xs text-slate-600 dark:text-slate-400">
                          {mentor.companyName || "—"}
                        </div>
                        <div className="truncate text-[11px] text-slate-500 dark:text-slate-400">{mentor.email}</div>
                      </div>
                      <div className="flex flex-col items-end gap-1">
                        {unreadCount > 0 && (
                          <span className="rounded-full bg-rose-600 px-2 py-0.5 text-[10px] font-bold text-white">
                            {unreadCount} unread
                          </span>
                        )}
                        <span
                          className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                            msgCount > 0
                              ? "bg-blue-100 text-blue-800"
                              : "bg-slate-100 text-slate-600"
                          }`}
                        >
                          {msgCount} msg{msgCount === 1 ? "" : "s"}
                        </span>
                      </div>
                    </div>
                  </button>
                );
              })
            )}
          </div>
        </section>

        {/* Right: Individual Conversation Box */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-7">
          {!selectedMentor ? (
            <div className="flex h-full min-h-[22rem] items-center justify-center rounded-xl border border-dashed border-slate-200 bg-slate-50/50 p-6 text-center text-sm text-slate-500">
              Select an Industry Mentor from the list to open their individual conversation history or start a new conversation.
            </div>
          ) : (
            <div className="flex h-full flex-col">
              <div className="border-b border-slate-200 pb-3">
                <h2 className="text-base font-bold text-slate-950">
                  {selectedMentor.name || selectedMentor.email}
                </h2>
                <p className="text-xs text-slate-500">
                  {selectedMentor.companyName || "—"} · {selectedMentor.email}
                </p>
              </div>

              <div className="mt-4 max-h-96 min-h-[16rem] flex-1 space-y-2.5 overflow-y-auto rounded-xl border border-slate-200 bg-slate-50/70 p-4">
                {threadLoading ? (
                  <p className="text-xs text-slate-500">Loading conversation…</p>
                ) : threadMessages.length === 0 ? (
                  <p className="text-xs text-slate-500">
                    No messages yet with {selectedMentor.name || selectedMentor.email}. Send a message below to initiate the conversation.
                  </p>
                ) : (
                  threadMessages.map((msg) => {
                    const isSelf = msg.senderRole === "ADMIN";
                    return (
                      <div
                        key={msg.id}
                        className={`rounded-xl border p-3.5 text-xs ${
                          isSelf
                            ? "border-purple-200 bg-purple-50/60"
                            : "border-blue-200 bg-white"
                        }`}
                      >
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <span className="font-semibold text-slate-900">
                            {isSelf ? "III Cell Incharge (You)" : msg.senderName}
                            <span className="ml-1.5 rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-medium text-slate-600">
                              {isSelf ? "III Cell Incharge" : "Industry Mentor"}
                            </span>
                          </span>
                          <span className="text-[11px] text-slate-500">
                            {new Date(msg.createdAt).toLocaleString()}
                          </span>
                        </div>
                        <p className="mt-1.5 whitespace-pre-wrap text-sm text-slate-800">
                          {msg.messageText}
                        </p>
                        <div className="mt-2.5 flex flex-wrap items-center justify-between gap-2 border-t border-slate-200/70 pt-2">
                          {msg.read ? (
                            <span className="rounded-full border border-emerald-300 bg-emerald-50 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-800">
                              Seen
                              {msg.readAt
                                ? ` · ${new Date(msg.readAt).toLocaleString()}`
                                : ""}
                            </span>
                          ) : (
                            <span className="rounded-full border border-slate-200 bg-slate-50 px-2.5 py-0.5 text-[11px] font-medium text-slate-600">
                              {isSelf ? "Not seen yet" : "Unread"}
                            </span>
                          )}
                        </div>
                      </div>
                    );
                  })
                )}
              </div>

              <form onSubmit={(e) => void sendMessage(e)} className="mt-4 space-y-3">
                <label className="block">
                  <span className="mb-1 block text-xs font-semibold text-slate-700">
                    Message to {selectedMentor.name || selectedMentor.email}
                  </span>
                  <textarea
                    required
                    rows={3}
                    maxLength={2000}
                    value={draft}
                    onChange={(e) => setDraft(e.target.value)}
                    placeholder={`Write a message to ${selectedMentor.name || selectedMentor.email}...`}
                    className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900"
                  />
                </label>
                <div className="flex justify-end">
                  <button
                    type="submit"
                    disabled={sending || !draft.trim()}
                    className="rounded-xl bg-blue-700 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-800 disabled:opacity-50"
                  >
                    {sending ? "Sending…" : "Send Message"}
                  </button>
                </div>
              </form>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
