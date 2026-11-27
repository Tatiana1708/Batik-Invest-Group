"use client";

import { useState } from "react";
import { api, downloadPdf, loadPermissions } from "@/lib/api";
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

type Party = { id: number; name: string; type: string };
type Project = { id: number; code: string; name: string };
type Account = { id: number; name: string; balance: number };
type Article = { id: number; code: string; name: string; salePrice: number; vatRate: number };

type Line = {
  id?: number;
  articleId?: number | null;
  articleCode?: string;
  designation: string;
  quantity: number;
  unitPrice: number;
  discountRate: number;
  vatRate: number;
  receivedQuantity?: number;
  netAmount?: number;
  taxAmount?: number;
  total?: number;
};

type Payment = {
  id: number;
  number: string;
  amount: number;
  method: string;
  reference?: string;
  paidAt: string;
  receiptNumber?: string;
};

type Document = {
  id: number;
  type: string;
  number?: string;
  partyId?: number;
  partyName?: string;
  status: string;
  issueDate: string;
  dueDate?: string;
  validUntil?: string;
  subtotal: number;
  discountAmount: number;
  taxTotal: number;
  total: number;
  paidAmount: number;
  balanceDue: number;
  notes?: string;
  cancelReason?: string;
  projectId?: number;
  projectCode?: string;
  lines: Line[];
  payments: Payment[];
};

type DraftLine = {
  articleId: string;
  designation: string;
  quantity: string;
  unitPrice: string;
  discountRate: string;
  vatRate: string;
};

const emptyLine: DraftLine = {
  articleId: "",
  designation: "",
  quantity: "1",
  unitPrice: "0",
  discountRate: "0",
  vatRate: "0",
};

