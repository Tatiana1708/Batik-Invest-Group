"use client";

import { useState } from "react";
import { api, loadPermissions } from "@/lib/api";
import { useApiData } from "@/lib/hooks";
import { date, dateTime, label, money, today } from "@/lib/format";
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

type Employee = {
  id: number;
  code: string;
  fullName: string;
  position: string;
  phone?: string;
  email?: string;
  hireDate?: string;
  contractSalary: number;
  status: string;
  notes?: string;
};

type Advance = {
  id: number;
  employeeId: number;
  employeeName: string;
  advanceDate: string;
  amount: number;
  reason?: string;
  settled: boolean;
};

type Payslip = {
  id: number;
  employeeId: number;
  employeeName: string;
  periodYear: number;
  periodMonth: number;
  grossSalary: number;
  advances: number;
  otherDeductions: number;
  netPayable: number;
  status: string;
  generatedAt: string;
  note?: string;
};

export default function HrPage() {
  const [tab, setTab] = useState<"personnel" | "avances" | "paie">("personnel");
  const [error, setError] = useState<string | null>(null);
  const [employeeOpen, setEmployeeOpen] = useState(false);
  const [advanceOpen, setAdvanceOpen] = useState(false);
  const [payslipOpen, setPayslipOpen] = useState(false);
  const [saving, setSaving] = useState(false);

  const now = new Date();
  const [employeeForm, setEmployeeForm] = useState({
    code: "",
    fullName: "",
    position: "",
    phone: "",
    email: "",
    hireDate: today(),
    contractSalary: "0",
    status: "ACTIF",
    notes: "",
  });
  const [advanceForm, setAdvanceForm] = useState({ employeeId: "", amount: "0", advanceDate: today(), reason: "" });
  const [payslipForm, setPayslipForm] = useState({
    employeeId: "",
    periodYear: String(now.getFullYear()),
    periodMonth: String(now.getMonth() + 1),
    grossSalary: "0",
    otherDeductions: "0",
    note: "",
  });

  const canWrite = loadPermissions().hr?.write;
  const employees = useApiData<Employee[]>("/api/hr/employees");
  const advances = useApiData<Advance[]>("/api/hr/advances");
  const payslips = useApiData<Payslip[]>("/api/hr/payslips");

  async function createEmployee(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/hr/employees", {
        method: "POST",
        body: {
          ...employeeForm,
          code: employeeForm.code || null,
          contractSalary: Number(employeeForm.contractSalary || 0),
        },
      });
      setEmployeeOpen(false);
      await employees.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function createAdvance(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/hr/advances", {
        method: "POST",
        body: {
          employeeId: Number(advanceForm.employeeId),
          amount: Number(advanceForm.amount),
          advanceDate: advanceForm.advanceDate,
          reason: advanceForm.reason || null,
        },
      });
      setAdvanceOpen(false);
      await Promise.all([advances.reload(), employees.reload()]);
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function generatePayslip(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/hr/payslips", {
        method: "POST",
        body: {
          employeeId: Number(payslipForm.employeeId),
          periodYear: Number(payslipForm.periodYear),
          periodMonth: Number(payslipForm.periodMonth),
          grossSalary: Number(payslipForm.grossSalary),
          otherDeductions: Number(payslipForm.otherDeductions || 0),
          note: payslipForm.note || null,
        },
      });
      setPayslipOpen(false);
      await payslips.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function payslipStatus(payslip: Payslip, status: string) {
    setError(null);
    try {
      await api(`/api/hr/payslips/${payslip.id}/status`, { method: "POST", body: { status } });
      await payslips.reload();
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  return (
    <div>
      <PageHeader
        title="Personnel & paie"
        subtitle="Dossiers employés, avances déduites et bulletins. Les règles de paie restent à valider par le comptable."
        actions={
          canWrite ? (
            tab === "personnel" ? (
              <button type="button" className={buttonClass} onClick={() => setEmployeeOpen(true)}>
                Nouvel employé
              </button>
            ) : tab === "avances" ? (
              <button type="button" className={buttonClass} onClick={() => setAdvanceOpen(true)}>
                Nouvelle avance
              </button>
            ) : (
              <button type="button" className={buttonClass} onClick={() => setPayslipOpen(true)}>
                Générer un bulletin
              </button>
            )
          ) : null
        }
      />
      <ErrorBanner message={error ?? employees.error} />

      <div className="mb-4 flex gap-2">
        {(["personnel", "avances", "paie"] as const).map((value) => (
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

      {tab === "personnel" ? (
        <Card>
          <TableWrap>
            <table>
              <thead>
                <tr>
                  <th className={thClass}>Code</th>
                  <th className={thClass}>Nom</th>
                  <th className={thClass}>Poste</th>
                  <th className={thClass}>Contact</th>
                  <th className={thClass}>Embauche</th>
                  <th className={thClass}>Salaire contrat</th>
                  <th className={thClass}>Statut</th>
                </tr>
              </thead>
              <tbody>
                {(employees.data ?? []).map((employee) => (
                  <tr key={employee.id}>
                    <td className={tdClass}>{employee.code}</td>
                    <td className={tdClass}>{employee.fullName}</td>
                    <td className={tdClass}>{employee.position}</td>
                    <td className={tdClass}>
                      {employee.phone ?? "—"}
                      <span className="block text-xs text-slate-500">{employee.email ?? ""}</span>
                    </td>
                    <td className={tdClass}>{date(employee.hireDate)}</td>
                    <td className={tdClass}>{money(employee.contractSalary)}</td>
                    <td className={tdClass}>
                      <StatusBadge status={employee.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </TableWrap>
        </Card>
      ) : null}

      {tab === "avances" ? (
        <Card>
          {advances.data && advances.data.length === 0 ? <Empty>Aucune avance.</Empty> : null}
          {advances.data && advances.data.length > 0 ? (
            <TableWrap>
              <table>
                <thead>
                  <tr>
                    <th className={thClass}>Date</th>
                    <th className={thClass}>Employé</th>
                    <th className={thClass}>Montant</th>
                    <th className={thClass}>Motif</th>
                    <th className={thClass}>Statut</th>
                  </tr>
                </thead>
                <tbody>
                  {advances.data.map((advance) => (
                    <tr key={advance.id}>
                      <td className={tdClass}>{date(advance.advanceDate)}</td>
                      <td className={tdClass}>{advance.employeeName}</td>
                      <td className={tdClass}>{money(advance.amount)}</td>
                      <td className={tdClass}>{advance.reason ?? "—"}</td>
                      <td className={tdClass}>{advance.settled ? "Déduite" : "En cours"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
          ) : null}
        </Card>
      ) : null}

      {tab === "paie" ? (
        <Card>
          {payslips.data && payslips.data.length === 0 ? <Empty>Aucun bulletin.</Empty> : null}
          {payslips.data && payslips.data.length > 0 ? (
            <TableWrap>
              <table>
                <thead>
                  <tr>
                    <th className={thClass}>Période</th>
                    <th className={thClass}>Employé</th>
                    <th className={thClass}>Brut</th>
                    <th className={thClass}>Avances</th>
                    <th className={thClass}>Autres retenues</th>
                    <th className={thClass}>Net</th>
                    <th className={thClass}>Statut</th>
                  </tr>
                </thead>
                <tbody>
                  {payslips.data.map((payslip) => (
                    <tr key={payslip.id}>
                      <td className={tdClass}>
                        {String(payslip.periodMonth).padStart(2, "0")}/{payslip.periodYear}
                      </td>
                      <td className={tdClass}>{payslip.employeeName}</td>
                      <td className={tdClass}>{money(payslip.grossSalary)}</td>
                      <td className={tdClass}>{money(payslip.advances)}</td>
                      <td className={tdClass}>{money(payslip.otherDeductions)}</td>
                      <td className={tdClass}>{money(payslip.netPayable)}</td>
                      <td className={tdClass}>
                        {canWrite ? (
                          <select
                            className={`${inputClass} max-w-40`}
                            value={payslip.status}
                            onChange={(event) => void payslipStatus(payslip, event.target.value)}
                          >
                            {["BROUILLON", "VALIDE", "PAYE"].map((value) => (
                              <option key={value} value={value}>
                                {label(value)}
                              </option>
                            ))}
                          </select>
                        ) : (
                          <StatusBadge status={payslip.status} />
                        )}
                        <span className="mt-1 block text-xs text-slate-400">{dateTime(payslip.generatedAt)}</span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
          ) : null}
        </Card>
      ) : null}

      <Modal open={employeeOpen} onClose={() => setEmployeeOpen(false)} title="Nouvel employé">
        <form onSubmit={createEmployee} className="space-y-3">
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Code">
              <input className={inputClass} value={employeeForm.code} onChange={(event) => setEmployeeForm({ ...employeeForm, code: event.target.value })} placeholder="Automatique" />
            </Field>
            <Field label="Nom complet">
              <input className={inputClass} value={employeeForm.fullName} onChange={(event) => setEmployeeForm({ ...employeeForm, fullName: event.target.value })} required />
            </Field>
            <Field label="Poste">
              <input className={inputClass} value={employeeForm.position} onChange={(event) => setEmployeeForm({ ...employeeForm, position: event.target.value })} required />
            </Field>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Téléphone">
              <input className={inputClass} value={employeeForm.phone} onChange={(event) => setEmployeeForm({ ...employeeForm, phone: event.target.value })} />
            </Field>
            <Field label="Email">
              <input className={inputClass} type="email" value={employeeForm.email} onChange={(event) => setEmployeeForm({ ...employeeForm, email: event.target.value })} />
            </Field>
          </div>
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Date d'embauche">
              <input className={inputClass} type="date" value={employeeForm.hireDate} onChange={(event) => setEmployeeForm({ ...employeeForm, hireDate: event.target.value })} />
            </Field>
            <Field label="Salaire contractuel">
              <input className={inputClass} type="number" min="0" value={employeeForm.contractSalary} onChange={(event) => setEmployeeForm({ ...employeeForm, contractSalary: event.target.value })} />
            </Field>
            <Field label="Statut">
              <select className={inputClass} value={employeeForm.status} onChange={(event) => setEmployeeForm({ ...employeeForm, status: event.target.value })}>
                <option value="ACTIF">Actif</option>
                <option value="SUSPENDU">Suspendu</option>
                <option value="INACTIF">Inactif</option>
              </select>
            </Field>
          </div>
          <Field label="Notes">
            <textarea className={inputClass} rows={2} value={employeeForm.notes} onChange={(event) => setEmployeeForm({ ...employeeForm, notes: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Créer l'employé"}
          </button>
        </form>
      </Modal>

      <Modal open={advanceOpen} onClose={() => setAdvanceOpen(false)} title="Nouvelle avance sur salaire">
        <form onSubmit={createAdvance} className="space-y-3">
          <Field label="Employé">
            <select className={inputClass} value={advanceForm.employeeId} onChange={(event) => setAdvanceForm({ ...advanceForm, employeeId: event.target.value })} required>
              <option value="">Sélectionner…</option>
              {(employees.data ?? []).map((employee) => (
                <option key={employee.id} value={employee.id}>
                  {employee.fullName} — {employee.position}
                </option>
              ))}
            </select>
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Montant">
              <input className={inputClass} type="number" min="0.01" value={advanceForm.amount} onChange={(event) => setAdvanceForm({ ...advanceForm, amount: event.target.value })} required />
            </Field>
            <Field label="Date">
              <input className={inputClass} type="date" value={advanceForm.advanceDate} onChange={(event) => setAdvanceForm({ ...advanceForm, advanceDate: event.target.value })} />
            </Field>
          </div>
          <Field label="Motif">
            <input className={inputClass} value={advanceForm.reason} onChange={(event) => setAdvanceForm({ ...advanceForm, reason: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Accorder l'avance"}
          </button>
        </form>
      </Modal>

      <Modal open={payslipOpen} onClose={() => setPayslipOpen(false)} title="Générer un bulletin de paie">
        <form onSubmit={generatePayslip} className="space-y-3">
          <Field label="Employé">
            <select
              className={inputClass}
              value={payslipForm.employeeId}
              onChange={(event) => {
                const employee = (employees.data ?? []).find((item) => item.id === Number(event.target.value));
                setPayslipForm({
                  ...payslipForm,
                  employeeId: event.target.value,
                  grossSalary: employee ? String(employee.contractSalary ?? 0) : payslipForm.grossSalary,
                });
              }}
              required
            >
              <option value="">Sélectionner…</option>
              {(employees.data ?? []).map((employee) => (
                <option key={employee.id} value={employee.id}>
                  {employee.fullName} — {money(employee.contractSalary)}
                </option>
              ))}
            </select>
          </Field>
          <div className="grid gap-3 sm:grid-cols-4">
            <Field label="Année">
              <input className={inputClass} type="number" min="2000" max="2100" value={payslipForm.periodYear} onChange={(event) => setPayslipForm({ ...payslipForm, periodYear: event.target.value })} required />
            </Field>
            <Field label="Mois">
              <input className={inputClass} type="number" min="1" max="12" value={payslipForm.periodMonth} onChange={(event) => setPayslipForm({ ...payslipForm, periodMonth: event.target.value })} required />
            </Field>
            <Field label="Brut">
              <input className={inputClass} type="number" min="0" value={payslipForm.grossSalary} onChange={(event) => setPayslipForm({ ...payslipForm, grossSalary: event.target.value })} required />
            </Field>
            <Field label="Autres retenues">
              <input className={inputClass} type="number" min="0" value={payslipForm.otherDeductions} onChange={(event) => setPayslipForm({ ...payslipForm, otherDeductions: event.target.value })} />
            </Field>
          </div>
          <Field label="Note">
            <input className={inputClass} value={payslipForm.note} onChange={(event) => setPayslipForm({ ...payslipForm, note: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Génération…" : "Générer le bulletin"}
          </button>
          <p className="text-xs text-slate-400">
            Le calcul applique uniquement les avances non réglées et les retenues saisies. Les cotisations sociales et
            l&apos;impôt doivent être paramétrés par le comptable.
          </p>
        </form>
      </Modal>
    </div>
  );
}
