"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { ApiError, api, formatDate, label } from "@/lib/api";
import { getToken } from "@/lib/auth";
import type { Dashboard } from "@/lib/types";
import { ErrorBanner, Metric, PageHeader, Spinner } from "@/components/admin/ui";
import { StatusBadge } from "@/components/StatusBadge";

export default function AdminDashboardPage() {
  const [data, setData] = useState<Dashboard | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api<Dashboard>("/api/admin/dashboard", { token: getToken() })
      .then(setData)
      .catch((exception) =>
        setError(exception instanceof ApiError ? exception.message : "Tableau de bord indisponible."),
      );
  }, []);

  if (error) return <ErrorBanner message={error} />;
  if (!data) return <Spinner label="Chargement du tableau de bord..." />;

  const maxStatus = Math.max(1, ...data.byStatus.map((entry) => entry.count));

  return (
    <div className="space-y-8">
      <PageHeader
        title="Tableau de bord"
        subtitle="Vue d'ensemble des demandes, du catalogue et des locations. Les priorités sont calculées en temps réel."
      >
        <Link href="/admin/demandes" className="btn btn-outline">Voir les demandes</Link>
        <Link href="/admin/locations" className="btn btn-gold">Planifier une location</Link>
      </PageHeader>

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <Metric label="Demandes totales" value={data.totalRequests} note={`${data.requestsLast7Days} sur 7 jours`} />
        <Metric label="Nouvelles" value={data.newRequests} accent="gold" note="À qualifier rapidement" />
        <Metric label="Non affectées" value={data.unassignedRequests} accent="blue" note="Sans responsable" />
        <Metric
          label="Hors délai de réponse"
          value={data.overdueRequests}
          accent={data.overdueRequests > 0 ? "red" : "green"}
          note="SLA première réponse"
        />
        <Metric label="Annonces vente publiées" value={data.publishedSaleOffers} />
        <Metric label="Offres location publiées" value={data.publishedRentalOffers} />
        <Metric label="Locations à venir" value={data.upcomingConfirmedRentals} accent="green" note="Confirmées, 30 jours" />
        <Metric
          label="Véhicules immobilisés"
          value={data.immobilizedVehicles}
          accent={data.immobilizedVehicles > 0 ? "red" : "green"}
          note="Maintenance ou indisponibilité"
        />
      </div>

      <div className="grid gap-6 xl:grid-cols-[1.4fr_1fr]">
        <section className="card p-6">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-bold text-steel-50">Demandes par statut</h2>
            <span className="text-xs text-steel-400">{data.totalRequests} au total</span>
          </div>
          <div className="mt-5 space-y-3">
            {data.byStatus.map((entry) => (
              <div key={entry.key}>
                <div className="flex items-center justify-between text-xs">
                  <span className="text-steel-200">{label(entry.key)}</span>
                  <span className="font-semibold text-steel-100">{entry.count}</span>
                </div>
                <div className="mt-1 h-2 overflow-hidden rounded-full bg-white/8">
                  <div
                    className="h-full rounded-full bg-gradient-to-r from-gold-500 to-gold-300"
                    style={{ width: `${(entry.count / maxStatus) * 100}%` }}
                  />
                </div>
              </div>
            ))}
          </div>
        </section>

        <div className="space-y-6">
          <section className="card p-6">
            <h2 className="text-lg font-bold text-steel-50">Répartition</h2>
            <div className="mt-4 space-y-4">
              <div>
                <p className="label">Par type</p>
                <div className="flex flex-wrap gap-2">
                  {data.byType.filter((entry) => entry.count > 0).map((entry) => (
                    <span key={entry.key} className="badge">
                      {label(entry.key)} · {entry.count}
                    </span>
                  ))}
                </div>
              </div>
              <div>
                <p className="label">Par service</p>
                <div className="flex flex-wrap gap-2">
                  {data.byService.map((entry) => (
                    <span key={entry.key} className="badge">
                      {label(entry.key)} · {entry.count}
                    </span>
                  ))}
                </div>
              </div>
            </div>
          </section>

          <section className="card p-6">
            <h2 className="text-lg font-bold text-steel-50">Alertes</h2>
            <ul className="mt-4 space-y-3 text-sm">
              <li className="flex items-center justify-between">
                <span className="text-steel-300">Notifications en échec</span>
                <span className={data.failedNotifications > 0 ? "font-bold text-red-300" : "text-green-300"}>
                  {data.failedNotifications}
                </span>
              </li>
              <li className="flex items-center justify-between">
                <span className="text-steel-300">Annonces à vérifier (30j)</span>
                <span className="font-semibold text-steel-100">{data.unverifiedListings}</span>
              </li>
              <li className="flex items-center justify-between">
                <span className="text-steel-300">Services publiés</span>
                <span className="font-semibold text-steel-100">{data.publishedServices}</span>
              </li>
            </ul>
            <Link href="/admin/journal" className="mt-4 inline-block text-xs text-gold-400 hover:text-gold-300">
              Voir le journal et les notifications →
            </Link>
          </section>
        </div>
      </div>

      <div className="grid gap-6 xl:grid-cols-[1.4fr_1fr]">
        <section className="card overflow-hidden">
          <div className="flex items-center justify-between p-6 pb-2">
            <h2 className="text-lg font-bold text-steel-50">Dernières demandes</h2>
            <Link href="/admin/demandes" className="text-xs text-gold-400 hover:text-gold-300">
              Tout voir →
            </Link>
          </div>
          <div className="overflow-x-auto">
            <table className="table-base">
              <thead>
                <tr>
                  <th>Référence</th>
                  <th>Client</th>
                  <th>Statut</th>
                  <th>Reçue</th>
                </tr>
              </thead>
              <tbody>
                {data.recentRequests.map((request) => (
                  <tr key={request.id}>
                    <td>
                      <Link href={`/admin/demandes/${request.id}`} className="font-mono text-xs text-gold-300 hover:underline">
                        {request.reference}
                      </Link>
                    </td>
                    <td>
                      <p className="font-medium text-steel-100">{request.fullName}</p>
                      <p className="text-xs text-steel-400">{request.subject}</p>
                    </td>
                    <td><StatusBadge value={request.status} /></td>
                    <td className="whitespace-nowrap text-xs text-steel-400">{formatDate(request.createdAt)}</td>
                  </tr>
                ))}
                {data.recentRequests.length === 0 && (
                  <tr>
                    <td colSpan={4} className="py-8 text-center text-sm text-steel-400">Aucune demande.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>

        <section className="card p-6">
          <h2 className="text-lg font-bold text-steel-50">Locations confirmées à venir</h2>
          <ul className="mt-4 space-y-3">
            {data.upcomingRentals.map((rental) => (
              <li key={rental.id} className="rounded-lg border border-white/8 bg-white/3 p-3">
                <div className="flex items-center justify-between gap-3">
                  <p className="text-sm font-semibold text-steel-100">{rental.vehicleLabel}</p>
                  <StatusBadge value={rental.status} />
                </div>
                <p className="mt-1 text-xs text-steel-400">
                  {formatDate(rental.startAt)} → {formatDate(rental.endAt)}
                </p>
                {rental.requestReference && (
                  <p className="mt-1 font-mono text-[0.68rem] text-gold-400">{rental.requestReference}</p>
                )}
              </li>
            ))}
            {data.upcomingRentals.length === 0 && (
              <li className="text-sm text-steel-400">Aucune location confirmée dans les 30 jours.</li>
            )}
          </ul>
        </section>
      </div>
    </div>
  );
}
