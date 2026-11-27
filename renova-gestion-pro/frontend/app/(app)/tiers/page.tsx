"use client";

import { useMemo, useState } from "react";
import { api, loadPermissions } from "@/lib/api";
import { useApiData } from "@/lib/hooks";
import { date, label, money } from "@/lib/format";
import {
  Card,
  Empty,
  ErrorBanner,
  Field,
  Modal,
  PageHeader as Header,
  StatusBadge,
  TableWrap,
  buttonClass,
  inputClass,
  secondaryButtonClass,
  tdClass,
  thClass,
} from "@/components/ui";

type Party = {
  id: number;
  code: string;
  type: "CLIENT" | "FOURNISSEUR";
  name: string;
  phone?: string;
  email?: string;
  address?: string;
  taxId?: string;
  creditLimit: number;
  active: boolean;
  notes?: string;
  outstanding: number;
  revenue: number;
};

type History = {
  party: Party;
  documents: {
    id: number;
    type: string;
    number: string;
    issueDate: string;
    status: string;
    total: number;
    paid: number;
    balance: number;
  }[];
  outstanding: number;
};

const emptyForm = {
  code: "",
  type: "CLIENT" as "CLIENT" | "FOURNISSEUR",
  name: "",
  phone: "",
  email: "",
  address: "",
  taxId: "",
  creditLimit: "0",
  notes: "",
  active: true,
};

