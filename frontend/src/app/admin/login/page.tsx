"use client";

import Image from "next/image";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { ApiError, api } from "@/lib/api";
import { getToken, saveSession } from "@/lib/auth";
import type { AuthResponse } from "@/lib/types";
import { ErrorBanner } from "@/components/admin/ui";

export default function AdminLoginPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (getToken()) {
      router.replace("/admin");
    }
  }, [router]);

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      const auth = await api<AuthResponse>("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email, password }),
      });
      saveSession(auth);
      router.replace("/admin");
    } catch (exception) {
      setError(
        exception instanceof ApiError
          ? exception.message
          : "Connexion impossible. Vérifiez le serveur API.",
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="grid min-h-screen place-items-center px-4 py-10">
      <div className="w-full max-w-md">
        <Link href="/" className="mb-8 flex items-center justify-center gap-3">
          <Image
            src="/brand/logo-mark.webp"
            alt="Batik Invest Group"
            width={320}
            height={320}
            priority
            className="h-12 w-12 rounded-xl object-cover ring-1 ring-white/15"
          />
          <span>
            <span className="block text-sm font-extrabold tracking-[0.16em] text-steel-50">BATIK INVEST GROUP</span>
            <span className="block text-[0.58rem] font-semibold uppercase tracking-[0.28em] text-gold-400">
              Espace équipe
            </span>
          </span>
        </Link>

        <form onSubmit={submit} className="card p-7">
          <h1 className="text-2xl font-extrabold text-steel-50">Connexion</h1>
          <p className="mt-2 text-sm text-steel-400">
            Accès réservé aux comptes nominatifs. Toutes les actions sensibles sont journalisées.
          </p>

          <div className="mt-6 space-y-4">
            <div>
              <label className="label" htmlFor="email">Email professionnel</label>
              <input
                id="email"
                type="email"
                required
                autoComplete="username"
                className="input"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="prenom@batikinvest.cm"
              />
            </div>
            <div>
              <label className="label" htmlFor="password">Mot de passe</label>
              <input
                id="password"
                type="password"
                required
                autoComplete="current-password"
                className="input"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                placeholder="••••••••"
              />
            </div>

            {error && <ErrorBanner message={error} />}

            <button type="submit" disabled={loading} className="btn btn-gold w-full">
              {loading ? "Connexion..." : "Se connecter"}
            </button>
          </div>

          <div className="mt-6 rounded-lg border border-white/10 bg-white/5 p-4 text-xs text-steel-400">
            <p className="font-semibold text-steel-200">Comptes de démonstration</p>
            <p className="mt-1">Administrateur : admin@batikinvest.cm · BatikAdmin2026!</p>
            <p>Agents : service@, ventes@, location@batikinvest.cm · BatikAgent2026!</p>
          </div>
        </form>

        <p className="mt-6 text-center text-xs text-steel-400">
          <Link href="/" className="hover:text-gold-300">← Retour au site public</Link>
        </p>
      </div>
    </div>
  );
}
