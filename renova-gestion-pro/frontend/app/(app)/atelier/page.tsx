"use client";

import { useState } from "react";
import { api, loadPermissions } from "@/lib/api";
import { useApiData } from "@/lib/hooks";
import { date, label, money, number, today } from "@/lib/format";
import {
  Card,
  Empty,
  ErrorBanner,
  Field,
  Modal,
  PageHeader,
  StatusBadge,
  TableWrap,
  buttonClass,
  dangerButtonClass,
  inputClass,
  secondaryButtonClass,
  tdClass,
  thClass,
} from "@/components/ui";

type Consumption = {
  id: number;
  articleId: number;
  articleCode: string;
  articleName: string;
  quantity: number;
  unitCost: number;
  totalCost: number;
};

type Intervention = {
  id: number;
  code: string;
  type: string;
  projectId?: number;
  projectCode?: string;
  clientId?: number;
  clientName?: string;
  description: string;
  area?: number;
  quantity?: number;
  unit?: string;
  laborCost: number;
  billedAmount: number;
  materialCost: number;
  totalCost: number;
  team?: string;
  status: string;
  plannedDate?: string;
  completedDate?: string;
  note?: string;
  consumptions: Consumption[];
};

type ProductionOrder = {
  id: number;
  reference: string;
  clientName?: string;
  projectCode?: string;
  description: string;
  material?: string;
  quantity?: number;
  fileName?: string;
  machine: string;
  priority: number;
  status: string;
  operatorName?: string;
  targetDate?: string;
  machineMinutes?: number;
  note?: string;
};

type Article = { id: number; code: string; name: string; purchasePrice: number };
type Party = { id: number; name: string; type: string };
type Project = { id: number; code: string; name: string };

