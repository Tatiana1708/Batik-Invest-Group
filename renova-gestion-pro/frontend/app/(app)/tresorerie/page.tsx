"use client";

import { useState } from "react";
import { api, loadPermissions } from "@/lib/api";
import { useApiData } from "@/lib/hooks";
import { date, label, money, monthStart, today } from "@/lib/format";
import {
  Badge,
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

type Account = {
  id: number;
  name: string;
  type: string;
  currency: string;
  openingBalance: number;
  balance: number;
  bankReference?: string;
  active: boolean;
};

type Entry = {
  id: number;
  accountId: number;
  accountName: string;
  direction: string;
  amount: number;
  category?: string;
  label: string;
  entryDate: string;
  reference?: string;
  reconciled: boolean;
  transferGroup?: string;
  sourceType?: string;
  createdAt: string;
};

type Statement = {
  accountId: number;
  accountName: string;
  from?: string;
  to?: string;
  openingBalance: number;
  receipts: number;
  expenses: number;
  transfersIn: number;
  transfersOut: number;
  closingBalance: number;
  entries: Entry[];
};

export default function TreasuryPage() {
  const [error, setError] = useState<string | null>(null);
  const [accountFilter, setAccountFilter] = useState("");
  const [from, setFrom] = useState(monthStart());
  const [to, setTo] = useState(today());
  const [accountOpen, setAccountOpen] = useState(false);
  const [entryOpen, setEntryOpen] = useState(false);
  const [transferOpen, setTransferOpen] = useState(false);
  const [statement, setStatement] = useState<Statement | null>(null);
  const [saving, setSaving] = useState(false);
  const [accountForm, setAccountForm] = useState({ name: "", type: "CAISSE", openingBalance: "0", bankReference: "" });
  const [entryForm, setEntryForm] = useState({
    accountId: "",
    direction: "RECETTE",
    amount: "0",
    category: "",
    label: "",
    entryDate: today(),
    reference: "",
  });
  const [transferForm, setTransferForm] = useState({ fromAccountId: "", toAccountId: "", amount: "0", label: "", entryDate: today() });

  const accounts = useApiData<Account[]>("/api/treasury/accounts");
  const query = new URLSearchParams();
  if (accountFilter) query.set("accountId", accountFilter);
  if (from) query.set("from", from);
  if (to) query.set("to", to);
  const entries = useApiData<Entry[]>(`/api/treasury/entries?${query.toString()}`);
  const canWrite = loadPermissions().treasury?.write;

  const totals = (accounts.data ?? []).reduce(
    (accumulator, account) => ({
      balance: accumulator.balance + Number(account.balance ?? 0),
      opening: accumulator.opening + Number(account.openingBalance ?? 0),
    }),
    { balance: 0, opening: 0 },
  );

  async function saveAccount(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/treasury/accounts", {
        method: "POST",
        body: { ...accountForm, openingBalance: Number(accountForm.openingBalance || 0) },
      });
      setAccountOpen(false);
      setAccountForm({ name: "", type: "CAISSE", openingBalance: "0", bankReference: "" });
      await accounts.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function saveEntry(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/treasury/entries", {
        method: "POST",
        body: {
          accountId: Number(entryForm.accountId),
          direction: entryForm.direction,
          amount: Number(entryForm.amount),
          category: entryForm.category || null,
          label: entryForm.label,
          entryDate: entryForm.entryDate,
          reference: entryForm.reference || null,
        },
      });
      setEntryOpen(false);
      await Promise.all([accounts.reload(), entries.reload()]);
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function saveTransfer(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/treasury/transfers", {
        method: "POST",
        body: {
          fromAccountId: Number(transferForm.fromAccountId),
          toAccountId: Number(transferForm.toAccountId),
          amount: Number(transferForm.amount),
          label: transferForm.label,
          entryDate: transferForm.entryDate,
        },
      });
      setTransferOpen(false);
      await Promise.all([accounts.reload(), entries.reload()]);
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function reconcile(entry: Entry) {
    setError(null);
    try {
      await api(`/api/treasury/entries/${entry.id}/reconcile?reconciled=${!entry.reconciled}`, { method: "PATCH" });
      await entries.reload();
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function openStatement(account: Account) {
    setError(null);
    try {
      setStatement(await api<Statement>(`/api/treasury/accounts/${account.id}/statement?from=${from}&to=${to}`));
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  return (
    <div>
      <PageHeader
        title="Trésorerie"
        subtitle="Chaque solde = solde initial + recettes − dépenses + transferts nets."
        actions={
          canWrite ? (
            <>
              <button type="button" className={buttonClass} onClick={() => setEntryOpen(true)}>
                Nouvelle écriture
              </button>
              <button type="button" className={secondaryButtonClass} onClick={() => setTransferOpen(true)}>
                Transfert
              </button>
              <button type="button" className={secondaryButtonClass} onClick={() => setAccountOpen(true)}>
                Nouveau compte
              </button>
            </>
          ) : null
        }
      />
      <ErrorBanner message={error ?? accounts.error ?? entries.error} />

      <div className="mb-5 grid gap-3 sm:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <p className="text-xs uppercase tracking-wide text-slate-500">Solde total</p>
          <p className="mt-1 text-xl font-semibold text-slate-900">{money(totals.balance)}</p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <p className="text-xs uppercase tracking-wide text-slate-500">Soldes initiaux</p>
          <p className="mt-1 text-xl font-semibold text-slate-900">{money(totals.opening)}</p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <p className="text-xs uppercase tracking-wide text-slate-500">Comptes actifs</p>
          <p className="mt-1 text-xl font-semibold text-slate-900">
            {(accounts.data ?? []).filter((account) => account.active).length}
          </p>
        </div>
      </div>

      <Card title="Comptes" className="mb-5">
        {accounts.data && accounts.data.length === 0 ? <Empty>Aucun compte.</Empty> : null}
        <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
          {(accounts.data ?? []).map((account) => (
            <div key={account.id} className="rounded-lg border border-slate-200 p-4">
              <div className="flex items-center justify-between">
                <p className="font-medium text-slate-900">{account.name}</p>
                <Badge tone={account.active ? "green" : "neutral"}>{label(account.type)}</Badge>
              </div>
              <p className="mt-2 text-lg font-semibold text-slate-900">{money(account.balance)}</p>
              <p className="text-xs text-slate-500">Initial : {money(account.openingBalance)}</p>
              <button type="button" className={`${secondaryButtonClass} mt-3 w-full`} onClick={() => void openStatement(account)}>
                Relevé
              </button>
            </div>
          ))}
        </div>
      </Card>

      <Card title="Écritures">
        <div className="mb-4 flex flex-wrap gap-2">
          <select className={`${inputClass} max-w-56`} value={accountFilter} onChange={(event) => setAccountFilter(event.target.value)}>
            <option value="">Tous les comptes</option>
            {(accounts.data ?? []).map((account) => (
              <option key={account.id} value={account.id}>
                {account.name}
              </option>
            ))}
          </select>
          <input className={`${inputClass} max-w-44`} type="date" value={from} onChange={(event) => setFrom(event.target.value)} />
          <input className={`${inputClass} max-w-44`} type="date" value={to} onChange={(event) => setTo(event.target.value)} />
          <button type="button" className={secondaryButtonClass} onClick={() => void entries.reload()}>
            Actualiser
          </button>
        </div>

        {entries.data && entries.data.length === 0 ? <Empty>Aucune écriture sur la période.</Empty> : null}

        {entries.data && entries.data.length > 0 ? (
          <TableWrap>
            <table>
              <thead>
                <tr>
                  <th className={thClass}>Date</th>
                  <th className={thClass}>Compte</th>
                  <th className={thClass}>Libellé</th>
                  <th className={thClass}>Catégorie</th>
                  <th className={thClass}>Sens</th>
                  <th className={thClass}>Montant</th>
                  <th className={thClass}>Rapproché</th>
                </tr>
              </thead>
              <tbody>
                {entries.data.map((entry) => (
                  <tr key={entry.id}>
                    <td className={tdClass}>{date(entry.entryDate)}</td>
                    <td className={tdClass}>{entry.accountName}</td>
                    <td className={tdClass}>
                      {entry.label}
                      {entry.reference ? <span className="block text-xs text-slate-500">{entry.reference}</span> : null}
                    </td>
                    <td className={tdClass}>{entry.category ?? "—"}</td>
                    <td className={tdClass}>
                      <Badge tone={entry.direction === "RECETTE" ? "green" : entry.direction === "DEPENSE" ? "red" : "blue"}>
                        {label(entry.direction)}
                      </Badge>
                    </td>
                    <td className={tdClass}>{money(entry.amount)}</td>
                    <td className={tdClass}>
                      {canWrite ? (
                        <button type="button" className={secondaryButtonClass} onClick={() => void reconcile(entry)}>
                          {entry.reconciled ? "Rapproché ✓" : "Rapprocher"}
                        </button>
                      ) : entry.reconciled ? (
                        "Oui"
                      ) : (
                        "Non"
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </TableWrap>
        ) : null}
      </Card>

      <Modal open={accountOpen} onClose={() => setAccountOpen(false)} title="Nouveau compte">
        <form onSubmit={saveAccount} className="space-y-3">
          <Field label="Nom">
            <input className={inputClass} value={accountForm.name} onChange={(event) => setAccountForm({ ...accountForm, name: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Type">
              <select className={inputClass} value={accountForm.type} onChange={(event) => setAccountForm({ ...accountForm, type: event.target.value })}>
                <option value="CAISSE">Caisse</option>
                <option value="BANQUE">Banque</option>
                <option value="MOBILE_MONEY">Mobile Money</option>
              </select>
            </Field>
            <Field label="Solde initial">
              <input className={inputClass} type="number" min="0" value={accountForm.openingBalance} onChange={(event) => setAccountForm({ ...accountForm, openingBalance: event.target.value })} />
            </Field>
          </div>
          <Field label="Référence bancaire">
            <input className={inputClass} value={accountForm.bankReference} onChange={(event) => setAccountForm({ ...accountForm, bankReference: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Création…" : "Créer le compte"}
          </button>
        </form>
      </Modal>

      <Modal open={entryOpen} onClose={() => setEntryOpen(false)} title="Nouvelle écriture">
        <form onSubmit={saveEntry} className="space-y-3">
          <Field label="Compte">
            <select className={inputClass} value={entryForm.accountId} onChange={(event) => setEntryForm({ ...entryForm, accountId: event.target.value })} required>
              <option value="">Sélectionner…</option>
              {(accounts.data ?? []).map((account) => (
                <option key={account.id} value={account.id}>
                  {account.name} — {money(account.balance)}
                </option>
              ))}
            </select>
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Sens">
              <select className={inputClass} value={entryForm.direction} onChange={(event) => setEntryForm({ ...entryForm, direction: event.target.value })}>
                <option value="RECETTE">Recette</option>
                <option value="DEPENSE">Dépense</option>
              </select>
            </Field>
            <Field label="Montant">
              <input className={inputClass} type="number" min="0.01" step="0.01" value={entryForm.amount} onChange={(event) => setEntryForm({ ...entryForm, amount: event.target.value })} required />
            </Field>
          </div>
          <Field label="Libellé">
            <input className={inputClass} value={entryForm.label} onChange={(event) => setEntryForm({ ...entryForm, label: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Catégorie">
              <input className={inputClass} value={entryForm.category} onChange={(event) => setEntryForm({ ...entryForm, category: event.target.value })} placeholder="Vente, salaires, loyer…" />
            </Field>
            <Field label="Date">
              <input className={inputClass} type="date" value={entryForm.entryDate} onChange={(event) => setEntryForm({ ...entryForm, entryDate: event.target.value })} />
            </Field>
          </div>
          <Field label="Référence">
            <input className={inputClass} value={entryForm.reference} onChange={(event) => setEntryForm({ ...entryForm, reference: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Enregistrer l'écriture"}
          </button>
        </form>
      </Modal>

      <Modal open={transferOpen} onClose={() => setTransferOpen(false)} title="Transfert entre comptes">
        <form onSubmit={saveTransfer} className="space-y-3">
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Compte source">
              <select className={inputClass} value={transferForm.fromAccountId} onChange={(event) => setTransferForm({ ...transferForm, fromAccountId: event.target.value })} required>
                <option value="">Sélectionner…</option>
                {(accounts.data ?? []).map((account) => (
                  <option key={account.id} value={account.id}>
                    {account.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Compte destinataire">
              <select className={inputClass} value={transferForm.toAccountId} onChange={(event) => setTransferForm({ ...transferForm, toAccountId: event.target.value })} required>
                <option value="">Sélectionner…</option>
                {(accounts.data ?? []).map((account) => (
                  <option key={account.id} value={account.id}>
                    {account.name}
                  </option>
                ))}
              </select>
            </Field>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Montant">
              <input className={inputClass} type="number" min="0.01" step="0.01" value={transferForm.amount} onChange={(event) => setTransferForm({ ...transferForm, amount: event.target.value })} required />
            </Field>
            <Field label="Date">
              <input className={inputClass} type="date" value={transferForm.entryDate} onChange={(event) => setTransferForm({ ...transferForm, entryDate: event.target.value })} />
            </Field>
          </div>
          <Field label="Libellé">
            <input className={inputClass} value={transferForm.label} onChange={(event) => setTransferForm({ ...transferForm, label: event.target.value })} required />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Transfert…" : "Effectuer le transfert"}
          </button>
          <p className="text-xs text-slate-400">Le transfert crée une sortie et une entrée liées : le solde total reste inchangé.</p>
        </form>
      </Modal>

      <Modal open={Boolean(statement)} onClose={() => setStatement(null)} title="Relevé de compte" wide>
        {statement ? (
          <div className="space-y-4">
            <div className="grid gap-3 text-sm sm:grid-cols-3">
              <p>
                <span className="block text-xs text-slate-500">Compte</span>
                {statement.accountName}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Période</span>
                {date(statement.from)} → {date(statement.to)}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Solde de clôture</span>
                <span className="font-semibold">{money(statement.closingBalance)}</span>
              </p>
            </div>
            <div className="grid gap-3 text-sm sm:grid-cols-4">
              <p>
                <span className="block text-xs text-slate-500">Solde initial</span>
                {money(statement.openingBalance)}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Recettes</span>
                {money(statement.receipts)}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Dépenses</span>
                {money(statement.expenses)}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Transferts nets</span>
                {money(Number(statement.transfersIn) - Number(statement.transfersOut))}
              </p>
            </div>
            <TableWrap>
              <table>
                <thead>
                  <tr>
                    <th className={thClass}>Date</th>
                    <th className={thClass}>Libellé</th>
                    <th className={thClass}>Sens</th>
                    <th className={thClass}>Montant</th>
                  </tr>
                </thead>
                <tbody>
                  {statement.entries.map((entry) => (
                    <tr key={entry.id}>
                      <td className={tdClass}>{date(entry.entryDate)}</td>
                      <td className={tdClass}>{entry.label}</td>
                      <td className={tdClass}>{label(entry.direction)}</td>
                      <td className={tdClass}>{money(entry.amount)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
          </div>
        ) : null}
      </Modal>
    </div>
  );
}
