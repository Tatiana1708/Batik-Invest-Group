"use client";

import { useCallback, useEffect, useState } from "react";
import { ApiError, api, formatDate, label } from "@/lib/api";
import { getToken } from "@/lib/auth";
import { text } from "@/lib/forms";
import type { UserDto } from "@/lib/types";
import { ErrorBanner, PageHeader, Spinner, SuccessBanner } from "@/components/admin/ui";

const roles = ["ADMIN", "SERVICE_AGENT", "SALES_AGENT", "RENTAL_MANAGER", "CONTENT_EDITOR", "READONLY"];

export default function AdminUsersPage() {
  const [users, setUsers] = useState<UserDto[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setUsers(await api<UserDto[]>("/api/admin/users", { token: getToken() }));
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Chargement impossible.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function create(form: FormData) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await api("/api/admin/users", {
        method: "POST",
        token: getToken(),
        body: JSON.stringify({
          fullName: text(form, "fullName"),
          email: text(form, "email"),
          password: text(form, "password"),
          role: text(form, "role"),
        }),
      });
      setNotice("Compte créé. Communiquez le mot de passe par un canal sûr.");
      await load();
    } catch (exception) {
      setError(exception instanceof ApiError ? `${exception.message} ${exception.details.join(" ")}` : "Création impossible.");
    } finally {
      setBusy(false);
    }
  }

  async function update(user: UserDto, changes: { role?: string; active?: boolean }) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await api(`/api/admin/users/${user.id}`, {
        method: "PATCH",
        token: getToken(),
        body: JSON.stringify(changes),
      });
      setNotice("Compte mis à jour.");
      await load();
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Mise à jour impossible.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Comptes & rôles"
        subtitle="Chaque accès est nominatif. Les rôles limitent les actions : un éditeur de contenu ne peut pas confirmer une location, un commercial ne gère pas les utilisateurs."
      />

      {error && <ErrorBanner message={error} />}
      {notice && <SuccessBanner message={notice} />}
      {loading && <Spinner />}

      <div className="grid gap-6 xl:grid-cols-[1.5fr_1fr]">
        <section className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="table-base">
              <thead>
                <tr>
                  <th>Utilisateur</th>
                  <th>Rôle</th>
                  <th>Dernière connexion</th>
                  <th>Accès</th>
                </tr>
              </thead>
              <tbody>
                {users.map((user) => (
                  <tr key={user.id}>
                    <td>
                      <p className="font-medium text-steel-100">{user.fullName}</p>
                      <p className="text-xs text-steel-400">{user.email}</p>
                    </td>
                    <td>
                      <select
                        className="input !py-1.5 !text-xs"
                        value={user.role}
                        disabled={busy}
                        onChange={(event) => update(user, { role: event.target.value })}
                      >
                        {roles.map((role) => <option key={role} value={role}>{label(role)}</option>)}
                      </select>
                    </td>
                    <td className="whitespace-nowrap text-xs text-steel-400">{formatDate(user.lastLoginAt)}</td>
                    <td>
                      <button
                        type="button"
                        disabled={busy}
                        onClick={() => update(user, { active: !user.active })}
                        className={`badge ${user.active ? "badge-green" : "badge-red"}`}
                      >
                        {user.active ? "Actif" : "Désactivé"}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>

        <form
          onSubmit={(event) => {
            event.preventDefault();
            void create(new FormData(event.currentTarget));
          }}
          className="card p-6"
        >
          <h2 className="text-base font-bold text-steel-50">Créer un compte</h2>
          <div className="mt-4 space-y-3">
            <div>
              <label className="label" htmlFor="fullName">Nom complet</label>
              <input id="fullName" name="fullName" className="input" required maxLength={160} />
            </div>
            <div>
              <label className="label" htmlFor="email">Email</label>
              <input id="email" name="email" type="email" className="input" required />
            </div>
            <div>
              <label className="label" htmlFor="password">Mot de passe provisoire</label>
              <input id="password" name="password" type="text" className="input" required minLength={8} />
            </div>
            <div>
              <label className="label" htmlFor="role">Rôle</label>
              <select id="role" name="role" className="input" defaultValue="READONLY">
                {roles.map((role) => <option key={role} value={role}>{label(role)}</option>)}
              </select>
            </div>
            <button type="submit" disabled={busy} className="btn btn-gold w-full">Créer le compte</button>
            <p className="text-[0.68rem] leading-relaxed text-steel-400">
              Le mot de passe doit contenir au moins 8 caractères. Demandez à l&apos;utilisateur de le changer
              dès la première connexion.
            </p>
          </div>
        </form>
      </div>
    </div>
  );
}