export default function PartiesPage() {
  const [type, setType] = useState("");
  const [search, setSearch] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<Party | null>(null);
  const [form, setForm] = useState(emptyForm);
  const [history, setHistory] = useState<History | null>(null);
  const [saving, setSaving] = useState(false);

  const path = useMemo(() => {
    const params = new URLSearchParams();
    if (type) params.set("type", type);
    if (search) params.set("search", search);
    const query = params.toString();
    return `/api/parties${query ? `?${query}` : ""}`;
  }, [type, search]);

  const { data, error: loadError, loading, reload } = useApiData<Party[]>(path);
  const canWrite = loadPermissions().parties?.write;

  function openCreate() {
    setEditing(null);
    setForm({ ...emptyForm, type: type === "FOURNISSEUR" ? "FOURNISSEUR" : "CLIENT" });
    setError(null);
    setFormOpen(true);
  }

  function openEdit(party: Party) {
    setEditing(party);
    setForm({
      code: party.code,
      type: party.type,
      name: party.name,
      phone: party.phone ?? "",
      email: party.email ?? "",
      address: party.address ?? "",
      taxId: party.taxId ?? "",
      creditLimit: String(party.creditLimit ?? 0),
      notes: party.notes ?? "",
      active: party.active,
    });
    setError(null);
    setFormOpen(true);
  }

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    const body = {
      ...form,
      code: form.code || null,
      creditLimit: Number(form.creditLimit || 0),
    };
    try {
      if (editing) {
        await api(`/api/parties/${editing.id}`, { method: "PUT", body });
      } else {
        await api("/api/parties", { method: "POST", body });
      }
      setFormOpen(false);
      await reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function openHistory(party: Party) {
    setError(null);
    try {
      const result = await api<History>(`/api/parties/${party.id}/history`);
      setHistory(result);
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  return (
    <div>
      <Header
        title="Clients & fournisseurs"
        subtitle="Fiche unique, détection des doublons et suivi des encours."
        actions={
          canWrite ? (
            <button type="button" className={buttonClass} onClick={openCreate}>
              Nouveau tiers
            </button>
          ) : null
        }
      />
      <ErrorBanner message={loadError ?? error} />

      <Card>
        <div className="mb-4 flex flex-wrap gap-2">
          <select className={`${inputClass} max-w-52`} value={type} onChange={(event) => setType(event.target.value)}>
            <option value="">Tous les tiers</option>
            <option value="CLIENT">Clients</option>
            <option value="FOURNISSEUR">Fournisseurs</option>
          </select>
          <input
            className={`${inputClass} max-w-72`}
            placeholder="Rechercher un nom ou un code"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
          <button type="button" className={secondaryButtonClass} onClick={() => void reload()} disabled={loading}>
            Actualiser
          </button>
        </div>

        {loading && !data ? <Empty>Chargement…</Empty> : null}
        {data && data.length === 0 ? <Empty>Aucun tiers pour ce filtre.</Empty> : null}

        {data && data.length > 0 ? (
          <TableWrap>
            <table>
              <thead>
                <tr>
                  <th className={thClass}>Code</th>
                  <th className={thClass}>Nom</th>
                  <th className={thClass}>Type</th>
                  <th className={thClass}>Contact</th>
                  <th className={thClass}>Encours</th>
                  <th className={thClass}>CA facturé</th>
                  <th className={thClass} />
                </tr>
              </thead>
              <tbody>
                {data.map((party) => (
                  <tr key={party.id}>
                    <td className={tdClass}>{party.code}</td>
                    <td className={tdClass}>
                      <span className="font-medium">{party.name}</span>
                      {party.address ? <span className="block text-xs text-slate-500">{party.address}</span> : null}
                    </td>
                    <td className={tdClass}>{label(party.type)}</td>
                    <td className={tdClass}>
                      {party.phone ?? "—"}
                      <span className="block text-xs text-slate-500">{party.email ?? ""}</span>
                    </td>
                    <td className={tdClass}>{money(party.outstanding)}</td>
                    <td className={tdClass}>{money(party.revenue)}</td>
                    <td className={tdClass}>
                      <div className="flex flex-wrap gap-2">
                        <button type="button" className={secondaryButtonClass} onClick={() => void openHistory(party)}>
                          Historique
                        </button>
                        {canWrite ? (
                          <button type="button" className={secondaryButtonClass} onClick={() => openEdit(party)}>
                            Modifier
                          </button>
                        ) : null}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </TableWrap>
        ) : null}
      </Card>

      <Modal open={formOpen} onClose={() => setFormOpen(false)} title={editing ? "Modifier le tiers" : "Nouveau tiers"}>
        <form onSubmit={submit} className="space-y-3">
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Type">
              <select
                className={inputClass}
                value={form.type}
                onChange={(event) => setForm({ ...form, type: event.target.value as Party["type"] })}
              >
                <option value="CLIENT">Client</option>
                <option value="FOURNISSEUR">Fournisseur</option>
              </select>
            </Field>
            <Field label="Code (optionnel)">
              <input
                className={inputClass}
                value={form.code}
                onChange={(event) => setForm({ ...form, code: event.target.value })}
                placeholder="Automatique"
              />
            </Field>
          </div>
          <Field label="Nom">
            <input className={inputClass} value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Téléphone">
              <input className={inputClass} value={form.phone} onChange={(event) => setForm({ ...form, phone: event.target.value })} />
            </Field>
            <Field label="Email">
              <input className={inputClass} type="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} />
            </Field>
          </div>
          <Field label="Adresse">
            <input className={inputClass} value={form.address} onChange={(event) => setForm({ ...form, address: event.target.value })} />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Identifiant fiscal">
              <input className={inputClass} value={form.taxId} onChange={(event) => setForm({ ...form, taxId: event.target.value })} />
            </Field>
            <Field label="Plafond de crédit">
              <input
                className={inputClass}
                type="number"
                min="0"
                value={form.creditLimit}
                onChange={(event) => setForm({ ...form, creditLimit: event.target.value })}
              />
            </Field>
          </div>
          <Field label="Notes">
            <textarea className={inputClass} rows={2} value={form.notes} onChange={(event) => setForm({ ...form, notes: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Enregistrer"}
          </button>
        </form>
      </Modal>

      <Modal open={Boolean(history)} onClose={() => setHistory(null)} title="Historique du tiers" wide>
        {history ? (
          <div>
            <p className="mb-4 text-sm text-slate-600">
              <span className="font-medium text-slate-900">{history.party.name}</span> — encours{" "}
              <span className="font-medium">{money(history.outstanding)}</span>
            </p>
            {history.documents.length === 0 ? (
              <Empty>Aucun document pour ce tiers.</Empty>
            ) : (
              <TableWrap>
                <table>
                  <thead>
                    <tr>
                      <th className={thClass}>Document</th>
                      <th className={thClass}>Date</th>
                      <th className={thClass}>Statut</th>
                      <th className={thClass}>Total</th>
                      <th className={thClass}>Réglé</th>
                      <th className={thClass}>Solde</th>
                    </tr>
                  </thead>
                  <tbody>
                    {history.documents.map((document) => (
                      <tr key={document.id}>
                        <td className={tdClass}>
                          {document.number ?? "brouillon"} <span className="text-xs text-slate-500">({label(document.type)})</span>
                        </td>
                        <td className={tdClass}>{date(document.issueDate)}</td>
                        <td className={tdClass}>
                          <StatusBadge status={document.status} />
                        </td>
                        <td className={tdClass}>{money(document.total)}</td>
                        <td className={tdClass}>{money(document.paid)}</td>
                        <td className={tdClass}>{money(document.balance)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </TableWrap>
            )}
          </div>
        ) : null}
      </Modal>
    </div>
  );
}
