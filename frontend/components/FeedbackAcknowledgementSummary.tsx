"use client";

import { FeedbackAcknowledgementItem } from "@/lib/industry-mentor-accounts";

function RoleAckBadge({
  label,
  ack,
}: {
  label: string;
  ack?: FeedbackAcknowledgementItem;
}) {
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-medium ${
        ack
          ? "border-emerald-300 bg-emerald-50 text-emerald-800"
          : "border-slate-200 bg-slate-50 text-slate-600"
      }`}
    >
      <span className="font-semibold">{label}:</span>
      {ack ? (
        <span>
          Acknowledged · {new Date(ack.acknowledgedAt).toLocaleString()}
        </span>
      ) : (
        <span>Pending</span>
      )}
    </span>
  );
}

export default function FeedbackAcknowledgementSummary({
  acknowledgements,
}: {
  acknowledgements?: FeedbackAcknowledgementItem[];
}) {
  const list = acknowledgements ?? [];
  const mentorAck = list.find((a) => a.acknowledgedByRole === "MENTOR");
  const adminAck = list.find((a) => a.acknowledgedByRole === "ADMIN");

  return (
    <div className="mt-2.5 flex flex-wrap items-center gap-2">
      <RoleAckBadge label="Faculty Mentor" ack={mentorAck} />
      <RoleAckBadge label="III Cell Incharge" ack={adminAck} />
    </div>
  );
}
