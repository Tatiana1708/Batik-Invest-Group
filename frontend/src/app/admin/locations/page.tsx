"use client";

import { useCallback, useEffect, useState } from "react";
import { ApiError, api, formatDate, formatMoney, label } from "@/lib/api";
import { getToken } from "@/lib/auth";
import { num, text } from "@/lib/forms";
import type { AdminVehicle, ReservationDto, ReservationStatus, UnavailabilityDto } from "@/lib/types";
import { ErrorBanner, PageHeader, Spinner, SuccessBanner } from "@/components/admin/ui";
import { StatusBadge } from "@/components/StatusBadge";

const NEXT: Record<string, ReservationStatus[]> = {
  DEMANDE_RECUE: ["A_COMPLETER", "PROPOSITION_ENVOYEE", "OPTION_TEMPORAIRE", "CONFIRMEE", "REFUSEE", "ANNULEE"],
  A_COMPLETER: ["PROPOSITION_ENVOYEE", "CONFIRMEE", "REFUSEE", "ANNULEE"],
  PROPOSITION_ENVOYEE: ["OPTION_TEMPORAIRE", "CONFIRMEE", "REFUSEE", "ANNULEE"],
  OPTION_TEMPORAIRE: ["CONFIRMEE", "REFUSEE", "ANNULEE"],
  CONFIRMEE: ["EN_COURS", "ANNULEE", "NON_PRESENTATION", "TERMINEE"],
  EN_COURS: ["RETOURNEE", "TERMINEE"],
  RETOURNEE: ["TERMINEE"],
};

