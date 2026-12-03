"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import { AppFrame } from "@/components/AppFrame";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { api } from "@/lib/api";
import { IndustryMentorDirectMessage } from "@/lib/industry-mentor-accounts";

export default function IndustryMentorDirectMessagesPage() {
  const [messages, setMessages] = useState<IndustryMentorDirectMessage[]>([]);
  const [messageText, setMessageText] = useState("");
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const load = useCallback(async () => {
    try {
      const { data } = await api.get<IndustryMentorDirectMessage[]>(
        "/industry-mentor/direct-messages"
      );
      setMessages(data);
      setError("");

      if (data.some((message) => message.senderRole === "ADMIN" && !message.read)) {
        await api.post("/industry-mentor/direct-messages/mark-read");
        const readAt = new Date().toISOString();
        setMessages((current) =>
          current.map((message) =>
            message.senderRole === "ADMIN" && !message.read
              ? { ...message, read: true, readAt }
              : message
          )
        );
      }
    } catch {
      setError("Unable to load direct messages.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function sendMessage(event: FormEvent) {
    event.preventDefault();
    const text = messageText.trim();
    if (!text || sending) return;

    setSending(true);
    setError("");
    setNotice("");
    try {
      const { data } = await api.post<IndustryMentorDirectMessage>(
        "/industry-mentor/direct-messages",
        { messageText: text }
      );
      setMessages((current) => [...current, data]);
      setMessageText("");
      setNotice("Message sent to III Cell Incharge.");
    } catch {
      setError("Could not send direct message.");
    } finally {
      setSending(false);
    }
  }

  return (
    <ProtectedRoute role="INDUSTRY_MENTOR">
      <AppFrame>
        <main className="mx-auto max-w-6xl px-5 py-8 sm:px-8 transition-opacity duration-200">
          <div>
            <p className="text-sm font-semibold text-blue-700">Industry Mentor</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-950 dark:text-slate-100">
              Direct Messages
            </h1>
            <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
              Send private messages directly to the III Cell Incharge. Only you and the III Cell Incharge can view this conversation.
            </p>
          </div>

          {error && (
            <div role="alert" className="mt-5 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
              {error}
            </div>
          )}
          {notice && (
            <div role="status" className="mt-5 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
              {notice}
            </div>
          )}

          <section className="mt-6 rounded-2xl border border-slate-200 bg-white p-6">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-lg font-bold text-slate-950">Conversation with III Cell Incharge</h2>
              <span className="text-xs font-medium text-slate-500">
                {messages.length} message{messages.length === 1 ? "" : "s"}
              </span>
            </div>

            <div className="mt-4 max-h-[32rem] space-y-2.5 overflow-y-auto rounded-xl border border-slate-200 bg-slate-50/70 p-4">
              {loading ? (
                <p className="text-sm text-slate-500">Loading messages…</p>
              ) : messages.length === 0 ? (
                <p className="text-sm text-slate-500">
                  No messages yet. Start a direct conversation below.
                </p>
              ) : (
                messages.map((message) => {
                  const isSelf = message.senderRole === "INDUSTRY_MENTOR";
                  return (
                    <article
                      key={message.id}
                      className={`rounded-xl border p-3.5 text-xs ${
                        isSelf ? "border-blue-200 bg-white" : "border-purple-200 bg-purple-50/60"
                      }`}
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <span className="font-semibold text-slate-900">
                          {isSelf ? `${message.senderName} (You)` : message.senderName}
                          <span className="ml-1.5 rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-medium text-slate-600">
                            {isSelf ? "Industry Mentor" : "III Cell Incharge"}
                          </span>
                        </span>
                        <time className="text-[11px] text-slate-500" dateTime={message.createdAt}>
                          {new Date(message.createdAt).toLocaleString()}
                        </time>
                      </div>
                      <p className="mt-1.5 whitespace-pre-wrap text-sm text-slate-800">
                        {message.messageText}
                      </p>
                      <div className="mt-2.5 border-t border-slate-200/70 pt-2">
                        {message.read ? (
                          <span className="rounded-full border border-emerald-300 bg-emerald-50 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-800">
                            Seen{message.readAt ? ` · ${new Date(message.readAt).toLocaleString()}` : ""}
                          </span>
                        ) : (
                          <span className="rounded-full border border-slate-200 bg-slate-50 px-2.5 py-0.5 text-[11px] font-medium text-slate-600">
                            {isSelf ? "Not seen yet" : "Unread"}
                          </span>
                        )}
                      </div>
                    </article>
                  );
                })
              )}
            </div>

            <form onSubmit={sendMessage} className="mt-4 space-y-3">
              <label className="block">
                <span className="mb-1 block text-xs font-semibold text-slate-700">
                  Message to III Cell Incharge
                </span>
                <textarea
                  required
                  rows={3}
                  maxLength={2000}
                  value={messageText}
                  onChange={(event) => setMessageText(event.target.value)}
                  placeholder="Write a direct message to the III Cell Incharge..."
                  className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
                />
              </label>
              <div className="flex justify-end">
                <button
                  type="submit"
                  disabled={sending || !messageText.trim()}
                  className="rounded-xl bg-blue-700 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-800 disabled:opacity-50"
                >
                  {sending ? "Sending…" : "Send Message"}
                </button>
              </div>
            </form>
          </section>
        </main>
      </AppFrame>
    </ProtectedRoute>
  );
}
