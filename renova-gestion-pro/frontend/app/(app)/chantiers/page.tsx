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
  inputClass,
  secondaryButtonClass,
  tdClass,
  thClass,
} from "@/components/ui";

type ProjectSummary = {
  id: number;
  code: string;
  name: string;
  clientName?: string;
  status: string;
  progressPercent: number;
  budgetTotal: number;
  realCost: number;
  revenue: number;
  margin: number;
};

type Project = ProjectSummary & {
  clientId?: number;
  location?: string;
  managerName?: string;
  startDate?: string;
  endDate?: string;
  description?: string;
  marginRate?: number;
  laborCost?: number;
  stockCost?: number;
  budgetLines: { id: number; category: string; label: string; plannedAmount: number }[];
  costs: { id: number; category: string; label: string; amount: number; costDate: string; supplierName?: string; origin?: string }[];
  progress: { id: number; progressPercent: number; note?: string; reportedOn: string; reportedBy?: string }[];
  assignments: { id: number; employeeId: number; employeeName: string; roleLabel: string; startDate: string; endDate?: string }[];
};

type Party = { id: number; name: string; type: string };
type Employee = { id: number; fullName: string; position: string };

const emptyProject = {
  name: "",
  clientId: "",
  location: "",
  managerName: "",
  startDate: today(),
  endDate: "",
  description: "",
};