export default function AdminReservationsPage() {
  const [reservations, setReservations] = useState<ReservationDto[]>([]);
  const [vehicles, setVehicles] = useState<AdminVehicle[]>([]);
  const [unavailabilities, setUnavailabilities] = useState<UnavailabilityDto[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [conflict, setConflict] = useState<{ id: number; message: string; details: string[] } | null>(null);
  const [overrideReason, setOverrideReason] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [list, fleet, blocks] = await Promise.all([
        api<ReservationDto[]>("/api/admin/reservations", { token: getToken() }),
        api<AdminVehicle[]>("/api/admin/vehicles", { token: getToken() }),
        api<UnavailabilityDto[]>("/api/admin/reservations/unavailabilities", { token: getToken() }),
      ]);
      setReservations(list);
      setVehicles(fleet);
      setUnavailabilities(blocks);
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Chargement impossible.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function updateStatus(id: number, status: ReservationStatus, reason?: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await api(`/api/admin/reservations/${id}/status`, {
        method: "PATCH",
        token: getToken(),
        body: JSON.stringify({ status, overrideReason: reason || undefined }),
      });
      setConflict(null);
      setOverrideReason("");
      setNotice(`Réservation mise à jour : ${label(status)}.`);
      await load();
    } catch (exception) {
      if (exception instanceof ApiError && exception.code === "RENTAL_CONFLICT") {
        setConflict({ id, message: exception.message, details: exception.details });
      } else if (exception instanceof ApiError) {
        setError(`${exception.message} ${exception.details.join(" ")}`);
      } else {
        setError("Mise à jour impossible.");
      }
    } finally {
      setBusy(false);
    }
  }

  async function createReservation(form: FormData) {
    setBusy(true);
    setError(null);
    setNotice(null);
    const vehicleId = num(form, "vehicleId");
    const startAt = text(form, "startAt");
    const endAt = text(form, "endAt");
    try {
      await api("/api/admin/reservations", {
        method: "POST",
        token: getToken(),
        body: JSON.stringify({
          vehicleId,
          startAt,
          endAt,
          agreedPriceAmount: num(form, "agreedPriceAmount"),
          notes: text(form, "notes"),
        }),
      });
      setNotice("Demande de réservation créée. Elle doit être confirmée explicitement.");
      await load();
    } catch (exception) {
      setError(exception instanceof ApiError ? `${exception.message} ${exception.details.join(" ")}` : "Création impossible.");
    } finally {
      setBusy(false);
    }
  }

  async function createUnavailability(form: FormData) {
    setBusy(true);
    setError(null);
    setNotice(null);
    const vehicleId = num(form, "vehicleId");
    try {
      await api(`/api/admin/vehicles/${vehicleId}/unavailabilities`, {
        method: "POST",
        token: getToken(),
        body: JSON.stringify({
          startAt: text(form, "startAt"),
          endAt: text(form, "endAt"),
          reason: text(form, "reason"),
          overrideReason: text(form, "overrideReason"),
        }),
      });
      setNotice("Indisponibilité enregistrée : le véhicule est bloqué sur cette période.");
      await load();
    } catch (exception) {
      setError(exception instanceof ApiError ? `${exception.message} ${exception.details.join(" ")}` : "Enregistrement impossible.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Locations & calendrier"
        subtitle="Une réservation ne bloque le calendrier qu'après confirmation explicite. Tout chevauchement est refusé, sauf dérogation motivée d'un administrateur."
      />

      {error && <ErrorBanner message={error} />}
      {notice && <SuccessBanner message={notice} />}

      {conflict && (
        <div className="card border-red-400/30 p-5">
          <p className="text-sm font-bold text-red-200">Conflit de réservation</p>
          <p className="mt-1 text-sm text-steel-300">{conflict.message}</p>
          <ul className="mt-2 list-inside list-disc text-xs text-red-200/80">
            {conflict.details.map((detail) => <li key={detail}>{detail}</li>)}
          </ul>
          <div className="mt-4 space-y-2">
            <label className="label" htmlFor="override">Motif de dérogation (administrateur uniquement)</label>
            <textarea
              id="override"
              className="input"
              value={overrideReason}
              onChange={(event) => setOverrideReason(event.target.value)}
              placeholder="Ex. véhicule de remplacement validé par la direction"
            />
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                disabled={busy || !overrideReason.trim()}
                onClick={() => updateStatus(conflict.id, "CONFIRMEE", overrideReason)}
                className="btn btn-gold"
              >
                Forcer la confirmation
              </button>
              <button type="button" className="btn btn-outline" onClick={() => setConflict(null)}>
                Annuler
              </button>
            </div>
          </div>
        </div>
      )}

      <div className="grid gap-6 xl:grid-cols-[1.6fr_1fr]">
        <div className="space-y-6">
          <section className="card overflow-hidden">
            <div className="p-5 pb-2">
              <h2 className="text-lg font-bold text-steel-50">Réservations</h2>
            </div>
            {loading ? (
              <Spinner />
            ) : (
              <div className="overflow-x-auto">
                <table className="table-base">
                  <thead>
                    <tr>
                      <th>Véhicule</th>
                      <th>Période</th>
                      <th>Statut</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {reservations.map((reservation) => (
                      <tr key={reservation.id}>
                        <td>
                          <p className="font-medium text-steel-100">{reservation.vehicleLabel}</p>
                          <p className="text-xs text-steel-400">
                            {reservation.requestReference ?? "Hors demande"}
                            {reservation.agreedPriceAmount
                              ? ` · ${formatMoney(reservation.agreedPriceAmount, reservation.currency)}`
                              : ""}
                          </p>
                        </td>
                        <td className="whitespace-nowrap text-xs text-steel-300">
                          {formatDate(reservation.startAt)}
                          <br />
                          → {formatDate(reservation.endAt)}
                        </td>
                        <td>
                          <StatusBadge value={reservation.status} />
                          {reservation.overrideReason && (
                            <p className="mt-1 max-w-[180px] text-[0.65rem] text-red-300">
                              Dérogation : {reservation.overrideReason}
                            </p>
                          )}
                        </td>
                        <td>
                          <div className="flex flex-wrap gap-1.5">
                            {(NEXT[reservation.status] ?? []).map((status) => (
                              <button
                                key={status}
                                type="button"
                                disabled={busy}
                                onClick={() => updateStatus(reservation.id, status)}
                                className="btn btn-outline !px-2.5 !py-1 !text-[0.68rem]"
                              >
                                {label(status)}
                              </button>
                            ))}
                            {(NEXT[reservation.status] ?? []).length === 0 && (
                              <span className="text-xs text-steel-400">Clôturée</span>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                    {reservations.length === 0 && (
                      <tr>
                        <td colSpan={4} className="py-8 text-center text-sm text-steel-400">
                          Aucune réservation enregistrée.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            )}
          </section>

          <section className="card p-6">
            <h2 className="text-lg font-bold text-steel-50">Immobilisations</h2>
            <ul className="mt-4 space-y-2">
              {unavailabilities.map((block) => (
                <li key={block.id} className="rounded-lg border border-white/8 bg-white/4 p-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <p className="text-sm font-semibold text-steel-100">{block.vehicleLabel}</p>
                    <span className="badge badge-red">Maintenance</span>
                  </div>
                  <p className="mt-1 text-xs text-steel-400">
                    {formatDate(block.startAt)} → {formatDate(block.endAt)} · {block.reason}
                  </p>
                </li>
              ))}
              {unavailabilities.length === 0 && (
                <li className="text-sm text-steel-400">Aucune immobilisation enregistrée.</li>
              )}
            </ul>
          </section>
        </div>

        <aside className="space-y-6">
          <form
            onSubmit={(event) => {
              event.preventDefault();
              void createReservation(new FormData(event.currentTarget));
            }}
            className="card p-6"
          >
            <h2 className="text-base font-bold text-steel-50">Nouvelle réservation</h2>
            <div className="mt-4 space-y-3">
              <div>
                <label className="label" htmlFor="res-vehicle">Véhicule</label>
                <select id="res-vehicle" name="vehicleId" className="input" required>
                  {vehicles.map((vehicle) => (
                    <option key={vehicle.id} value={vehicle.id}>
                      {vehicle.brand} {vehicle.model} ({vehicle.year})
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="label" htmlFor="res-start">Départ</label>
                <input id="res-start" name="startAt" type="datetime-local" className="input" required />
              </div>
              <div>
                <label className="label" htmlFor="res-end">Retour</label>
                <input id="res-end" name="endAt" type="datetime-local" className="input" required />
              </div>
              <div>
                <label className="label" htmlFor="res-price">Prix convenu (XAF)</label>
                <input id="res-price" name="agreedPriceAmount" type="number" min={0} className="input" />
              </div>
              <div>
                <label className="label" htmlFor="res-notes">Notes</label>
                <textarea id="res-notes" name="notes" className="input" />
              </div>
              <button type="submit" disabled={busy} className="btn btn-gold w-full">
                Créer la demande
              </button>
              <p className="text-[0.68rem] text-steel-400">
                La création n&apos;est pas une confirmation : le calendrier reste libre jusqu&apos;à validation.
              </p>
            </div>
          </form>

          <form
            onSubmit={(event) => {
              event.preventDefault();
              void createUnavailability(new FormData(event.currentTarget));
            }}
            className="card p-6"
          >
            <h2 className="text-base font-bold text-steel-50">Bloquer un véhicule</h2>
            <p className="mt-1 text-xs text-steel-400">
              Maintenance ou indisponibilité. Un véhicule en maintenance ne peut pas être confirmé.
            </p>
            <div className="mt-4 space-y-3">
              <div>
                <label className="label" htmlFor="block-vehicle">Véhicule</label>
                <select id="block-vehicle" name="vehicleId" className="input" required>
                  {vehicles.map((vehicle) => (
                    <option key={vehicle.id} value={vehicle.id}>
                      {vehicle.brand} {vehicle.model}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="label" htmlFor="block-start">Début</label>
                <input id="block-start" name="startAt" type="datetime-local" className="input" required />
              </div>
              <div>
                <label className="label" htmlFor="block-end">Fin</label>
                <input id="block-end" name="endAt" type="datetime-local" className="input" required />
              </div>
              <div>
                <label className="label" htmlFor="block-reason">Motif</label>
                <input id="block-reason" name="reason" className="input" required maxLength={300} />
              </div>
              <div>
                <label className="label" htmlFor="block-override">Dérogation éventuelle</label>
                <input id="block-override" name="overrideReason" className="input" placeholder="Si une réservation existe déjà" />
              </div>
              <button type="submit" disabled={busy} className="btn btn-outline w-full">
                Enregistrer l&apos;indisponibilité
              </button>
            </div>
          </form>
        </aside>
      </div>
    </div>
  );
}
