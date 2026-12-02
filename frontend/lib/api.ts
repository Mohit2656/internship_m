import axios from "axios";

export const api = axios.create({
  baseURL: "/api/v1",
  withCredentials: true,
  timeout: 30_000,
  headers: { "Content-Type": "application/json" },
});

api.interceptors.request.use((config) => {
  if (typeof FormData !== "undefined" && config.data instanceof FormData && config.headers) {
    if (typeof config.headers.delete === "function") {
      config.headers.delete("Content-Type");
    } else {
      delete config.headers["Content-Type"];
    }
    if (!config.timeout || config.timeout <= 30_000) {
      config.timeout = 120_000;
    }
  }
  const url = config.url ?? "";
  if ((!config.timeout || config.timeout <= 30_000) && /\/(export|pdf|upload|resume-ai|opportunity-ai|matching)\b/i.test(url)) {
    config.timeout = 120_000;
  }
  if (typeof window !== "undefined" && config.url?.startsWith("/admin")) {
    const isExcluded =
      config.url.startsWith("/admin/academic-sessions") ||
      config.url.startsWith("/auth");

    if (!isExcluded) {
      const selectedSession = window.localStorage?.getItem("ims:selected-academic-session");
      if (selectedSession && !config.params?.sessionId && !config.params?.academicSessionId) {
        config.params = {
          ...config.params,
          sessionId: selectedSession,
          academicSessionId: selectedSession,
        };
      }
    }
  }
  return config;
});

export type Role = "ADMIN" | "STUDENT" | "MENTOR" | "INDUSTRY_MENTOR";
export type AuthUser = { id: number; email: string; role: Role; roleLabel: string; mustChangePassword: boolean };
export type ApiError = { code?: string; message?: string; fieldErrors?: Record<string, string> };
