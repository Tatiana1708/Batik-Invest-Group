"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { API_BASE, ApiError, api, formatDate, formatMoney, label } from "@/lib/api";
import { getToken } from "@/lib/auth";
import type { RequestDetail, RequestStatus, UserDto } from "@/lib/types";
import { ErrorBanner, PageHeader, Spinner, SuccessBanner } from "@/components/admin/ui";
import { StatusBadge } from "@/components/StatusBadge";

export default function AdminRequestDetailPage() {
  const params = useParams<{ id: string }>();
  const id = params.id;
  const [detail, setDetail] = useState<RequestDetail | null>(null);
  const [users, setUsers] = useState<UserDto[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [nextStatus, setNextStatus] = useState<string>("");
  const [statusNote, setStatusNote] = useState("");
  const [noteBody, setNoteBody] = useState("");
  const [noteInternal, setNoteInternal] = useState(true);
  const [assignee, setAssignee] = useState<string>("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const data = await api<RequestDetail>(`/api/admin/requests/${id}`, { token: getToken() });
      setDetail(data);
      setAssignee(data.assignedToId ? String(data.assignedToId) : "");
      setNextStatus(data.allowedNextStatuses[0] ?? "");
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Détail indisponible.");
    }
  }, [id]);

  useEffect(() => {
    void load();
    api<UserDto[]>("/api/admin/users", { token: getToken() })
      .then(setUsers)
      .catch(() => setUsers([]));
  }, [load]);

  async function changeStatus() {
    if (!nextStatus) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await api<RequestDetail>(`/api/admin/requests/${id}/status`, {
        method: "PATCH",
        token: getToken(),
        body: JSON.stringify({ status: nextStatus as RequestStatus, note: statusNote || undefined }),
      });
      setDetail(updated);
      setStatusNote("");
      setNotice("Statut mis à jour.");
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Mise à jour impossible.");
    } finally {
      setBusy(false);
    }
  }

  async function assign() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await api<RequestDetail>(`/api/admin/requests/${id}/assign`, {
        method: "PATCH",
        token: getToken(),
        body: JSON.stringify({ userId: assignee ? Number(assignee) : null }),
      });
      setDetail(updated);
      setNotice("Affectation enregistrée.");
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Affectation impossible.");
    } finally {
      setBusy(false);
    }
  }

  async function addNote() {
    if (!noteBody.trim()) return;
    setBusy(true);
    setError(null);
    try {
      await api(`/api/admin/requests/${id}/notes`, {
        method: "POST",
        token: getToken(),
        body: JSON.stringify({ body: noteBody, internal: noteInternal }),
      });
      setNoteBody("");
      await load();
      setNotice("Note ajoutée.");
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Ajout impossible.");
    } finally {
      setBusy(false);
    }
  }

  async function download(attachmentId: number, fileName: string) {
    try {
      const response = await fetch(`${API_BASE}/api/admin/requests/${id}/attachments/${attachmentId}`, {
        headers: { Authorization: `Bearer ${getToken() ?? ""}` },
      });
      if (!response.ok) throw new Error("Téléchargement impossible.");
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = fileName;
      link.click();
      URL.revokeObjectURL(url);
    } catch {
      setError("Téléchargement impossible.");
    }
  }

  if (!detail) {
    return error ? <ErrorBanner message={error} /> : <Spinner label="Chargement de la demande..." />;
  }

  const info = [
    { label: "Type", value: label(detail.type) },
    { label: "Canal", value: detail.channel },
    { label: "Téléphone", value: detail.phone },
    { label: "Email", value: detail.email ?? "—" },
    { label: "Contact préféré", value: label(detail.contactPreference) },
    { label: "Ville", value: detail.city ?? "—" },
    { label: "Quartier", value: detail.district ?? "—" },
    { label: "Repère", value: detail.landmark ?? "—" },
  ];

  return (
    <div className="space-y-6">
      <Link href="/admin/demandes" className="text-xs text-steel-400 hover:text-gold-300">
        ← Retour aux demandes
      </Link>

      <PageHeader title={detail.reference} subtitle={`${label(detail.type)} · déposée le ${formatDate(detail.createdAt)}`}>
        <StatusBadge value={detail.priority} />
        <StatusBadge value={detail.status} />
      </PageHeader>

      {error && <ErrorBanner message={error} />}
      {notice && <SuccessBanner message={notice} />}

      <div className="grid gap-6 xl:grid-cols-[1.5fr_1fr]">
        <div className="space-y-6">
          <section className="card p-6">
            <h2 className="text-lg font-bold text-steel-50">Client</h2>
            <div className="mt-4 grid gap-4 sm:grid-cols-2">
              <div>
                <p className="label">Nom</p>
                <p className="text-sm text-steel-100">{detail.fullName}</p>
              </div>
              {info.slice(2).map((item) => (
                <div key={item.label}>
                  <p className="label">{item.label}</p>
                  <p className="text-sm text-steel-100">{item.value}</p>
                </div>
              ))}
            </div>
          </section>

          <section className="card p-6">
            <h2 className="text-lg font-bold text-steel-50">Demande</h2>
            <div className="mt-4 grid gap-4 sm:grid-cols-2">
              <div>
                <p className="label">Sujet</p>
                <p className="text-sm text-steel-100">
                  {detail.snapshotLabel ?? detail.serviceTitle ?? detail.vehicleLabel ?? "—"}
                </p>
              </div>
              <div>
                <p className="label">Source</p>
                <p className="text-sm text-steel-100">{detail.sourcePage ?? "—"}</p>
              </div>
              {(detail.desiredStart || detail.desiredEnd) && (
                <div className="sm:col-span-2">
                  <p className="label">Période souhaitée</p>
                  <p className="text-sm text-steel-100">
                    {formatDate(detail.desiredStart)} → {formatDate(detail.desiredEnd)}
                  </p>
                  {detail.withDriver !== undefined && detail.withDriver !== null && (
                    <p className="text-xs text-steel-400">
                      Chauffeur : {detail.withDriver ? "souhaité" : "non"}
                    </p>
                  )}
                </div>
              )}
              {detail.message && (
                <div className="sm:col-span-2">
                  <p className="label">Message du client</p>
                  <p className="whitespace-pre-line rounded-lg border border-white/8 bg-white/4 p-4 text-sm leading-relaxed text-steel-200">
                    {detail.message}
                  </p>
                </div>
              )}
            </div>
          </section>

          {(detail.snapshotLabel || detail.snapshotPriceAmount !== undefined) && (
            <section className="card border-gold-500/25 p-6">
              <h2 className="text-lg font-bold text-steel-50">Instantané de l&apos;offre</h2>
              <p className="mt-1 text-xs text-steel-400">
                Prix et conditions figés au moment de la demande. Toute évolution ultérieure doit être
                communiquée explicitement au client.
              </p>
              <div className="mt-4 grid gap-4 sm:grid-cols-2">
                <div>
                  <p className="label">Offre présentée</p>
                  <p className="text-sm text-steel-100">{detail.snapshotLabel ?? "—"}</p>
                </div>
                <div>
                  <p className="label">Montant</p>
                  <p className="text-sm text-steel-100">
                    {detail.snapshotPriceAmount !== undefined
                      ? formatMoney(detail.snapshotPriceAmount, detail.snapshotCurrency ?? "XAF")
                      : "Sur demande"}
                  </p>
                </div>
                {detail.snapshotConditions && (
                  <div className="sm:col-span-2">
                    <p className="label">Conditions</p>
                    <p className="text-sm text-steel-300">{detail.snapshotConditions}</p>
                  </div>
                )}
              </div>
            </section>
          )}

          <section className="card p-6">
            <h2 className="text-lg font-bold text-steel-50">Historique</h2>
            <ol className="mt-4 space-y-4">
              {detail.history.map((entry, index) => (
                <li key={`${entry.createdAt}-${index}`} className="flex gap-4">
                  <span className={`mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full ${index === 0 ? "bg-gold-400" : "bg-white/25"}`} />
                  <div>
                    <p className="text-sm text-steel-100">
                      {entry.fromStatus ? `${label(entry.fromStatus)} → ` : ""}
                      <span className="font-semibold">{label(entry.toStatus)}</span>
                    </p>
                    <p className="text-xs text-steel-400">
                      {formatDate(entry.createdAt)} · {entry.changedBy}
                    </p>
                    {entry.note && <p className="mt-1 text-sm text-steel-300">{entry.note}</p>}
                  </div>
                </li>
              ))}
            </ol>
          </section>

          <section className="card p-6">
            <h2 className="text-lg font-bold text-steel-50">Notes internes &amp; messages</h2>
            <p className="mt-1 text-xs text-steel-400">
              Les notes internes ne sont jamais publiées. Les messages marqués « client » peuvent être
              repris dans la communication.
            </p>

            <div className="mt-4 space-y-3">
              {detail.notes.map((note) => (
                <div key={note.id} className="rounded-lg border border-white/8 bg-white/4 p-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <p className="text-sm font-semibold text-steel-100">{note.authorName}</p>
                    <span className={`badge ${note.internal ? "" : "badge-blue"}`}>
                      {note.internal ? "Interne" : "Client"}
                    </span>
                  </div>
                  <p className="mt-2 whitespace-pre-line text-sm text-steel-300">{note.body}</p>
                  <p className="mt-1 text-[0.68rem] text-steel-400">{formatDate(note.createdAt)}</p>
                </div>
              ))}
              {detail.notes.length === 0 && <p className="text-sm text-steel-400">Aucune note.</p>}
            </div>

            <div className="mt-5 space-y-3">
              <textarea
                className="input"
                placeholder="Ajouter une note ou un compte rendu d'appel..."
                value={noteBody}
                onChange={(event) => setNoteBody(event.target.value)}
              />
              <div className="flex flex-wrap items-center justify-between gap-3">
                <label className="flex items-center gap-2 text-xs text-steel-300">
                  <input
                    type="checkbox"
                    checked={noteInternal}
                    onChange={(event) => setNoteInternal(event.target.checked)}
                    className="h-4 w-4 accent-[#e3a13c]"
                  />
                  Note interne (non visible par le client)
                </label>
                <button type="button" onClick={addNote} disabled={busy || !noteBody.trim()} className="btn btn-gold">
                  Ajouter la note
                </button>
              </div>
            </div>
          </section>

          {detail.attachments.length > 0 && (
            <section className="card p-6">
              <h2 className="text-lg font-bold text-steel-50">Pièces jointes</h2>
              <ul className="mt-4 space-y-2">
                {detail.attachments.map((attachment) => (
                  <li key={attachment.id} className="flex items-center justify-between gap-3 rounded-lg border border-white/8 bg-white/4 px-4 py-2.5">
                    <div>
                      <p className="text-sm text-steel-100">{attachment.fileName}</p>
                      <p className="text-xs text-steel-400">
                        {(attachment.sizeBytes / 1024).toFixed(0)} Ko · {formatDate(attachment.createdAt)}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => download(attachment.id, attachment.fileName)}
                      className="btn btn-outline !py-1.5 !text-xs"
                    >
                      Télécharger
                    </button>
                  </li>
                ))}
              </ul>
            </section>
          )}
        </div>

        <aside className="space-y-6">
          <section className="card p-6">
            <h2 className="text-base font-bold text-steel-50">Faire avancer le dossier</h2>
            {detail.allowedNextStatuses.length > 0 ? (
              <div className="mt-4 space-y-3">
                <div>
                  <label className="label" htmlFor="next-status">Nouveau statut</label>
                  <select
                    id="next-status"
                    className="input"
                    value={nextStatus}
                    onChange={(event) => setNextStatus(event.target.value)}
                  >
                    {detail.allowedNextStatuses.map((value) => (
                      <option key={value} value={value}>{label(value)}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="label" htmlFor="status-note">Note (visible par le client)</label>
                  <input
                    id="status-note"
                    className="input"
                    value={statusNote}
                    onChange={(event) => setStatusNote(event.target.value)}
                    placeholder="Ex. Devis transmis par email"
                  />
                </div>
                <button type="button" onClick={changeStatus} disabled={busy} className="btn btn-gold w-full">
                  Mettre à jour
                </button>
              </div>
            ) : (
              <p className="mt-3 text-sm text-steel-400">Ce dossier est clôturé : aucune transition possible.</p>
            )}
          </section>

          <section className="card p-6">
            <h2 className="text-base font-bold text-steel-50">Affectation</h2>
            <p className="mt-1 text-xs text-steel-400">
              Affectée à {detail.assignedToName ?? "personne"}.
            </p>
            <div className="mt-4 space-y-3">
              <select className="input" value={assignee} onChange={(event) => setAssignee(event.target.value)}>
                <option value="">Non affectée</option>
                {users.map((user) => (
                  <option key={user.id} value={user.id}>
                    {user.fullName} · {label(user.role)}
                  </option>
                ))}
              </select>
              <button type="button" onClick={assign} disabled={busy} className="btn btn-outline w-full">
                Enregistrer
              </button>
              {users.length === 0 && (
                <p className="text-xs text-steel-400">Liste des comptes réservée aux administrateurs.</p>
              )}
            </div>
          </section>

          <section className="card p-6">
            <h2 className="text-base font-bold text-steel-50">Conformité</h2>
            <ul className="mt-3 space-y-2 text-xs text-steel-400">
              <li>Consentement : version {detail.consentVersion}</li>
              <li>Première réponse : {formatDate(detail.firstResponseAt)}</li>
              <li>Dernière mise à jour : {formatDate(detail.updatedAt)}</li>
              <li>Type : {label(detail.type)}</li>
            </ul>
          </section>
        </aside>
      </div>
    </div>
  );
}
