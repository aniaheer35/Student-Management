import axios, { AxiosError } from "axios";
import type { ApiResponse } from "@/types";

const baseURL = import.meta.env.VITE_API_BASE_URL || "";

export const api = axios.create({
  baseURL,
  withCredentials: true,
  xsrfCookieName: "XSRF-TOKEN",
  xsrfHeaderName: "X-XSRF-TOKEN",
  headers: {
    "Content-Type": "application/json",
  },
});

export function getCookie(name: string): string | null {
  const match = document.cookie.match(new RegExp(`(^|;\\s*)${name}=([^;]*)`));
  return match ? decodeURIComponent(match[2]) : null;
}

api.interceptors.request.use((config) => {
  const method = (config.method || "get").toLowerCase();
  if (["post", "put", "patch", "delete"].includes(method)) {
    const token = getCookie("XSRF-TOKEN");
    if (token) {
      config.headers["X-XSRF-TOKEN"] = token;
    }
  }
  return config;
});

let onUnauthorizedCallback: (() => void) | null = null;

export function registerUnauthorizedHandler(handler: () => void) {
  onUnauthorizedCallback = handler;
}

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiResponse<unknown>>) => {
    if (error.response?.status === 401 && !error.config?.url?.includes("/auth/")) {
      onUnauthorizedCallback?.();
    }
    return Promise.reject(error);
  }
);

export function extractApiError(err: unknown, fallback = "Something went wrong"): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as ApiResponse<unknown> | undefined;
    if (data?.errors && Object.keys(data.errors).length > 0) {
      return Object.values(data.errors).join(" • ");
    }
    if (data?.message) {
      return data.message;
    }
    if (err.code === "ERR_NETWORK") {
      return "Unable to reach the CampusFlow server. Please verify the backend is running on port 8081.";
    }
  }
  if (err instanceof Error) return err.message;
  return fallback;
}

export async function refreshCsrfToken(): Promise<void> {
  await api.get("/api/v1/auth/csrf");
}

export async function ensureCsrfToken(): Promise<void> {
  if (!getCookie("XSRF-TOKEN")) {
    await refreshCsrfToken();
  }
}
