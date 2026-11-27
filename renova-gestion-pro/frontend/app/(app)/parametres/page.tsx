"use client";

import { useState } from "react";
import { api, loadUser } from "@/lib/api";
import { useApiData } from "@/lib/hooks";
import { dateTime, label } from "@/lib/format";
import {
  Card,
  Empty,
  ErrorBanner,
  Field,
  Modal,
  PageHeader,
  TableWrap,
  buttonClass,
  inputClass,
  secondaryButtonClass,
  tdClass,
  thClass,
} from "@/components/ui";

type Settings = {
  id: number;
  companyName: string;
  address?: string;
  phone?: string;
  email?: string;
  taxId?: string;
  currency: string;
  defaultVatRate: number;
  vatEnabled: boolean;
  invoiceFooter?: string;
  bankDetails?: string;
};

type User = {
  id: number;
  username: string;
  fullName: string;
  email?: string;
  phone?: string;
  role: string;
  active: boolean;
  mfaEnabled: boolean;
  lastLoginAt?: string;
  createdAt?: string;
};

type AuditLog = {
  id: number;
  actor: string;
  action: string;
  entityType: string;
  entityId?: number;
  details?: string;
  occurredAt: string;
};

const ROLES = ["ADMIN", "DIRECTION", "COMMERCIAL", "COMPTABLE", "CHEF_CHANTIER", "ATELIER", "RH", "EMPLOYE"];

