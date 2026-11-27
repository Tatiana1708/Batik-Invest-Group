"use client";

import { useEffect, useState } from "react";
import { ApiError, api, formatDate, label } from "@/lib/api";
import { getToken } from "@/lib/auth";
import type { AuditEntry, NotificationEntry } from "@/lib/types";
import { ErrorBanner, PageHeader, Spinner } from "@/components/admin/ui";
import { StatusBadge } from "@/components/StatusBadge";

export default function AdminJournalPage() {
  const [audit, setAudit] = useState<AuditEntry[]>([]);
  const [notifications, setNotifications] = useState<NotificationEntry[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      api<AuditEntry[]>("/api/admin/audit?size=40", { token: getToken() }),
      api<NotificationEntry[]>("/api/admin/notifications", { token: getToken() }),
    ])
      .then(([auditEntries, notificationEntries]) => {
        setAudit(auditEntries);
        setNotifications(notificationEntries);
      })
      .catch((exception) =>
        setError(exception instanceof ApiError ? exception.message : "Journal indisponible."),
      )
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Journal & notifications"
        subtitle="Traçabilité des actions sensibles et état des envois simulés. Un échec de notification n'annule jamais l'opération métier."
      />

      {error && <ErrorBanner message={error} />}
      {loading && <Spinner />}

      {!loading && !error && (
        <>
          <section className="card overflow-hidden">
            <div className="p-5 pb-2">
              <h2 className="text-lg font-bold text-steel-50">Journal d&apos;audit</h2>
              <p className="mt-1 text-xs text-steel-400">
                Auteur, action, entité et résultat. Ces lignes ne sont jamais modifiables depuis l&apos;interface.
              </p>
            </div>
            <div className="overflow-x-auto">
              <table className="table-base">
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Acteur</th>
                    <th>Action</th>
                    <th>Entité</th>
                    <th>Détails</th>
                    <th>Résultat</th>
                  </tr>
                </thead>
                <tbody>
                  {audit.map((entry) => (
                    <tr key={entry.id}>
                      <td className="whitespace-nowrap text-xs text-steel-400">{formatDate(entry.createdAt)}</td>
                      <td className="text-xs text-steel-200">{entry.actor}</td>
                      <td className="font-mono text-[0.7rem] text-gold-300">{entry.action}</td>
                      <td className="text-xs text-steel-300">
                        {entry.entityType}{entry.entityId ? ` #${entry.entityId}` : ""}
                      </td>
                      <td className="max-w-[320px] text-xs text-steel-400">{entry.details ?? "—"}</td>
                      <td><StatusBadge value={entry.result} /></td>
                    </tr>
                  ))}
                  {audit.length === 0 && (
                    <tr><td colSpan={6} className="py-8 text-center text-sm text-steel-400">Aucune entrée.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </section>

          <section className="card overflow-hidden">
            <div className="p-5 pb-2">
              <h2 className="text-lg font-bold text-steel-50">Notifications</h2>
              <p className="mt-1 text-xs text-steel-400">
                Envois simulés (aucun fournisseur branché). Les échecs sont visibles pour correction manuelle.
              </p>
            </div>
            <div className="overflow-x-auto">
              <table className="table-base">
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Canal</th>
                    <th>Destinataire</th>
                    <th>Modèle</th>
                    <th>Référence</th>
                    <th>Statut</th>
                  </tr>
                </thead>
                <tbody>
                  {notifications.map((entry) => (
                    <tr key={entry.id}>
                      <td className="whitespace-nowrap text-xs text-steel-400">{formatDate(entry.createdAt)}</td>
                      <td className="text-xs text-steel-300">{label(entry.channel)}</td>
                      <td className="text-xs text-steel-200">{entry.recipient}</td>
                      <td className="font-mono text-[0.7rem] text-steel-300">{entry.template}</td>
                      <td className="font-mono text-[0.7rem] text-gold-300">{entry.requestReference ?? "—"}</td>
                      <td><StatusBadge value={entry.status} /></td>
                    </tr>
                  ))}
                  {notifications.length === 0 && (
                    <tr><td colSpan={6} className="py-8 text-center text-sm text-steel-400">Aucune notification.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}
    </div>
  );
}
