"use client";
import { useEffect, useState } from "react";
import { api } from "@/lib/api";

export const ACADEMIC_SESSION_CHANGED_EVENT = "ims:academic-session-changed";
export const SELECTED_SESSION_STORAGE_KEY = "ims:selected-academic-session";

export type AcademicSession = {
  id: number;
  name: string;
  startDate: string | null;
  endDate: string | null;
  description: string | null;
  active: boolean;
  studentCount: number;
  status: "ACTIVE" | "CLOSED" | "INACTIVE";
  closedAt: string | null;
  closedById: number | null;
  closedBy: string | null;
};

export type SessionDeletionPreview = {
  session: AcademicSession;
  records: Record<string, number>;
  recordCount: number;
  canDelete: boolean;
  explanation: string;
};

export function useAcademicSessions() {
  const [sessions, setSessions] = useState<AcademicSession[]>([]);
  const [selected, setSelected] = useState<number | null>(() => {
    if (typeof window === "undefined") return null;
    const requested = Number(new URLSearchParams(window.location?.search ?? "").get("sessionId"));
    if (requested) return requested;
    const stored = Number(window.localStorage?.getItem(SELECTED_SESSION_STORAGE_KEY));
    return stored || null;
  });
  const [error, setError] = useState("");
  const [ready, setReady] = useState(false);

  useEffect(() => {
    if (typeof window !== "undefined") {
      const path = window.location?.pathname ?? "";
      if (
        path.startsWith("/student") ||
        path.startsWith("/mentor") ||
        path.startsWith("/login") ||
        path.startsWith("/forgot-password")
      ) {
        setReady(true);
        return;
      }
    }

    const controller = new AbortController();
    api
      .get<AcademicSession[]>("/admin/academic-sessions", { signal: controller.signal })
      .then(({ data }) => {
        setSessions(data);
        const urlParam =
          typeof window !== "undefined"
            ? Number(new URLSearchParams(window.location?.search ?? "").get("sessionId"))
            : null;
        const storedParam =
          typeof window !== "undefined"
            ? Number(window.localStorage?.getItem(SELECTED_SESSION_STORAGE_KEY))
            : null;

        const active = data.find((s) => s.active);
        let targetId: number | null = null;
        if (urlParam && data.some((s) => s.id === urlParam)) {
          targetId = urlParam;
        } else if (active) {
          targetId = active.id;
        } else if (storedParam && data.some((s) => s.id === storedParam)) {
          targetId = storedParam;
        } else {
          targetId = data[0]?.id ?? null;
        }

        setSelected(targetId);
        if (typeof window !== "undefined" && targetId !== null) {
          window.localStorage?.setItem(SELECTED_SESSION_STORAGE_KEY, String(targetId));
        }
        setReady(true);
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          setError("Academic sessions could not be loaded.");
          setReady(true);
        }
      });

    return () => controller.abort();
  }, []);

  useEffect(() => {
    const handleSessionChange = (e: Event) => {
      const custom = e as CustomEvent<number>;
      if (custom.detail) {
        setSelected(custom.detail);
      } else if (typeof window !== "undefined") {
        const stored = Number(window.localStorage?.getItem(SELECTED_SESSION_STORAGE_KEY));
        if (stored) setSelected(stored);
      }
      api.get<AcademicSession[]>("/admin/academic-sessions").then(({ data }) => {
        setSessions(data);
      }).catch(() => {});
    };

    window.addEventListener(ACADEMIC_SESSION_CHANGED_EVENT, handleSessionChange);
    window.addEventListener("storage", handleSessionChange);
    return () => {
      window.removeEventListener(ACADEMIC_SESSION_CHANGED_EVENT, handleSessionChange);
      window.removeEventListener("storage", handleSessionChange);
    };
  }, []);

  const updateSelected = (id: number) => {
    setSelected(id);
    if (typeof window !== "undefined") {
      window.localStorage?.setItem(SELECTED_SESSION_STORAGE_KEY, String(id));
      window.dispatchEvent(new CustomEvent(ACADEMIC_SESSION_CHANGED_EVENT, { detail: id }));
      api.post(`/admin/academic-sessions/${id}/activate`).then(() => {
        return api.get<AcademicSession[]>("/admin/academic-sessions");
      }).then(({ data }) => {
        setSessions(data);
      }).catch((err) => {
        console.error("Failed to sync active session to backend", err);
      });
    }
  };

  return { sessions, selected, setSelected: updateSelected, error, ready };
}