export default function DocumentsPage() {
  const [type, setType] = useState("");
  const [status, setStatus] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [detail, setDetail] = useState<Document | null>(null);
  const [payOpen, setPayOpen] = useState(false);
  const [receiveOpen, setReceiveOpen] = useState(false);
  const [receiveQuantities, setReceiveQuantities] = useState<Record<number, string>>({});
  const [payForm, setPayForm] = useState({
    amount: "0",
    method: "ESPECES",
    accountId: "",
    reference: "",
    paidAt: today(),
  });
  const [createForm, setCreateForm] = useState({
    type: "DEVIS",
    partyId: "",
    projectId: "",
    issueDate: today(),
    dueDate: "",
    validUntil: "",
    discountRate: "0",
    notes: "",
    externalReference: "",
    stockImpact: true,
  });
  const [lines, setLines] = useState<DraftLine[]>([{ ...emptyLine }]);

  const query = new URLSearchParams();
  if (type) query.set("type", type);
  if (status) query.set("status", status);
  const documents = useApiData<Document[]>(`/api/documents${query.toString() ? `?${query}` : ""}`);
  const parties = useApiData<Party[]>("/api/parties");
  const projects = useApiData<Project[]>("/api/projects");
  const accounts = useApiData<Account[]>("/api/treasury/accounts");
  const articles = useApiData<Article[]>("/api/articles");
  const canWrite = loadPermissions().documents?.write;

  const clients = (parties.data ?? []).filter((party) => party.type === "CLIENT");
  const suppliers = (parties.data ?? []).filter((party) => party.type === "FOURNISSEUR");

  function openCreate() {
    setError(null);
    setCreateForm({
      type: "DEVIS",
      partyId: "",
      projectId: "",
      issueDate: today(),
      dueDate: "",
      validUntil: "",
      discountRate: "0",
      notes: "",
      externalReference: "",
      stockImpact: true,
    });
    setLines([{ ...emptyLine }]);
    setCreateOpen(true);
  }

  function updateLine(index: number, patch: Partial<DraftLine>) {
    setLines((current) => current.map((line, position) => (position === index ? { ...line, ...patch } : line)));
  }

  function applyArticle(index: number, articleId: string) {
    const article = (articles.data ?? []).find((item) => item.id === Number(articleId));
    if (!article) {
      updateLine(index, { articleId });
      return;
    }
    updateLine(index, {
      articleId,
      designation: `${article.code} — ${article.name}`,
      unitPrice: String(article.salePrice ?? 0),
      vatRate: String(article.vatRate ?? 0),
    });
  }

  async function createDocument(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/documents", {
        method: "POST",
        body: {
          type: createForm.type,
          partyId: createForm.partyId ? Number(createForm.partyId) : null,
          projectId: createForm.projectId ? Number(createForm.projectId) : null,
          issueDate: createForm.issueDate,
          dueDate: createForm.dueDate || null,
          validUntil: createForm.validUntil || null,
          discountRate: Number(createForm.discountRate || 0),
          notes: createForm.notes || null,
          externalReference: createForm.externalReference || null,
          stockImpact: createForm.stockImpact,
          lines: lines.map((line) => ({
            articleId: line.articleId ? Number(line.articleId) : null,
            designation: line.designation,
            quantity: Number(line.quantity),
            unitPrice: Number(line.unitPrice),
            discountRate: Number(line.discountRate || 0),
            vatRate: Number(line.vatRate || 0),
          })),
        },
      });
      setCreateOpen(false);
      await documents.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function action(id: number, path: string, body?: unknown) {
    setError(null);
    try {
      await api(`/api/documents/${id}/${path}`, { method: "POST", body });
      await documents.reload();
      if (detail?.id === id) {
        setDetail(await api<Document>(`/api/documents/${id}`));
      }
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function removeDraft(id: number) {
    if (!window.confirm("Supprimer ce brouillon ? Cette action n'est possible que pour un document non émis.")) return;
    setError(null);
    try {
      await api(`/api/documents/${id}`, { method: "DELETE" });
      await documents.reload();
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function openDetail(id: number) {
    setError(null);
    try {
      setDetail(await api<Document>(`/api/documents/${id}`));
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  function openPayment(document: Document) {
    setPayForm({
      amount: String(document.balanceDue ?? 0),
      method: "ESPECES",
      accountId: String((accounts.data ?? [])[0]?.id ?? ""),
      reference: "",
      paidAt: today(),
    });
    setDetail(document);
    setPayOpen(true);
  }

  async function submitPayment(event: React.FormEvent) {
    event.preventDefault();
    if (!detail) return;
    setSaving(true);
    setError(null);
    try {
      await api(`/api/documents/${detail.id}/payments`, {
        method: "POST",
        body: {
          amount: Number(payForm.amount),
          method: payForm.method,
          reference: payForm.reference || null,
          paidAt: payForm.paidAt,
          accountId: Number(payForm.accountId),
        },
      });
      setPayOpen(false);
      await documents.reload();
      setDetail(await api<Document>(`/api/documents/${detail.id}`));
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  function openReceive(document: Document) {
    setDetail(document);
    const quantities: Record<number, string> = {};
    for (const line of document.lines) {
      const remaining = Number(line.quantity) - Number(line.receivedQuantity ?? 0);
      if (line.id && remaining > 0) quantities[line.id] = String(remaining);
    }
    setReceiveQuantities(quantities);
    setReceiveOpen(true);
  }

  async function submitReceive(event: React.FormEvent) {
    event.preventDefault();
    if (!detail) return;
    setSaving(true);
    setError(null);
    try {
      await api(`/api/documents/${detail.id}/receive`, {
        method: "POST",
        body: {
          date: today(),
          lines: Object.entries(receiveQuantities)
            .filter(([, quantity]) => Number(quantity) > 0)
            .map(([lineId, quantity]) => ({ lineId: Number(lineId), quantity: Number(quantity) })),
        },
      });
      setReceiveOpen(false);
      await documents.reload();
      setDetail(await api<Document>(`/api/documents/${detail.id}`));
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  return (
    <div>
      <PageHeader
        title="Documents commerciaux"
        subtitle="Devis, factures, reçus et bons de commande. Numérotation à l'émission, annulation tracée."
        actions={
          canWrite ? (
            <button type="button" className={buttonClass} onClick={openCreate}>
              Nouveau document
            </button>
          ) : null
        }
      />
      <ErrorBanner message={error ?? documents.error} />

      <Card>
        <div className="mb-4 flex flex-wrap gap-2">
          <select className={`${inputClass} max-w-48`} value={type} onChange={(event) => setType(event.target.value)}>
            <option value="">Tous les types</option>
            <option value="DEVIS">Devis</option>
            <option value="FACTURE">Factures</option>
            <option value="RECU">Reçus</option>
            <option value="BON_COMMANDE">Bons de commande</option>
          </select>
          <select className={`${inputClass} max-w-48`} value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">Tous les statuts</option>
            {["DRAFT", "SENT", "ACCEPTED", "REFUSED", "EXPIRED", "CONVERTED", "ISSUED", "PARTIALLY_PAID", "PAID", "PARTIALLY_RECEIVED", "RECEIVED", "CANCELLED"].map((value) => (
              <option key={value} value={value}>
                {label(value)}
              </option>
            ))}
          </select>
          <button type="button" className={secondaryButtonClass} onClick={() => void documents.reload()}>
            Actualiser
          </button>
        </div>

        {documents.data && documents.data.length === 0 ? <Empty>Aucun document.</Empty> : null}

        {documents.data && documents.data.length > 0 ? (
          <TableWrap>
            <table>
              <thead>
                <tr>
                  <th className={thClass}>Numéro</th>
                  <th className={thClass}>Type</th>
                  <th className={thClass}>Tiers</th>
                  <th className={thClass}>Date</th>
                  <th className={thClass}>Statut</th>
                  <th className={thClass}>Total</th>
                  <th className={thClass}>Solde</th>
                  <th className={thClass} />
                </tr>
              </thead>
              <tbody>
                {documents.data.map((document) => (
                  <tr key={document.id}>
                    <td className={tdClass}>{document.number ?? <span className="text-slate-400">brouillon</span>}</td>
                    <td className={tdClass}>{label(document.type)}</td>
                    <td className={tdClass}>{document.partyName ?? "—"}</td>
                    <td className={tdClass}>{date(document.issueDate)}</td>
                    <td className={tdClass}>
                      <StatusBadge status={document.status} />
                    </td>
                    <td className={tdClass}>{money(document.total)}</td>
                    <td className={tdClass}>{money(document.balanceDue)}</td>
                    <td className={tdClass}>
                      <div className="flex flex-wrap gap-2">
                        <button type="button" className={secondaryButtonClass} onClick={() => void openDetail(document.id)}>
                          Détail
                        </button>
                        <button
                          type="button"
                          className={secondaryButtonClass}
                          onClick={() => downloadPdf(`/api/documents/${document.id}/pdf`, `${document.number ?? "document"}.pdf`)}
                        >
                          PDF
                        </button>
                        {canWrite && document.status === "DRAFT" ? (
                          <button type="button" className={buttonClass} onClick={() => void action(document.id, "send")}>
                            Émettre
                          </button>
                        ) : null}
                        {canWrite && document.type === "DEVIS" && document.status === "SENT" ? (
                          <>
                            <button type="button" className={buttonClass} onClick={() => void action(document.id, "accept")}>
                              Accepter
                            </button>
                            <button type="button" className={secondaryButtonClass} onClick={() => void action(document.id, "convert")}>
                              Convertir en facture
                            </button>
                          </>
                        ) : null}
                        {canWrite && document.type === "FACTURE" && ["ISSUED", "PARTIALLY_PAID"].includes(document.status) ? (
                          <button type="button" className={buttonClass} onClick={() => openPayment(document)}>
                            Encaisser
                          </button>
                        ) : null}
                        {canWrite && document.type === "BON_COMMANDE" && ["SENT", "PARTIALLY_RECEIVED"].includes(document.status) ? (
                          <button type="button" className={buttonClass} onClick={() => openReceive(document)}>
                            Réceptionner
                          </button>
                        ) : null}
                        {canWrite && document.status === "DRAFT" ? (
                          <button type="button" className={dangerButtonClass} onClick={() => void removeDraft(document.id)}>
                            Supprimer
                          </button>
                        ) : null}
                        {canWrite && document.status !== "CANCELLED" && document.status !== "DRAFT" ? (
                          <button
                            type="button"
                            className={dangerButtonClass}
                            onClick={() => {
                              const reason = window.prompt("Motif d'annulation (tracé dans le journal)");
                              if (reason) void action(document.id, "cancel", { reason });
                            }}
                          >
                            Annuler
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

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Nouveau document" wide>
        <form onSubmit={createDocument} className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Type">
              <select className={inputClass} value={createForm.type} onChange={(event) => setCreateForm({ ...createForm, type: event.target.value })}>
                <option value="DEVIS">Devis</option>
                <option value="FACTURE">Facture</option>
                <option value="BON_COMMANDE">Bon de commande</option>
              </select>
            </Field>
            <Field label={createForm.type === "BON_COMMANDE" ? "Fournisseur" : "Client"}>
              <select className={inputClass} value={createForm.partyId} onChange={(event) => setCreateForm({ ...createForm, partyId: event.target.value })} required>
                <option value="">Sélectionner…</option>
                {(createForm.type === "BON_COMMANDE" ? suppliers : clients).map((party) => (
                  <option key={party.id} value={party.id}>
                    {party.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Chantier (optionnel)">
              <select className={inputClass} value={createForm.projectId} onChange={(event) => setCreateForm({ ...createForm, projectId: event.target.value })}>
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
            <Field label="Date">
              <input className={inputClass} type="date" value={createForm.issueDate} onChange={(event) => setCreateForm({ ...createForm, issueDate: event.target.value })} />
            </Field>
            <Field label={createForm.type === "DEVIS" ? "Validité" : "Échéance"}>
              <input
                className={inputClass}
                type="date"
                value={createForm.type === "DEVIS" ? createForm.validUntil : createForm.dueDate}
                onChange={(event) =>
                  setCreateForm(
                    createForm.type === "DEVIS"
                      ? { ...createForm, validUntil: event.target.value }
                      : { ...createForm, dueDate: event.target.value },
                  )
                }
              />
            </Field>
            <Field label="Remise globale %">
              <input className={inputClass} type="number" min="0" max="100" step="0.01" value={createForm.discountRate} onChange={(event) => setCreateForm({ ...createForm, discountRate: event.target.value })} />
            </Field>
          </div>

          <div className="rounded-lg border border-slate-200 p-3">
            <div className="mb-2 flex items-center justify-between">
              <p className="text-sm font-medium text-slate-700">Lignes</p>
              <button type="button" className={secondaryButtonClass} onClick={() => setLines([...lines, { ...emptyLine }])}>
                Ajouter une ligne
              </button>
            </div>
            <div className="space-y-2">
              {lines.map((line, index) => (
                <div key={index} className="grid gap-2 md:grid-cols-[1.6fr_1.6fr_0.6fr_0.8fr_0.6fr_0.6fr_auto]">
                  <select className={inputClass} value={line.articleId} onChange={(event) => applyArticle(index, event.target.value)}>
                    <option value="">Article libre</option>
                    {(articles.data ?? []).map((article) => (
                      <option key={article.id} value={article.id}>
                        {article.code} — {article.name}
                      </option>
                    ))}
                  </select>
                  <input className={inputClass} placeholder="Désignation" value={line.designation} onChange={(event) => updateLine(index, { designation: event.target.value })} required />
                  <input className={inputClass} type="number" min="0.001" step="0.001" value={line.quantity} onChange={(event) => updateLine(index, { quantity: event.target.value })} required />
                  <input className={inputClass} type="number" min="0" value={line.unitPrice} onChange={(event) => updateLine(index, { unitPrice: event.target.value })} required />
                  <input className={inputClass} type="number" min="0" max="100" step="0.01" value={line.discountRate} onChange={(event) => updateLine(index, { discountRate: event.target.value })} placeholder="Rem. %" />
                  <input className={inputClass} type="number" min="0" max="100" step="0.01" value={line.vatRate} onChange={(event) => updateLine(index, { vatRate: event.target.value })} placeholder="TVA %" />
                  <button
                    type="button"
                    className={dangerButtonClass}
                    onClick={() => setLines(lines.length === 1 ? [{ ...emptyLine }] : lines.filter((_, position) => position !== index))}
                  >
                    ×
                  </button>
                </div>
              ))}
            </div>
            <p className="mt-2 text-xs text-slate-400">
              Colonnes : article, désignation, quantité, prix unitaire, remise ligne %, TVA %. La TVA reste à valider par le comptable.
            </p>
          </div>

          {createForm.type === "FACTURE" ? (
            <label className="flex items-center gap-2 text-sm text-slate-600">
              <input type="checkbox" checked={createForm.stockImpact} onChange={(event) => setCreateForm({ ...createForm, stockImpact: event.target.checked })} />
              Décrémenter le stock à l&apos;émission (vente comptoir)
            </label>
          ) : null}

          <Field label="Notes">
            <textarea className={inputClass} rows={2} value={createForm.notes} onChange={(event) => setCreateForm({ ...createForm, notes: event.target.value })} />
          </Field>

          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Création…" : "Créer le brouillon"}
          </button>
        </form>
      </Modal>

      <Modal open={Boolean(detail)} onClose={() => setDetail(null)} title={detail ? `${label(detail.type)} ${detail.number ?? "brouillon"}` : ""} wide>
        {detail ? (
          <div className="space-y-4">
            <div className="grid gap-3 text-sm sm:grid-cols-3">
              <p>
                <span className="block text-xs text-slate-500">Tiers</span>
                {detail.partyName ?? "—"}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Date</span>
                {date(detail.issueDate)}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Statut</span>
                <StatusBadge status={detail.status} />
              </p>
            </div>
            <TableWrap>
              <table>
                <thead>
                  <tr>
                    <th className={thClass}>Désignation</th>
                    <th className={thClass}>Qté</th>
                    <th className={thClass}>P.U.</th>
                    <th className={thClass}>Remise</th>
                    <th className={thClass}>TVA</th>
                    <th className={thClass}>Net</th>
                  </tr>
                </thead>
                <tbody>
                  {detail.lines.map((line, index) => (
                    <tr key={line.id ?? index}>
                      <td className={tdClass}>{line.designation}</td>
                      <td className={tdClass}>{number(line.quantity, 2)}</td>
                      <td className={tdClass}>{money(line.unitPrice)}</td>
                      <td className={tdClass}>{number(line.discountRate, 2)} %</td>
                      <td className={tdClass}>{number(line.vatRate, 2)} %</td>
                      <td className={tdClass}>{money(line.netAmount ?? line.total ?? 0)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
            <div className="ml-auto max-w-xs space-y-1 text-sm">
              <p className="flex justify-between">
                <span className="text-slate-500">Sous-total</span>
                <span>{money(detail.subtotal)}</span>
              </p>
              <p className="flex justify-between">
                <span className="text-slate-500">Remise</span>
                <span>{money(detail.discountAmount)}</span>
              </p>
              <p className="flex justify-between">
                <span className="text-slate-500">TVA</span>
                <span>{money(detail.taxTotal)}</span>
              </p>
              <p className="flex justify-between border-t border-slate-200 pt-1 font-semibold">
                <span>Total</span>
                <span>{money(detail.total)}</span>
              </p>
              <p className="flex justify-between">
                <span className="text-slate-500">Réglé</span>
                <span>{money(detail.paidAmount)}</span>
              </p>
              <p className="flex justify-between">
                <span className="text-slate-500">Solde</span>
                <span>{money(detail.balanceDue)}</span>
              </p>
            </div>
            {detail.payments.length > 0 ? (
              <div>
                <p className="mb-1 text-sm font-medium text-slate-700">Règlements</p>
                <ul className="space-y-1 text-sm text-slate-600">
                  {detail.payments.map((payment) => (
                    <li key={payment.id}>
                      {payment.number} · {money(payment.amount)} · {label(payment.method)} · {date(payment.paidAt)}
                    </li>
                  ))}
                </ul>
              </div>
            ) : null}
            {detail.cancelReason ? <p className="text-sm text-rose-700">Motif d&apos;annulation : {detail.cancelReason}</p> : null}
            <div className="flex flex-wrap gap-2">
              <button type="button" className={secondaryButtonClass} onClick={() => downloadPdf(`/api/documents/${detail.id}/pdf`, `${detail.number ?? "document"}.pdf`)}>
                Exporter en PDF
              </button>
              {canWrite && detail.type === "FACTURE" && ["ISSUED", "PARTIALLY_PAID"].includes(detail.status) ? (
                <button type="button" className={buttonClass} onClick={() => openPayment(detail)}>
                  Encaisser
                </button>
              ) : null}
              {canWrite && detail.type === "BON_COMMANDE" && ["SENT", "PARTIALLY_RECEIVED"].includes(detail.status) ? (
                <button type="button" className={buttonClass} onClick={() => openReceive(detail)}>
                  Réceptionner
                </button>
              ) : null}
            </div>
          </div>
        ) : null}
      </Modal>

      <Modal open={payOpen} onClose={() => setPayOpen(false)} title="Encaisser la facture">
        <form onSubmit={submitPayment} className="space-y-3">
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Montant">
              <input className={inputClass} type="number" min="0.01" step="0.01" value={payForm.amount} onChange={(event) => setPayForm({ ...payForm, amount: event.target.value })} required />
            </Field>
            <Field label="Moyen">
              <select className={inputClass} value={payForm.method} onChange={(event) => setPayForm({ ...payForm, method: event.target.value })}>
                <option value="ESPECES">Espèces</option>
                <option value="MOBILE_MONEY">Mobile Money</option>
                <option value="VIREMENT">Virement</option>
                <option value="CHEQUE">Chèque</option>
                <option value="AUTRE">Autre</option>
              </select>
            </Field>
          </div>
          <Field label="Compte encaissé">
            <select className={inputClass} value={payForm.accountId} onChange={(event) => setPayForm({ ...payForm, accountId: event.target.value })} required>
              <option value="">Sélectionner…</option>
              {(accounts.data ?? []).map((account) => (
                <option key={account.id} value={account.id}>
                  {account.name} — solde {money(account.balance)}
                </option>
              ))}
            </select>
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Date">
              <input className={inputClass} type="date" value={payForm.paidAt} onChange={(event) => setPayForm({ ...payForm, paidAt: event.target.value })} />
            </Field>
            <Field label="Référence">
              <input className={inputClass} value={payForm.reference} onChange={(event) => setPayForm({ ...payForm, reference: event.target.value })} />
            </Field>
          </div>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Encaissement…" : "Enregistrer le règlement"}
          </button>
          <p className="text-xs text-slate-400">Un règlement crée un reçu numéroté et une écriture de trésorerie, une seule fois.</p>
        </form>
      </Modal>

      <Modal open={receiveOpen} onClose={() => setReceiveOpen(false)} title="Réceptionner le bon de commande">
        <form onSubmit={submitReceive} className="space-y-3">
          {detail?.lines.map((line) => {
            const remaining = Number(line.quantity) - Number(line.receivedQuantity ?? 0);
            if (!line.id || remaining <= 0) return null;
            return (
              <Field key={line.id} label={`${line.designation} (reste ${number(remaining, 2)})`}>
                <input
                  className={inputClass}
                  type="number"
                  min="0"
                  max={remaining}
                  step="0.001"
                  value={receiveQuantities[line.id] ?? "0"}
                  onChange={(event) => setReceiveQuantities({ ...receiveQuantities, [line.id as number]: event.target.value })}
                />
              </Field>
            );
          })}
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Réception…" : "Valider la réception"}
          </button>
          <p className="text-xs text-slate-400">La réception crée une entrée de stock unique par ligne et par opération.</p>
        </form>
      </Modal>
    </div>
  );
}