export default function SettingsPage() {
  const user = loadUser();
  const isAdmin = user?.role === "ADMIN";
  const [tab, setTab] = useState<"societe" | "utilisateurs" | "audit">("societe");
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [userOpen, setUserOpen] = useState(false);
  const [editing, setEditing] = useState<User | null>(null);
  const [form, setForm] = useState({
    username: "",
    fullName: "",
    email: "",
    phone: "",
    password: "",
    role: "COMMERCIAL",
    active: true,
  });

  const settings = useApiData<Settings>("/api/settings");
  const users = useApiData<User[]>(isAdmin ? "/api/users" : null);
  const audit = useApiData<AuditLog[]>(isAdmin ? "/api/audit?limit=80" : null);

  const [settingsForm, setSettingsForm] = useState<Record<string, string | boolean>>({});

  const current: Settings | null = settings.data
    ? {
        ...settings.data,
        ...(settingsForm as Partial<Settings>),
      }
    : null;

  function update(key: keyof Settings, value: string | boolean) {
    setSettingsForm((previous) => ({ ...previous, [key]: value }));
  }

  async function saveSettings(event: React.FormEvent) {
    event.preventDefault();
    if (!settings.data) return;
    setSaving(true);
    setError(null);
    setMessage(null);
    try {
      await api("/api/settings", {
        method: "PUT",
        body: {
          companyName: String(current?.companyName ?? ""),
          address: String(current?.address ?? ""),
          phone: String(current?.phone ?? ""),
          email: String(current?.email ?? ""),
          taxId: String(current?.taxId ?? ""),
          currency: String(current?.currency ?? "XAF"),
          defaultVatRate: Number(current?.defaultVatRate ?? 0),
          vatEnabled: Boolean(current?.vatEnabled),
          invoiceFooter: String(current?.invoiceFooter ?? ""),
          bankDetails: String(current?.bankDetails ?? ""),
        },
      });
      setSettingsForm({});
      setMessage("Paramètres enregistrés.");
      await settings.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  function openCreate() {
    setEditing(null);
    setForm({ username: "", fullName: "", email: "", phone: "", password: "", role: "COMMERCIAL", active: true });
    setError(null);
    setUserOpen(true);
  }

  function openEdit(item: User) {
    setEditing(item);
    setForm({
      username: item.username,
      fullName: item.fullName,
      email: item.email ?? "",
      phone: item.phone ?? "",
      password: "",
      role: item.role,
      active: item.active,
    });
    setError(null);
    setUserOpen(true);
  }

  async function saveUser(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      if (editing) {
        await api(`/api/users/${editing.id}`, {
          method: "PUT",
          body: {
            fullName: form.fullName,
            email: form.email || null,
            phone: form.phone || null,
            role: form.role,
            active: form.active,
            mfaEnabled: editing.mfaEnabled,
          },
        });
      } else {
        await api("/api/users", {
          method: "POST",
          body: {
            username: form.username,
            fullName: form.fullName,
            email: form.email || null,
            phone: form.phone || null,
            password: form.password,
            role: form.role,
          },
        });
      }
      setUserOpen(false);
      await users.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function resetPassword(item: User) {
    const password = window.prompt(`Nouveau mot de passe pour ${item.username} (8 caractères minimum)`);
    if (!password) return;
    setError(null);
    try {
      await api(`/api/users/${item.id}/password`, { method: "POST", body: { password } });
      setMessage(`Mot de passe réinitialisé pour ${item.username}.`);
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  return (
    <div>
      <PageHeader
        title="Paramètres"
        subtitle="Identité de l'entreprise, sécurité des comptes et traçabilité des actions."
        actions={
          isAdmin && tab === "utilisateurs" ? (
            <button type="button" className={buttonClass} onClick={openCreate}>
              Nouvel utilisateur
            </button>
          ) : null
        }
      />
      <ErrorBanner message={error} />
      {message ? (
        <p className="mb-4 rounded-md border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-800">{message}</p>
      ) : null}

      <div className="mb-4 flex gap-2">
        {(
          [
            { id: "societe", label: "Société" },
            { id: "utilisateurs", label: "Utilisateurs" },
            { id: "audit", label: "Journal d'audit" },
          ] as const
        )
          .filter((item) => isAdmin || item.id === "societe")
          .map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setTab(item.id)}
              className={`rounded-md px-3 py-1.5 text-sm ${
                tab === item.id ? "bg-emerald-700 text-white" : "bg-white text-slate-600 ring-1 ring-slate-200"
              }`}
            >
              {item.label}
            </button>
          ))}
      </div>

      {tab === "societe" ? (
        <Card title="Identité de l'entreprise">
          {!current ? (
            <Empty>Chargement…</Empty>
          ) : (
            <form onSubmit={saveSettings} className="space-y-3">
              <Field label="Raison sociale">
                <input className={inputClass} value={current.companyName ?? ""} onChange={(event) => update("companyName", event.target.value)} required disabled={!isAdmin} />
              </Field>
              <div className="grid gap-3 sm:grid-cols-2">
                <Field label="Adresse">
                  <input className={inputClass} value={current.address ?? ""} onChange={(event) => update("address", event.target.value)} disabled={!isAdmin} />
                </Field>
                <Field label="Téléphone">
                  <input className={inputClass} value={current.phone ?? ""} onChange={(event) => update("phone", event.target.value)} disabled={!isAdmin} />
                </Field>
              </div>
              <div className="grid gap-3 sm:grid-cols-3">
                <Field label="Email">
                  <input className={inputClass} type="email" value={current.email ?? ""} onChange={(event) => update("email", event.target.value)} disabled={!isAdmin} />
                </Field>
                <Field label="Identifiant fiscal">
                  <input className={inputClass} value={current.taxId ?? ""} onChange={(event) => update("taxId", event.target.value)} disabled={!isAdmin} />
                </Field>
                <Field label="Devise">
                  <input className={inputClass} value={current.currency ?? "XAF"} onChange={(event) => update("currency", event.target.value)} disabled={!isAdmin} />
                </Field>
              </div>
              <div className="grid gap-3 sm:grid-cols-2">
                <Field label="Taux de TVA par défaut (%)">
                  <input
                    className={inputClass}
                    type="number"
                    min="0"
                    step="0.01"
                    value={String(current.defaultVatRate ?? 0)}
                    onChange={(event) => update("defaultVatRate", event.target.value)}
                    disabled={!isAdmin}
                  />
                </Field>
                <label className="mt-6 flex items-center gap-2 text-sm text-slate-600">
                  <input type="checkbox" checked={Boolean(current.vatEnabled)} onChange={(event) => update("vatEnabled", event.target.checked)} disabled={!isAdmin} />
                  Appliquer la TVA sur les documents
                </label>
              </div>
              <Field label="Mentions de bas de facture">
                <textarea className={inputClass} rows={2} value={current.invoiceFooter ?? ""} onChange={(event) => update("invoiceFooter", event.target.value)} disabled={!isAdmin} />
              </Field>
              <Field label="Coordonnées bancaires">
                <input className={inputClass} value={current.bankDetails ?? ""} onChange={(event) => update("bankDetails", event.target.value)} disabled={!isAdmin} />
              </Field>
              <p className="text-xs text-slate-400">
                La TVA et les mentions légales doivent être validées par le comptable avant émission réelle.
              </p>
              {isAdmin ? (
                <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
                  {saving ? "Enregistrement…" : "Enregistrer"}
                </button>
              ) : null}
            </form>
          )}
        </Card>
      ) : null}

      {tab === "utilisateurs" ? (
        <Card title="Comptes et permissions">
          <TableWrap>
            <table>
              <thead>
                <tr>
                  <th className={thClass}>Identifiant</th>
                  <th className={thClass}>Nom</th>
                  <th className={thClass}>Rôle</th>
                  <th className={thClass}>Statut</th>
                  <th className={thClass}>Dernière connexion</th>
                  <th className={thClass} />
                </tr>
              </thead>
              <tbody>
                {(users.data ?? []).map((item) => (
                  <tr key={item.id}>
                    <td className={tdClass}>{item.username}</td>
                    <td className={tdClass}>
                      {item.fullName}
                      <span className="block text-xs text-slate-500">{item.email ?? ""}</span>
                    </td>
                    <td className={tdClass}>{ROLES.includes(item.role) ? label(item.role) : item.role}</td>
                    <td className={tdClass}>{item.active ? "Actif" : "Désactivé"}</td>
                    <td className={tdClass}>{dateTime(item.lastLoginAt)}</td>
                    <td className={tdClass}>
                      <div className="flex flex-wrap gap-2">
                        <button type="button" className={secondaryButtonClass} onClick={() => openEdit(item)}>
                          Modifier
                        </button>
                        <button type="button" className={secondaryButtonClass} onClick={() => void resetPassword(item)}>
                          Mot de passe
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </TableWrap>
          {users.data && users.data.length === 0 ? <Empty>Aucun utilisateur.</Empty> : null}
        </Card>
      ) : null}

      {tab === "audit" ? (
        <Card title="Journal d'audit">
          {audit.data && audit.data.length === 0 ? <Empty>Aucune entrée.</Empty> : null}
          {audit.data && audit.data.length > 0 ? (
            <TableWrap>
              <table>
                <thead>
                  <tr>
                    <th className={thClass}>Date</th>
                    <th className={thClass}>Acteur</th>
                    <th className={thClass}>Action</th>
                    <th className={thClass}>Objet</th>
                    <th className={thClass}>Détails</th>
                  </tr>
                </thead>
                <tbody>
                  {audit.data.map((entry) => (
                    <tr key={entry.id}>
                      <td className={tdClass}>{dateTime(entry.occurredAt)}</td>
                      <td className={tdClass}>{entry.actor}</td>
                      <td className={tdClass}>{entry.action}</td>
                      <td className={tdClass}>
                        {entry.entityType}
                        {entry.entityId ? ` #${entry.entityId}` : ""}
                      </td>
                      <td className={tdClass}>{entry.details ?? "—"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
          ) : null}
        </Card>
      ) : null}

      <Modal open={userOpen} onClose={() => setUserOpen(false)} title={editing ? "Modifier l'utilisateur" : "Nouvel utilisateur"}>
        <form onSubmit={saveUser} className="space-y-3">
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Identifiant">
              <input className={inputClass} value={form.username} onChange={(event) => setForm({ ...form, username: event.target.value })} required disabled={Boolean(editing)} />
            </Field>
            <Field label="Rôle">
              <select className={inputClass} value={form.role} onChange={(event) => setForm({ ...form, role: event.target.value })}>
                {ROLES.map((role) => (
                  <option key={role} value={role}>
                    {label(role)}
                  </option>
                ))}
              </select>
            </Field>
          </div>
          <Field label="Nom complet">
            <input className={inputClass} value={form.fullName} onChange={(event) => setForm({ ...form, fullName: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Email">
              <input className={inputClass} type="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} />
            </Field>
            <Field label="Téléphone">
              <input className={inputClass} value={form.phone} onChange={(event) => setForm({ ...form, phone: event.target.value })} />
            </Field>
          </div>
          {!editing ? (
            <Field label="Mot de passe initial">
              <input className={inputClass} type="password" minLength={8} value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} required />
            </Field>
          ) : (
            <label className="flex items-center gap-2 text-sm text-slate-600">
              <input type="checkbox" checked={form.active} onChange={(event) => setForm({ ...form, active: event.target.checked })} />
              Compte actif
            </label>
          )}
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Enregistrer"}
          </button>
        </form>
      </Modal>
    </div>
  );
}
