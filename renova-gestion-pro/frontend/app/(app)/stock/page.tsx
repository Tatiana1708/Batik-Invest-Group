"use client";

import { useState } from "react";
import { api, loadPermissions } from "@/lib/api";
import { useApiData } from "@/lib/hooks";
import { dateTime, label, money, number, today } from "@/lib/format";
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

type Article = {
  id: number;
  code: string;
  name: string;
  category?: string;
  unit: string;
  purchasePrice: number;
  salePrice: number;
  vatRate: number;
  minStock: number;
  active: boolean;
  stock: number;
  lowStock: boolean;
};

type Level = { article: Article; quantity: number; threshold: number; low: boolean };

type Movement = {
  id: number;
  articleCode: string;
  articleName: string;
  type: string;
  quantity: number;
  unitCost: number;
  reason?: string;
  reference?: string;
  movementDate: string;
  createdAt: string;
};

const emptyArticle = {
  code: "",
  name: "",
  description: "",
  category: "",
  unit: "UN",
  purchasePrice: "0",
  salePrice: "0",
  vatRate: "0",
  minStock: "0",
  active: true,
};

export default function StockPage() {
  const [tab, setTab] = useState<"niveaux" | "articles" | "mouvements">("niveaux");
  const [error, setError] = useState<string | null>(null);
  const [articleOpen, setArticleOpen] = useState(false);
  const [articleForm, setArticleForm] = useState(emptyArticle);
  const [movementOpen, setMovementOpen] = useState(false);
  const [movementForm, setMovementForm] = useState({
    articleId: "",
    type: "ENTREE",
    quantity: "1",
    unitCost: "0",
    reason: "",
    reference: "",
    movementDate: today(),
  });
  const [inventoryOpen, setInventoryOpen] = useState(false);
  const [inventoryForm, setInventoryForm] = useState({ articleId: "", countedQuantity: "0", reason: "Inventaire physique" });
  const [saving, setSaving] = useState(false);

  const levels = useApiData<Level[]>("/api/stock/levels");
  const articles = useApiData<Article[]>("/api/articles");
  const movements = useApiData<Movement[]>("/api/stock/movements");
  const canWrite = loadPermissions().stock?.write;

  async function saveArticle(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/articles", {
        method: "POST",
        body: {
          ...articleForm,
          code: articleForm.code || null,
          purchasePrice: Number(articleForm.purchasePrice || 0),
          salePrice: Number(articleForm.salePrice || 0),
          vatRate: Number(articleForm.vatRate || 0),
          minStock: Number(articleForm.minStock || 0),
        },
      });
      setArticleOpen(false);
      setArticleForm(emptyArticle);
      await Promise.all([levels.reload(), articles.reload()]);
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function saveMovement(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/stock/movements", {
        method: "POST",
        body: {
          articleId: Number(movementForm.articleId),
          type: movementForm.type,
          quantity: Number(movementForm.quantity),
          unitCost: Number(movementForm.unitCost || 0),
          reason: movementForm.reason,
          reference: movementForm.reference,
          movementDate: movementForm.movementDate,
        },
      });
      setMovementOpen(false);
      await Promise.all([levels.reload(), articles.reload(), movements.reload()]);
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function saveInventory(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/stock/inventory", {
        method: "POST",
        body: {
          articleId: Number(inventoryForm.articleId),
          countedQuantity: Number(inventoryForm.countedQuantity),
          reason: inventoryForm.reason,
        },
      });
      setInventoryOpen(false);
      await Promise.all([levels.reload(), articles.reload(), movements.reload()]);
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  const alerts = (levels.data ?? []).filter((level) => level.low);

  return (
    <div>
      <PageHeader
        title="Stock & showroom"
        subtitle="Le solde est la somme des mouvements : entrées, sorties et ajustements signés."
        actions={
          canWrite ? (
            <>
              <button type="button" className={buttonClass} onClick={() => setMovementOpen(true)}>
                Mouvement de stock
              </button>
              <button type="button" className={secondaryButtonClass} onClick={() => setInventoryOpen(true)}>
                Inventaire
              </button>
              <button type="button" className={secondaryButtonClass} onClick={() => setArticleOpen(true)}>
                Nouvel article
              </button>
            </>
          ) : null
        }
      />
      <ErrorBanner message={error ?? levels.error ?? articles.error ?? movements.error} />

      {alerts.length > 0 ? (
        <p className="mb-4 rounded-md border border-amber-200 bg-amber-50 px-3 py-2 text-sm text-amber-800">
          {alerts.length} article(s) sous le seuil minimum : {alerts.map((level) => level.article.code).join(", ")}
        </p>
      ) : null}

      <div className="mb-4 flex gap-2">
        {(["niveaux", "articles", "mouvements"] as const).map((value) => (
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

      {tab === "niveaux" ? (
        <Card>
          {levels.data && levels.data.length === 0 ? <Empty>Aucun article.</Empty> : null}
          {levels.data && levels.data.length > 0 ? (
            <TableWrap>
              <table>
                <thead>
                  <tr>
                    <th className={thClass}>Article</th>
                    <th className={thClass}>Catégorie</th>
                    <th className={thClass}>Stock</th>
                    <th className={thClass}>Seuil</th>
                    <th className={thClass}>Valeur d&apos;achat</th>
                    <th className={thClass}>Alerte</th>
                  </tr>
                </thead>
                <tbody>
                  {levels.data.map((level) => (
                    <tr key={level.article.id}>
                      <td className={tdClass}>
                        <span className="font-medium">{level.article.code}</span> — {level.article.name}
                      </td>
                      <td className={tdClass}>{level.article.category ?? "—"}</td>
                      <td className={tdClass}>
                        {number(level.quantity, 2)} {level.article.unit}
                      </td>
                      <td className={tdClass}>{number(level.threshold, 2)}</td>
                      <td className={tdClass}>{money(level.quantity * level.article.purchasePrice)}</td>
                      <td className={tdClass}>{level.low ? <StatusBadge status="INACTIF" /> : null}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
          ) : null}
        </Card>
      ) : null}

      {tab === "articles" ? (
        <Card>
          <TableWrap>
            <table>
              <thead>
                <tr>
                  <th className={thClass}>Code</th>
                  <th className={thClass}>Désignation</th>
                  <th className={thClass}>Unité</th>
                  <th className={thClass}>Achat</th>
                  <th className={thClass}>Vente</th>
                  <th className={thClass}>TVA</th>
                  <th className={thClass}>Stock</th>
                </tr>
              </thead>
              <tbody>
                {(articles.data ?? []).map((article) => (
                  <tr key={article.id}>
                    <td className={tdClass}>{article.code}</td>
                    <td className={tdClass}>{article.name}</td>
                    <td className={tdClass}>{article.unit}</td>
                    <td className={tdClass}>{money(article.purchasePrice)}</td>
                    <td className={tdClass}>{money(article.salePrice)}</td>
                    <td className={tdClass}>{number(article.vatRate, 2)} %</td>
                    <td className={tdClass}>{number(article.stock, 2)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </TableWrap>
        </Card>
      ) : null}

      {tab === "mouvements" ? (
        <Card>
          <TableWrap>
            <table>
              <thead>
                <tr>
                  <th className={thClass}>Date</th>
                  <th className={thClass}>Article</th>
                  <th className={thClass}>Type</th>
                  <th className={thClass}>Quantité</th>
                  <th className={thClass}>Coût unitaire</th>
                  <th className={thClass}>Motif</th>
                  <th className={thClass}>Référence</th>
                </tr>
              </thead>
              <tbody>
                {(movements.data ?? []).map((movement) => (
                  <tr key={movement.id}>
                    <td className={tdClass}>{dateTime(movement.createdAt)}</td>
                    <td className={tdClass}>{movement.articleCode} — {movement.articleName}</td>
                    <td className={tdClass}>
                      <StatusBadge status={movement.type} />
                    </td>
                    <td className={tdClass}>{number(movement.quantity, 2)}</td>
                    <td className={tdClass}>{money(movement.unitCost)}</td>
                    <td className={tdClass}>{movement.reason ?? "—"}</td>
                    <td className={tdClass}>{movement.reference ?? "—"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </TableWrap>
        </Card>
      ) : null}

      <Modal open={articleOpen} onClose={() => setArticleOpen(false)} title="Nouvel article">
        <form onSubmit={saveArticle} className="space-y-3">
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Code (optionnel)">
              <input className={inputClass} value={articleForm.code} onChange={(event) => setArticleForm({ ...articleForm, code: event.target.value })} />
            </Field>
            <Field label="Unité">
              <input className={inputClass} value={articleForm.unit} onChange={(event) => setArticleForm({ ...articleForm, unit: event.target.value })} />
            </Field>
          </div>
          <Field label="Désignation">
            <input className={inputClass} value={articleForm.name} onChange={(event) => setArticleForm({ ...articleForm, name: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Catégorie">
              <input className={inputClass} value={articleForm.category} onChange={(event) => setArticleForm({ ...articleForm, category: event.target.value })} />
            </Field>
            <Field label="Prix d'achat">
              <input className={inputClass} type="number" min="0" value={articleForm.purchasePrice} onChange={(event) => setArticleForm({ ...articleForm, purchasePrice: event.target.value })} />
            </Field>
          </div>
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Prix de vente">
              <input className={inputClass} type="number" min="0" value={articleForm.salePrice} onChange={(event) => setArticleForm({ ...articleForm, salePrice: event.target.value })} />
            </Field>
            <Field label="TVA %">
              <input className={inputClass} type="number" min="0" step="0.01" value={articleForm.vatRate} onChange={(event) => setArticleForm({ ...articleForm, vatRate: event.target.value })} />
            </Field>
            <Field label="Stock mini">
              <input className={inputClass} type="number" min="0" value={articleForm.minStock} onChange={(event) => setArticleForm({ ...articleForm, minStock: event.target.value })} />
            </Field>
          </div>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Créer l'article"}
          </button>
        </form>
      </Modal>

      <Modal open={movementOpen} onClose={() => setMovementOpen(false)} title="Mouvement de stock">
        <form onSubmit={saveMovement} className="space-y-3">
          <Field label="Article">
            <select
              className={inputClass}
              value={movementForm.articleId}
              onChange={(event) => setMovementForm({ ...movementForm, articleId: event.target.value })}
              required
            >
              <option value="">Sélectionner…</option>
              {(articles.data ?? []).map((article) => (
                <option key={article.id} value={article.id}>
                  {article.code} — {article.name}
                </option>
              ))}
            </select>
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Type">
              <select className={inputClass} value={movementForm.type} onChange={(event) => setMovementForm({ ...movementForm, type: event.target.value })}>
                <option value="ENTREE">Entrée</option>
                <option value="SORTIE">Sortie</option>
                <option value="AJUSTEMENT">Ajustement</option>
              </select>
            </Field>
            <Field label="Quantité">
              <input className={inputClass} type="number" min="0.001" step="0.001" value={movementForm.quantity} onChange={(event) => setMovementForm({ ...movementForm, quantity: event.target.value })} required />
            </Field>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Coût unitaire">
              <input className={inputClass} type="number" min="0" value={movementForm.unitCost} onChange={(event) => setMovementForm({ ...movementForm, unitCost: event.target.value })} />
            </Field>
            <Field label="Date">
              <input className={inputClass} type="date" value={movementForm.movementDate} onChange={(event) => setMovementForm({ ...movementForm, movementDate: event.target.value })} />
            </Field>
          </div>
          <Field label="Motif">
            <input className={inputClass} value={movementForm.reason} onChange={(event) => setMovementForm({ ...movementForm, reason: event.target.value })} placeholder={movementForm.type === "SORTIE" ? "Obligatoire pour une sortie" : "Achat, retour, casse…"} />
          </Field>
          <Field label="Référence">
            <input className={inputClass} value={movementForm.reference} onChange={(event) => setMovementForm({ ...movementForm, reference: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Enregistrer le mouvement"}
          </button>
        </form>
      </Modal>

      <Modal open={inventoryOpen} onClose={() => setInventoryOpen(false)} title="Inventaire physique">
        <form onSubmit={saveInventory} className="space-y-3">
          <Field label="Article">
            <select className={inputClass} value={inventoryForm.articleId} onChange={(event) => setInventoryForm({ ...inventoryForm, articleId: event.target.value })} required>
              <option value="">Sélectionner…</option>
              {(articles.data ?? []).map((article) => (
                <option key={article.id} value={article.id}>
                  {article.code} — {article.name} (théorique {number(article.stock, 2)})
                </option>
              ))}
            </select>
          </Field>
          <Field label="Quantité comptée">
            <input className={inputClass} type="number" min="0" step="0.001" value={inventoryForm.countedQuantity} onChange={(event) => setInventoryForm({ ...inventoryForm, countedQuantity: event.target.value })} required />
          </Field>
          <Field label="Motif">
            <input className={inputClass} value={inventoryForm.reason} onChange={(event) => setInventoryForm({ ...inventoryForm, reason: event.target.value })} required />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Enregistrement…" : "Valider l'inventaire"}
          </button>
          <p className="text-xs text-slate-400">L&apos;écart est enregistré comme ajustement signé, jamais comme correction silencieuse.</p>
        </form>
      </Modal>
    </div>
  );
}