export default function WorkshopPage() {
  const [tab, setTab] = useState<"interventions" | "production">("interventions");
  const [error, setError] = useState<string | null>(null);
  const [detail, setDetail] = useState<Intervention | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [consumptionOpen, setConsumptionOpen] = useState(false);
  const [orderOpen, setOrderOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState({
    type: "PEINTURE",
    projectId: "",
    clientId: "",
    description: "",
    area: "",
    quantity: "",
    unit: "",
    laborCost: "0",
    billedAmount: "0",
    team: "",
    plannedDate: today(),
    note: "",
  });
  const [consumptionForm, setConsumptionForm] = useState({ articleId: "", quantity: "1", unitCost: "0" });
  const [orderForm, setOrderForm] = useState({
    clientId: "",
    projectId: "",
    description: "",
    material: "",
    quantity: "",
    fileName: "",
    machine: "CNC",
    priority: "2",
    targetDate: "",
    note: "",
  });

  const canWrite = loadPermissions().workshop?.write;
  const interventions = useApiData<Intervention[]>("/api/workshop/interventions");
  const production = useApiData<ProductionOrder[]>("/api/workshop/production");
  const articles = useApiData<Article[]>("/api/articles");
  const parties = useApiData<Party[]>("/api/parties");
  const projects = useApiData<Project[]>("/api/projects");
  const clients = (parties.data ?? []).filter((party) => party.type === "CLIENT");

  async function reloadAll() {
    await Promise.all([interventions.reload(), production.reload()]);
    if (detail) {
      setDetail(await api<Intervention>(`/api/workshop/interventions/${detail.id}`));
    }
  }

  async function openDetail(id: number) {
    setError(null);
    try {
      setDetail(await api<Intervention>(`/api/workshop/interventions/${id}`));
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function createIntervention(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/workshop/interventions", {
        method: "POST",
        body: {
          type: form.type,
          projectId: form.projectId ? Number(form.projectId) : null,
          clientId: form.clientId ? Number(form.clientId) : null,
          description: form.description,
          area: form.area ? Number(form.area) : 0,
          quantity: form.quantity ? Number(form.quantity) : 0,
          unit: form.unit || null,
          laborCost: Number(form.laborCost || 0),
          billedAmount: Number(form.billedAmount || 0),
          team: form.team || null,
          plannedDate: form.plannedDate || null,
          note: form.note || null,
        },
      });
      setFormOpen(false);
      await interventions.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function addConsumption(event: React.FormEvent) {
    event.preventDefault();
    if (!detail) return;
    setSaving(true);
    setError(null);
    try {
      await api(`/api/workshop/interventions/${detail.id}/consumptions`, {
        method: "POST",
        body: {
          articleId: Number(consumptionForm.articleId),
          quantity: Number(consumptionForm.quantity),
          unitCost: Number(consumptionForm.unitCost || 0),
        },
      });
      setConsumptionOpen(false);
      await reloadAll();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function changeInterventionStatus(id: number, status: string) {
    setError(null);
    try {
      await api(`/api/workshop/interventions/${id}/status`, { method: "POST", body: { status, note: null } });
      await reloadAll();
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function validateIntervention(id: number) {
    if (!window.confirm("Valider l'intervention ? Le stock sera déduit une seule fois et le coût matières figé.")) return;
    setError(null);
    try {
      await api(`/api/workshop/interventions/${id}/validate`, { method: "POST" });
      await reloadAll();
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function cancelIntervention(id: number) {
    const reason = window.prompt("Motif d'annulation de l'intervention");
    if (!reason) return;
    setError(null);
    try {
      await api(`/api/workshop/interventions/${id}/cancel`, { method: "POST", body: { reason } });
      await reloadAll();
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function createOrder(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/workshop/production", {
        method: "POST",
        body: {
          clientId: orderForm.clientId ? Number(orderForm.clientId) : null,
          projectId: orderForm.projectId ? Number(orderForm.projectId) : null,
          description: orderForm.description,
          material: orderForm.material || null,
          quantity: orderForm.quantity ? Number(orderForm.quantity) : 0,
          fileName: orderForm.fileName || null,
          machine: orderForm.machine,
          priority: Number(orderForm.priority || 2),
          targetDate: orderForm.targetDate || null,
          note: orderForm.note || null,
        },
      });
      setOrderOpen(false);
      await production.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function changeProductionStatus(order: ProductionOrder, status: string) {
    setError(null);
    try {
      await api(`/api/workshop/production/${order.id}/status`, {
        method: "POST",
        body: {
          status,
          operatorName: order.operatorName ?? null,
          machineMinutes: order.machineMinutes ?? null,
          note: order.note ?? null,
        },
      });
      await production.reload();
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  return (
    <div>
      <PageHeader
        title="Atelier & production"
        subtitle="Peinture, étanchéité, résine époxy, découpe CNC et gravure laser."
        actions={
          canWrite ? (
            tab === "interventions" ? (
              <button type="button" className={buttonClass} onClick={() => setFormOpen(true)}>
                Nouvelle intervention
              </button>
            ) : (
              <button type="button" className={buttonClass} onClick={() => setOrderOpen(true)}>
                Nouvel ordre de production
              </button>
            )
          ) : null
        }
      />
      <ErrorBanner message={error ?? interventions.error ?? production.error} />

      <div className="mb-4 flex gap-2">
        {(["interventions", "production"] as const).map((value) => (
          <button
            key={value}
            type="button"
            onClick={() => setTab(value)}
            className={`rounded-md px-3 py-1.5 text-sm capitalize ${
              tab === value ? "bg-emerald-700 text-white" : "bg-white text-slate-600 ring-1 ring-slate-200"
            }`}
          >
            {value}
          </button>
        ))}
      </div>

      {tab === "interventions" ? (
        <Card>
          {interventions.data && interventions.data.length === 0 ? <Empty>Aucune intervention.</Empty> : null}
          {interventions.data && interventions.data.length > 0 ? (
            <TableWrap>
              <table>
                <thead>
                  <tr>
                    <th className={thClass}>Code</th>
                    <th className={thClass}>Type</th>
                    <th className={thClass}>Chantier / client</th>
                    <th className={thClass}>Statut</th>
                    <th className={thClass}>Coût matières</th>
                    <th className={thClass}>Facturé</th>
                    <th className={thClass} />
                  </tr>
                </thead>
                <tbody>
                  {interventions.data.map((intervention) => (
                    <tr key={intervention.id}>
                      <td className={tdClass}>{intervention.code}</td>
                      <td className={tdClass}>{label(intervention.type)}</td>
                      <td className={tdClass}>
                        {intervention.projectCode ?? intervention.clientName ?? "—"}
                        <span className="block text-xs text-slate-500">{intervention.description}</span>
                      </td>
                      <td className={tdClass}>
                        <StatusBadge status={intervention.status} />
                      </td>
                      <td className={tdClass}>{money(intervention.materialCost)}</td>
                      <td className={tdClass}>{money(intervention.billedAmount)}</td>
                      <td className={tdClass}>
                        <button type="button" className={secondaryButtonClass} onClick={() => void openDetail(intervention.id)}>
                          Ouvrir
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
          ) : null}
        </Card>
      ) : null}

      {tab === "production" ? (
        <Card>
          {production.data && production.data.length === 0 ? <Empty>Aucun ordre de production.</Empty> : null}
          {production.data && production.data.length > 0 ? (
            <TableWrap>
              <table>
                <thead>
                  <tr>
                    <th className={thClass}>Référence</th>
                    <th className={thClass}>Description</th>
                    <th className={thClass}>Machine</th>
                    <th className={thClass}>Priorité</th>
                    <th className={thClass}>Cible</th>
                    <th className={thClass}>Statut</th>
                  </tr>
                </thead>
                <tbody>
                  {production.data.map((order) => (
                    <tr key={order.id}>
                      <td className={tdClass}>{order.reference}</td>
                      <td className={tdClass}>
                        {order.description}
                        <span className="block text-xs text-slate-500">
                          {order.material ?? ""} {order.fileName ? `· ${order.fileName}` : ""}
                        </span>
                      </td>
                      <td className={tdClass}>{label(order.machine)}</td>
                      <td className={tdClass}>{order.priority}</td>
                      <td className={tdClass}>{date(order.targetDate)}</td>
                      <td className={tdClass}>
                        {canWrite ? (
                          <select
                            className={`${inputClass} max-w-44`}
                            value={order.status}
                            onChange={(event) => void changeProductionStatus(order, event.target.value)}
                          >
                            {["CREE", "EN_FILE", "EN_PRODUCTION", "CONTROLE", "TERMINE", "LIVRE"].map((value) => (
                              <option key={value} value={value}>
                                {label(value)}
                              </option>
                            ))}
                          </select>
                        ) : (
                          <StatusBadge status={order.status} />
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
          ) : null}
        </Card>
      ) : null}

      <Modal open={formOpen} onClose={() => setFormOpen(false)} title="Nouvelle intervention" wide>
        <form onSubmit={createIntervention} className="space-y-3">
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Type">
              <select className={inputClass} value={form.type} onChange={(event) => setForm({ ...form, type: event.target.value })}>
                {["PEINTURE", "ETANCHEITE", "RESINE_EPOXY", "CNC", "LASER", "AUTRE"].map((value) => (
                  <option key={value} value={value}>
                    {label(value)}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Chantier">
              <select className={inputClass} value={form.projectId} onChange={(event) => setForm({ ...form, projectId: event.target.value })}>
                <option value="">Aucun</option>
                {(projects.data ?? []).map((project) => (
                  <option key={project.id} value={project.id}>
                    {project.code} — {project.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Client">
              <select className={inputClass} value={form.clientId} onChange={(event) => setForm({ ...form, clientId: event.target.value })}>
                <option value="">Aucun</option>
                {clients.map((party) => (
                  <option key={party.id} value={party.id}>
                    {party.name}
                  </option>
                ))}
              </select>
            </Field>
          </div>
          <Field label="Description">
            <input className={inputClass} value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-4">
            <Field label="Surface (m²)">
              <input className={inputClass} type="number" min="0" value={form.area} onChange={(event) => setForm({ ...form, area: event.target.value })} />
            </Field>
            <Field label="Quantité">
              <input className={inputClass} type="number" min="0" value={form.quantity} onChange={(event) => setForm({ ...form, quantity: event.target.value })} />
            </Field>
            <Field label="Unité">
              <input className={inputClass} value={form.unit} onChange={(event) => setForm({ ...form, unit: event.target.value })} placeholder="m², ml, pièce" />
            </Field>
            <Field label="Date prévue">
              <input className={inputClass} type="date" value={form.plannedDate} onChange={(event) => setForm({ ...form, plannedDate: event.target.value })} />
            </Field>
          </div>
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Main-d'œuvre">
              <input className={inputClass} type="number" min="0" value={form.laborCost} onChange={(event) => setForm({ ...form, laborCost: event.target.value })} />
            </Field>
            <Field label="Montant facturé">
              <input className={inputClass} type="number" min="0" value={form.billedAmount} onChange={(event) => setForm({ ...form, billedAmount: event.target.value })} />
            </Field>
            <Field label="Équipe">
              <input className={inputClass} value={form.team} onChange={(event) => setForm({ ...form, team: event.target.value })} />
            </Field>
          </div>
          <Field label="Note">
            <textarea className={inputClass} rows={2} value={form.note} onChange={(event) => setForm({ ...form, note: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Création…" : "Créer l'intervention"}
          </button>
        </form>
      </Modal>

      <Modal open={Boolean(detail)} onClose={() => setDetail(null)} title={detail ? `Intervention ${detail.code}` : ""} wide>
        {detail ? (
          <div className="space-y-4">
            <div className="grid gap-3 text-sm sm:grid-cols-3">
              <p>
                <span className="block text-xs text-slate-500">Type</span>
                {label(detail.type)}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Statut</span>
                <StatusBadge status={detail.status} />
              </p>
              <p>
                <span className="block text-xs text-slate-500">Total coût</span>
                {money(detail.totalCost)}
              </p>
            </div>
            <p className="text-sm text-slate-600">{detail.description}</p>

            <div>
              <div className="mb-1 flex items-center justify-between">
                <p className="text-sm font-medium text-slate-700">Consommations de stock</p>
                {canWrite && detail.status !== "ANNULEE" ? (
                  <button type="button" className={secondaryButtonClass} onClick={() => setConsumptionOpen(true)}>
                    Ajouter
                  </button>
                ) : null}
              </div>
              {detail.consumptions.length === 0 ? (
                <Empty>Aucune consommation.</Empty>
              ) : (
                <TableWrap>
                  <table>
                    <thead>
                      <tr>
                        <th className={thClass}>Article</th>
                        <th className={thClass}>Quantité</th>
                        <th className={thClass}>Coût unitaire</th>
                        <th className={thClass}>Total</th>
                      </tr>
                    </thead>
                    <tbody>
                      {detail.consumptions.map((consumption) => (
                        <tr key={consumption.id}>
                          <td className={tdClass}>
                            {consumption.articleCode} — {consumption.articleName}
                          </td>
                          <td className={tdClass}>{number(consumption.quantity, 2)}</td>
                          <td className={tdClass}>{money(consumption.unitCost)}</td>
                          <td className={tdClass}>{money(consumption.totalCost)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </TableWrap>
              )}
            </div>

            {canWrite && detail.status !== "ANNULEE" ? (
              <div className="flex flex-wrap gap-2">
                <select className={`${inputClass} max-w-48`} value={detail.status} onChange={(event) => void changeInterventionStatus(detail.id, event.target.value)}>
                  {["A_PLANIFIER", "PLANIFIEE", "EN_COURS", "TERMINEE", "CONTROLEE"].map((value) => (
                    <option key={value} value={value}>
                      {label(value)}
                    </option>
                  ))}
                </select>
                {detail.status !== "CONTROLEE" ? (
                  <button type="button" className={buttonClass} onClick={() => void validateIntervention(detail.id)}>
                    Valider et déduire le stock
                  </button>
                ) : null}
                <button type="button" className={dangerButtonClass} onClick={() => void cancelIntervention(detail.id)}>
                  Annuler
                </button>
              </div>
            ) : null}
          </div>
        ) : null}
      </Modal>

      <Modal open={consumptionOpen} onClose={() => setConsumptionOpen(false)} title="Consommation de stock">
        <form onSubmit={addConsumption} className="space-y-3">
          <Field label="Article">
            <select className={inputClass} value={consumptionForm.articleId} onChange={(event) => setConsumptionForm({ ...consumptionForm, articleId: event.target.value })} required>
              <option value="">Sélectionner…</option>
              {(articles.data ?? []).map((article) => (
                <option key={article.id} value={article.id}>
                  {article.code} — {article.name}
                </option>
              ))}
            </select>
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Quantité">
              <input className={inputClass} type="number" min="0.001" step="0.001" value={consumptionForm.quantity} onChange={(event) => setConsumptionForm({ ...consumptionForm, quantity: event.target.value })} required />
            </Field>
            <Field label="Coût unitaire">
              <input className={inputClass} type="number" min="0" value={consumptionForm.unitCost} onChange={(event) => setConsumptionForm({ ...consumptionForm, unitCost: event.target.value })} />
            </Field>
          </div>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Ajouter la consommation"}
          </button>
        </form>
      </Modal>

      <Modal open={orderOpen} onClose={() => setOrderOpen(false)} title="Nouvel ordre de production" wide>
        <form onSubmit={createOrder} className="space-y-3">
          <Field label="Description">
            <input className={inputClass} value={orderForm.description} onChange={(event) => setOrderForm({ ...orderForm, description: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Machine">
              <select className={inputClass} value={orderForm.machine} onChange={(event) => setOrderForm({ ...orderForm, machine: event.target.value })}>
                <option value="CNC">CNC</option>
                <option value="LASER_CO2">Laser CO2</option>
                <option value="AUTRE">Autre</option>
              </select>
            </Field>
            <Field label="Priorité (1 = urgente)">
              <input className={inputClass} type="number" min="0" value={orderForm.priority} onChange={(event) => setOrderForm({ ...orderForm, priority: event.target.value })} />
            </Field>
            <Field label="Date cible">
              <input className={inputClass} type="date" value={orderForm.targetDate} onChange={(event) => setOrderForm({ ...orderForm, targetDate: event.target.value })} />
            </Field>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Client">
              <select className={inputClass} value={orderForm.clientId} onChange={(event) => setOrderForm({ ...orderForm, clientId: event.target.value })}>
                <option value="">Aucun</option>
                {clients.map((party) => (
                  <option key={party.id} value={party.id}>
                    {party.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Chantier">
              <select className={inputClass} value={orderForm.projectId} onChange={(event) => setOrderForm({ ...orderForm, projectId: event.target.value })}>
                <option value="">Aucun</option>
                {(projects.data ?? []).map((project) => (
                  <option key={project.id} value={project.id}>
                    {project.code} — {project.name}
                  </option>
                ))}
              </select>
            </Field>
          </div>
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Matière">
              <input className={inputClass} value={orderForm.material} onChange={(event) => setOrderForm({ ...orderForm, material: event.target.value })} />
            </Field>
            <Field label="Quantité">
              <input className={inputClass} type="number" min="0" value={orderForm.quantity} onChange={(event) => setOrderForm({ ...orderForm, quantity: event.target.value })} />
            </Field>
            <Field label="Fichier / plan">
              <input className={inputClass} value={orderForm.fileName} onChange={(event) => setOrderForm({ ...orderForm, fileName: event.target.value })} />
            </Field>
          </div>
          <Field label="Note">
            <textarea className={inputClass} rows={2} value={orderForm.note} onChange={(event) => setOrderForm({ ...orderForm, note: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Création…" : "Créer l'ordre"}
          </button>
        </form>
      </Modal>
    </div>
  );
}