export default function ProjectsPage() {
  const [statusFilter, setStatusFilter] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [detail, setDetail] = useState<Project | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [costOpen, setCostOpen] = useState(false);
  const [progressOpen, setProgressOpen] = useState(false);
  const [assignOpen, setAssignOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [projectForm, setProjectForm] = useState(emptyProject);
  const [costForm, setCostForm] = useState({ category: "MATERIAUX", label: "", amount: "0", costDate: today(), supplierId: "", reference: "" });
  const [progressForm, setProgressForm] = useState({ progressPercent: "0", note: "", reportedOn: today() });
  const [assignForm, setAssignForm] = useState({ employeeId: "", roleLabel: "", startDate: today(), endDate: "" });
  const permissions = loadPermissions();

  const projects = useApiData<ProjectSummary[]>(`/api/projects${statusFilter ? `?status=${statusFilter}` : ""}`);
  const parties = useApiData<Party[]>("/api/parties");
  const employees = useApiData<Employee[]>(permissions.hr?.read ? "/api/hr/employees" : null);

  const canWrite = permissions.projects?.write;
  const clients = (parties.data ?? []).filter((party) => party.type === "CLIENT");
  const suppliers = (parties.data ?? []).filter((party) => party.type === "FOURNISSEUR");

  async function openDetail(id: number) {
    setError(null);
    try {
      setDetail(await api<Project>(`/api/projects/${id}`));
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function createProject(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/projects", {
        method: "POST",
        body: {
          name: projectForm.name,
          clientId: projectForm.clientId ? Number(projectForm.clientId) : null,
          location: projectForm.location || null,
          managerName: projectForm.managerName || null,
          startDate: projectForm.startDate || null,
          endDate: projectForm.endDate || null,
          description: projectForm.description || null,
        },
      });
      setCreateOpen(false);
      setProjectForm(emptyProject);
      await projects.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function addCost(event: React.FormEvent) {
    event.preventDefault();
    if (!detail) return;
    setSaving(true);
    setError(null);
    try {
      await api(`/api/projects/${detail.id}/costs`, {
        method: "POST",
        body: {
          category: costForm.category,
          label: costForm.label,
          amount: Number(costForm.amount),
          costDate: costForm.costDate,
          supplierId: costForm.supplierId ? Number(costForm.supplierId) : null,
          reference: costForm.reference || null,
        },
      });
      setCostOpen(false);
      await projects.reload();
      await openDetail(detail.id);
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function addProgress(event: React.FormEvent) {
    event.preventDefault();
    if (!detail) return;
    setSaving(true);
    setError(null);
    try {
      await api(`/api/projects/${detail.id}/progress`, {
        method: "POST",
        body: {
          progressPercent: Number(progressForm.progressPercent),
          note: progressForm.note || null,
          reportedOn: progressForm.reportedOn,
        },
      });
      setProgressOpen(false);
      await projects.reload();
      await openDetail(detail.id);
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function assign(event: React.FormEvent) {
    event.preventDefault();
    if (!detail) return;
    setSaving(true);
    setError(null);
    try {
      await api(`/api/projects/${detail.id}/assignments`, {
        method: "POST",
        body: {
          employeeId: Number(assignForm.employeeId),
          roleLabel: assignForm.roleLabel,
          startDate: assignForm.startDate,
          endDate: assignForm.endDate || null,
        },
      });
      setAssignOpen(false);
      await openDetail(detail.id);
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function changeStatus(value: string) {
    if (!detail) return;
    setError(null);
    try {
      await api(`/api/projects/${detail.id}`, {
        method: "PUT",
        body: {
          name: detail.name,
          clientId: detail.clientId ?? null,
          location: detail.location ?? null,
          managerName: detail.managerName ?? null,
          startDate: detail.startDate ?? null,
          endDate: detail.endDate ?? null,
          status: value,
          description: detail.description ?? null,
        },
      });
      await projects.reload();
      await openDetail(detail.id);
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  return (
    <div>
      <PageHeader
        title="Chantiers"
        subtitle="Budget, coûts réels, main-d'œuvre, stock consommé et avancement."
        actions={
          canWrite ? (
            <button type="button" className={buttonClass} onClick={() => setCreateOpen(true)}>
              Nouveau chantier
            </button>
          ) : null
        }
      />
      <ErrorBanner message={error ?? projects.error} />

      <Card>
        <div className="mb-4 flex flex-wrap gap-2">
          <select className={`${inputClass} max-w-52`} value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
            <option value="">Tous les statuts</option>
            {["PLANIFIE", "EN_COURS", "SUSPENDU", "TERMINE", "ARCHIVE"].map((value) => (
              <option key={value} value={value}>
                {label(value)}
              </option>
            ))}
          </select>
          <button type="button" className={secondaryButtonClass} onClick={() => void projects.reload()}>
            Actualiser
          </button>
        </div>

        {projects.data && projects.data.length === 0 ? <Empty>Aucun chantier.</Empty> : null}

        {projects.data && projects.data.length > 0 ? (
          <TableWrap>
            <table>
              <thead>
                <tr>
                  <th className={thClass}>Chantier</th>
                  <th className={thClass}>Client</th>
                  <th className={thClass}>Statut</th>
                  <th className={thClass}>Avancement</th>
                  <th className={thClass}>Budget</th>
                  <th className={thClass}>Coûts</th>
                  <th className={thClass}>Marge</th>
                  <th className={thClass} />
                </tr>
              </thead>
              <tbody>
                {projects.data.map((project) => (
                  <tr key={project.id}>
                    <td className={tdClass}>
                      <span className="font-medium">{project.code}</span>
                      <span className="block text-xs text-slate-500">{project.name}</span>
                    </td>
                    <td className={tdClass}>{project.clientName ?? "—"}</td>
                    <td className={tdClass}>
                      <StatusBadge status={project.status} />
                    </td>
                    <td className={tdClass}>{number(project.progressPercent, 0)} %</td>
                    <td className={tdClass}>{money(project.budgetTotal)}</td>
                    <td className={tdClass}>{money(project.realCost)}</td>
                    <td className={tdClass}>{money(project.margin)}</td>
                    <td className={tdClass}>
                      <button type="button" className={secondaryButtonClass} onClick={() => void openDetail(project.id)}>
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

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Nouveau chantier">
        <form onSubmit={createProject} className="space-y-3">
          <Field label="Intitulé">
            <input className={inputClass} value={projectForm.name} onChange={(event) => setProjectForm({ ...projectForm, name: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Client">
              <select className={inputClass} value={projectForm.clientId} onChange={(event) => setProjectForm({ ...projectForm, clientId: event.target.value })}>
                <option value="">Aucun</option>
                {clients.map((party) => (
                  <option key={party.id} value={party.id}>
                    {party.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Lieu">
              <input className={inputClass} value={projectForm.location} onChange={(event) => setProjectForm({ ...projectForm, location: event.target.value })} />
            </Field>
          </div>
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Conducteur">
              <input className={inputClass} value={projectForm.managerName} onChange={(event) => setProjectForm({ ...projectForm, managerName: event.target.value })} />
            </Field>
            <Field label="Début">
              <input className={inputClass} type="date" value={projectForm.startDate} onChange={(event) => setProjectForm({ ...projectForm, startDate: event.target.value })} />
            </Field>
            <Field label="Fin prévue">
              <input className={inputClass} type="date" value={projectForm.endDate} onChange={(event) => setProjectForm({ ...projectForm, endDate: event.target.value })} />
            </Field>
          </div>
          <Field label="Description">
            <textarea className={inputClass} rows={3} value={projectForm.description} onChange={(event) => setProjectForm({ ...projectForm, description: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Création…" : "Créer le chantier"}
          </button>
        </form>
      </Modal>

      <Modal open={Boolean(detail)} onClose={() => setDetail(null)} title={detail ? `${detail.code} — ${detail.name}` : ""} wide>
        {detail ? (
          <div className="space-y-5">
            <div className="grid gap-3 text-sm sm:grid-cols-3">
              <p>
                <span className="block text-xs text-slate-500">Client</span>
                {detail.clientName ?? "—"}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Période</span>
                {date(detail.startDate)} → {date(detail.endDate)}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Lieu</span>
                {detail.location ?? "—"}
              </p>
            </div>

            <div className="grid gap-3 sm:grid-cols-4">
              <div className="rounded-lg border border-slate-200 p-3">
                <p className="text-xs text-slate-500">Budget</p>
                <p className="font-semibold">{money(detail.budgetTotal)}</p>
              </div>
              <div className="rounded-lg border border-slate-200 p-3">
                <p className="text-xs text-slate-500">Coûts réels</p>
                <p className="font-semibold">{money(detail.realCost)}</p>
              </div>
              <div className="rounded-lg border border-slate-200 p-3">
                <p className="text-xs text-slate-500">Facturé</p>
                <p className="font-semibold">{money(detail.revenue)}</p>
              </div>
              <div className="rounded-lg border border-slate-200 p-3">
                <p className="text-xs text-slate-500">Marge</p>
                <p className="font-semibold">{money(detail.margin)}</p>
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-3">
              <span className="text-sm text-slate-600">Statut</span>
              <select className={`${inputClass} max-w-48`} value={detail.status} onChange={(event) => void changeStatus(event.target.value)} disabled={!canWrite}>
                {["PLANIFIE", "EN_COURS", "SUSPENDU", "TERMINE", "ARCHIVE"].map((value) => (
                  <option key={value} value={value}>
                    {label(value)}
                  </option>
                ))}
              </select>
              <span className="text-sm text-slate-600">Avancement {number(detail.progressPercent, 0)} %</span>
            </div>

            {canWrite ? (
              <div className="flex flex-wrap gap-2">
                <button type="button" className={buttonClass} onClick={() => setCostOpen(true)}>
                  Saisir un coût
                </button>
                <button type="button" className={secondaryButtonClass} onClick={() => setProgressOpen(true)}>
                  Mettre à jour l&apos;avancement
                </button>
                {employees.data ? (
                  <button type="button" className={secondaryButtonClass} onClick={() => setAssignOpen(true)}>
                    Affecter un employé
                  </button>
                ) : null}
              </div>
            ) : null}

            <div>
              <p className="mb-1 text-sm font-medium text-slate-700">Coûts</p>
              {detail.costs.length === 0 ? (
                <Empty>Aucun coût enregistré.</Empty>
              ) : (
                <TableWrap>
                  <table>
                    <thead>
                      <tr>
                        <th className={thClass}>Date</th>
                        <th className={thClass}>Catégorie</th>
                        <th className={thClass}>Libellé</th>
                        <th className={thClass}>Fournisseur</th>
                        <th className={thClass}>Montant</th>
                      </tr>
                    </thead>
                    <tbody>
                      {detail.costs.map((cost) => (
                        <tr key={cost.id}>
                          <td className={tdClass}>{date(cost.costDate)}</td>
                          <td className={tdClass}>{label(cost.category)}</td>
                          <td className={tdClass}>{cost.label}</td>
                          <td className={tdClass}>{cost.supplierName ?? "—"}</td>
                          <td className={tdClass}>{money(cost.amount)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </TableWrap>
              )}
            </div>

            <div className="grid gap-4 md:grid-cols-2">
              <div>
                <p className="mb-1 text-sm font-medium text-slate-700">Avancement</p>
                {detail.progress.length === 0 ? (
                  <Empty>Aucun relevé.</Empty>
                ) : (
                  <ul className="space-y-2 text-sm text-slate-600">
                    {detail.progress.map((point) => (
                      <li key={point.id}>
                        {date(point.reportedOn)} — {number(point.progressPercent, 0)} % {point.note ? `· ${point.note}` : ""}
                      </li>
                    ))}
                  </ul>
                )}
              </div>
              <div>
                <p className="mb-1 text-sm font-medium text-slate-700">Équipe affectée</p>
                {detail.assignments.length === 0 ? (
                  <Empty>Aucune affectation.</Empty>
                ) : (
                  <ul className="space-y-2 text-sm text-slate-600">
                    {detail.assignments.map((assignment) => (
                      <li key={assignment.id}>
                        {assignment.employeeName} — {assignment.roleLabel} ({date(assignment.startDate)})
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
          </div>
        ) : null}
      </Modal>

      <Modal open={costOpen} onClose={() => setCostOpen(false)} title="Saisir un coût de chantier">
        <form onSubmit={addCost} className="space-y-3">
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Catégorie">
              <select className={inputClass} value={costForm.category} onChange={(event) => setCostForm({ ...costForm, category: event.target.value })}>
                {["MATERIAUX", "MAIN_OEUVRE", "SOUS_TRAITANCE", "LOGISTIQUE", "AUTRES"].map((value) => (
                  <option key={value} value={value}>
                    {label(value)}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Montant">
              <input className={inputClass} type="number" min="0.01" step="0.01" value={costForm.amount} onChange={(event) => setCostForm({ ...costForm, amount: event.target.value })} required />
            </Field>
          </div>
          <Field label="Libellé">
            <input className={inputClass} value={costForm.label} onChange={(event) => setCostForm({ ...costForm, label: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Date">
              <input className={inputClass} type="date" value={costForm.costDate} onChange={(event) => setCostForm({ ...costForm, costDate: event.target.value })} />
            </Field>
            <Field label="Fournisseur">
              <select className={inputClass} value={costForm.supplierId} onChange={(event) => setCostForm({ ...costForm, supplierId: event.target.value })}>
                <option value="">Aucun</option>
                {suppliers.map((party) => (
                  <option key={party.id} value={party.id}>
                    {party.name}
                  </option>
                ))}
              </select>
            </Field>
          </div>
          <Field label="Référence">
            <input className={inputClass} value={costForm.reference} onChange={(event) => setCostForm({ ...costForm, reference: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Enregistrer le coût"}
          </button>
        </form>
      </Modal>

      <Modal open={progressOpen} onClose={() => setProgressOpen(false)} title="Avancement du chantier">
        <form onSubmit={addProgress} className="space-y-3">
          <Field label="Avancement (%)">
            <input className={inputClass} type="number" min="0" max="100" step="1" value={progressForm.progressPercent} onChange={(event) => setProgressForm({ ...progressForm, progressPercent: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Date du relevé">
              <input className={inputClass} type="date" value={progressForm.reportedOn} onChange={(event) => setProgressForm({ ...progressForm, reportedOn: event.target.value })} />
            </Field>
            <Field label="Note">
              <input className={inputClass} value={progressForm.note} onChange={(event) => setProgressForm({ ...progressForm, note: event.target.value })} />
            </Field>
          </div>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Enregistrer le relevé"}
          </button>
        </form>
      </Modal>

      <Modal open={assignOpen} onClose={() => setAssignOpen(false)} title="Affecter un employé">
        <form onSubmit={assign} className="space-y-3">
          <Field label="Employé">
            <select className={inputClass} value={assignForm.employeeId} onChange={(event) => setAssignForm({ ...assignForm, employeeId: event.target.value })} required>
              <option value="">Sélectionner…</option>
              {(employees.data ?? []).map((employee) => (
                <option key={employee.id} value={employee.id}>
                  {employee.fullName} — {employee.position}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Rôle sur le chantier">
            <input className={inputClass} value={assignForm.roleLabel} onChange={(event) => setAssignForm({ ...assignForm, roleLabel: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Début">
              <input className={inputClass} type="date" value={assignForm.startDate} onChange={(event) => setAssignForm({ ...assignForm, startDate: event.target.value })} required />
            </Field>
            <Field label="Fin">
              <input className={inputClass} type="date" value={assignForm.endDate} onChange={(event) => setAssignForm({ ...assignForm, endDate: event.target.value })} />
            </Field>
          </div>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Affectation…" : "Affecter"}
          </button>
        </form>
      </Modal>
    </div>
  );
}
