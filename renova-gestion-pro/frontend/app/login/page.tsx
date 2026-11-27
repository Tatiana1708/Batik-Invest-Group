"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { api, saveSession, type Permissions, type SessionUser } from "@/lib/api";
import { buttonClass, inputClass } from "@/components/ui";

type LoginResponse = {
  token: string;
  expiresInMinutes: number;
  user: SessionUser;
  permissions: Permissions;
};

export default function LoginPage() {
  const router = useRouter();
  const [username, setUsername] = useState("admin");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function onSubmit(event: React.FormEvent) {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      const response = await api<LoginResponse>("/api/auth/login", {
        method: "POST",
        body: { username, password },
      });
      saveSession(response.token, response.user, response.permissions);
      router.replace("/dashboard");
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 p-4">
      <div className="grid w-full max-w-4xl overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-lg md:grid-cols-2">
        <div className="hidden flex-col justify-between bg-emerald-800 p-8 text-white md:flex">
          <div>
            <p className="text-xs font-semibold uppercase tracking-[0.3em] text-emerald-200">Renova</p>
            <h1 className="mt-2 text-3xl font-semibold">Gestion Pro</h1>
            <p className="mt-4 text-sm text-emerald-100">
              Peinture, étanchéité, résine, CNC et laser. Une seule application pour les chantiers,
              le stock, les documents, la trésorerie et les équipes.
            </p>
          </div>
          <ul className="space-y-2 text-sm text-emerald-50">
            <li>Documents numérotés et non effaçables</li>
            <li>Stock et trésorerie issus des mouvements</li>
            <li>Permissions par profil et journal d&apos;audit</li>
          </ul>
        </div>

        <form onSubmit={onSubmit} className="p-8">
          <h2 className="text-xl font-semibold text-slate-900">Connexion</h2>
          <p className="mt-1 text-sm text-slate-500">Compte de démonstration : admin / Renova2026!</p>

          {error ? (
            <p className="mt-4 rounded-md border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700">
              {error}
            </p>
          ) : null}

          <label className="mt-5 block text-sm">
            <span className="mb-1 block font-medium text-slate-600">Identifiant</span>
            <input
              className={inputClass}
              value={username}
              onChange={(event) => setUsername(event.target.value)}
              autoComplete="username"
              required
            />
          </label>

          <label className="mt-4 block text-sm">
            <span className="mb-1 block font-medium text-slate-600">Mot de passe</span>
            <input
              className={inputClass}
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              autoComplete="current-password"
              required
            />
          </label>

          <button type="submit" className={`${buttonClass} mt-6 w-full`} disabled={loading}>
            {loading ? "Connexion…" : "Se connecter"}
          </button>

          <p className="mt-4 text-xs text-slate-400">
            Les règles TVA, paie et SYSCOHADA sont à valider par le comptable avant mise en production.
          </p>
        </form>
      </div>
    </div>
  );
}
