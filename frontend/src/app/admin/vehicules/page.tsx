"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { ApiError, api, formatMoney, label } from "@/lib/api";
import { getToken } from "@/lib/auth";
import type { AdminVehicle, VehicleStatus } from "@/lib/types";
import { ErrorBanner, PageHeader, Spinner, SuccessBanner } from "@/components/admin/ui";
import { StatusBadge } from "@/components/StatusBadge";

const statuses: VehicleStatus[] = ["DISPONIBLE", "RESERVE", "VENDU", "RETIRE", "MAINTENANCE", "ARCHIVE"];

export default function AdminVehiclesPage() {
  const [vehicles, setVehicles] = useState<AdminVehicle[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setVehicles(await api<AdminVehicle[]>("/api/admin/vehicles", { token: getToken() }));
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Chargement impossible.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function changeStatus(id: number, status: VehicleStatus) {
    setError(null);
    setNotice(null);
    try {
      await api(`/api/admin/vehicles/${id}/status`, {
        method: "PATCH",
        token: getToken(),
        body: JSON.stringify({ status }),
      });
      setNotice("Statut du véhicule mis à jour. Les annonces non compatibles ont été dépubliées.");
      await load();
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Mise à jour impossible.");
    }
  }

  async function togglePublication(vehicle: AdminVehicle, kind: "sale" | "rental") {
    setError(null);
    setNotice(null);
    const current = kind === "sale" ? vehicle.saleOffer?.published : vehicle.rentalOffer?.published;
    try {
      await api(`/api/admin/vehicles/${vehicle.id}/${kind}-offer/publication`, {
        method: "PATCH",
        token: getToken(),
        body: JSON.stringify({ published: !current }),
      });
      setNotice(current ? "Annonce dépubliée." : "Annonce publiée.");
      await load();
    } catch (exception) {
      if (exception instanceof ApiError) {
        setError(`${exception.message}${exception.details.length ? ` — ${exception.details.join(" ")}` : ""}`);
      } else {
        setError("Publication impossible.");
      }
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Flotte & annonces"
        subtitle="Un véhicule vendu, retiré ou en maintenance est automatiquement dépublié. Une annonce ne peut être publiée que si le véhicule et l'offre sont disponibles."
      >
        <Link href="/admin/vehicules/nouveau" className="btn btn-gold">Ajouter un véhicule</Link>
      </PageHeader>

      {error && <ErrorBanner message={error} />}
      {notice && <SuccessBanner message={notice} />}
      {loading && <Spinner />}

      {!loading && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="table-base">
              <thead>
                <tr>
                  <th>Référence</th>
                  <th>Véhicule</th>
                  <th>Statut</th>
                  <th>Vente</th>
                  <th>Location</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {vehicles.map((vehicle) => (
                  <tr key={vehicle.id}>
                    <td className="font-mono text-xs text-steel-300">{vehicle.internalReference}</td>
                    <td>
                      <p className="font-medium text-steel-100">{vehicle.brand} {vehicle.model}</p>
                      <p className="text-xs text-steel-400">
                        {vehicle.year} · {vehicle.mileageKm?.toLocaleString("fr-FR") ?? "—"} km · {label(vehicle.fuel)}
                      </p>
                    </td>
                    <td>
                      <select
                        className="input !py-1.5 !text-xs"
                        value={vehicle.status}
                        onChange={(event) => changeStatus(vehicle.id, event.target.value as VehicleStatus)}
                      >
                        {statuses.map((status) => (
                          <option key={status} value={status}>{label(status)}</option>
                        ))}
                      </select>
                    </td>
                    <td>
                      {vehicle.saleOffer ? (
                        <div className="space-y-1">
                          <p className="text-xs text-steel-200">
                            {vehicle.saleOffer.priceOnRequest
                              ? "Prix sur demande"
                              : formatMoney(vehicle.saleOffer.priceAmount, vehicle.saleOffer.currency)}
                          </p>
                          <div className="flex items-center gap-2">
                            <StatusBadge value={vehicle.saleOffer.status} />
                            <button
                              type="button"
                              onClick={() => togglePublication(vehicle, "sale")}
                              className={`badge ${vehicle.saleOffer.published ? "badge-green" : ""}`}
                            >
                              {vehicle.saleOffer.published ? "Publiée" : "Publier"}
                            </button>
                          </div>
                        </div>
                      ) : (
                        <span className="text-xs text-steel-400">Aucune offre</span>
                      )}
                    </td>
                    <td>
                      {vehicle.rentalOffer ? (
                        <div className="space-y-1">
                          <p className="text-xs text-steel-200">
                            {vehicle.rentalOffer.rateOnRequest
                              ? "Tarif sur demande"
                              : `${formatMoney(vehicle.rentalOffer.dailyRate, vehicle.rentalOffer.currency)} / jour`}
                          </p>
                          <button
                            type="button"
                            onClick={() => togglePublication(vehicle, "rental")}
                            className={`badge ${vehicle.rentalOffer.published ? "badge-green" : ""}`}
                          >
                            {vehicle.rentalOffer.published ? "Publiée" : "Publier"}
                          </button>
                        </div>
                      ) : (
                        <span className="text-xs text-steel-400">Aucune offre</span>
                      )}
                    </td>
                    <td>
                      <Link href={`/admin/vehicules/${vehicle.id}`} className="btn btn-outline !py-1.5 !text-xs">
                        Modifier
                      </Link>
                    </td>
                  </tr>
                ))}
                {vehicles.length === 0 && (
                  <tr>
                    <td colSpan={6} className="py-10 text-center text-sm text-steel-400">
                      Aucun véhicule. Ajoutez votre première fiche.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
