export const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://127.0.0.1:8083";

export type Permissions = Record<string, { read: boolean; write: boolean }>;

export type SessionUser = {
  id: number;
  username: string;
  fullName: string;
  email?: string;
  role: string;
  active: boolean;
  mfaEnabled: boolean;
  lastLoginAt?: string;
  createdAt?: string;
};

const TOKEN_KEY = "renova.token";
const USER_KEY = "renova.user";
const PERMISSIONS_KEY = "renova.permissions";

export function getToken(): string | null {
  if (typeof window === "undefined") return null;
  return window.localStorage.getItem(TOKEN_KEY);
}

export function saveSession(token: string, user: SessionUser, permissions: Permissions) {
  window.localStorage.setItem(TOKEN_KEY, token);
  window.localStorage.setItem(USER_KEY, JSON.stringify(user));
  window.localStorage.setItem(PERMISSIONS_KEY, JSON.stringify(permissions));
}

export function updateSessionUser(user: SessionUser) {
  window.localStorage.setItem(USER_KEY, JSON.stringify(user));
}

export function loadUser(): SessionUser | null {
  if (typeof window === "undefined") return null;
  const raw = window.localStorage.getItem(USER_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as SessionUser;
  } catch {
    return null;
  }
}

export function loadPermissions(): Permissions {
  if (typeof window === "undefined") return {};
  const raw = window.localStorage.getItem(PERMISSIONS_KEY);
  if (!raw) return {};
  try {
    return JSON.parse(raw) as Permissions;
  } catch {
    return {};
  }
}

export function clearSession() {
  window.localStorage.removeItem(TOKEN_KEY);
  window.localStorage.removeItem(USER_KEY);
  window.localStorage.removeItem(PERMISSIONS_KEY);
}

export class ApiError extends Error {
  status: number;

  constructor(message: string, status: number) {
    super(message);
    this.status = status;
  }
}

type ApiOptions = Omit<RequestInit, "body"> & { body?: unknown };

export async function api<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const token = getToken();
  const headers: Record<string, string> = {
    Accept: "application/json",
    ...(options.body !== undefined ? { "Content-Type": "application/json" } : {}),
    ...((options.headers as Record<string, string>) ?? {}),
  };
  if (token) headers.Authorization = `Bearer ${token}`;

  let response: Response;
  try {
    response = await fetch(`${API_URL}${path}`, {
      ...options,
      headers,
      body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
    });
  } catch {
    throw new ApiError("Serveur injoignable. Verifiez que l'API tourne sur " + API_URL, 0);
  }

  if (response.status === 401 && !path.startsWith("/api/auth/login")) {
    clearSession();
    if (typeof window !== "undefined") window.location.href = "/login";
  }
  if (!response.ok) {
    let message = `Erreur ${response.status}`;
    try {
      const body = await response.json();
      message = body.detail ?? body.message ?? body.title ?? message;
    } catch {
      /* reponse sans corps JSON */
    }
    throw new ApiError(message, response.status);
  }
  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

export function downloadPdf(path: string, filename: string) {
  const token = getToken();
  if (!token) return;
  fetch(`${API_URL}${path}`, { headers: { Authorization: `Bearer ${token}` } })
    .then((response) => {
      if (!response.ok) throw new Error("Export PDF impossible");
      return response.blob();
    })
    .then((blob) => {
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = filename;
      link.click();
      window.URL.revokeObjectURL(url);
    })
    .catch((error: Error) => window.alert(error.message));
}
