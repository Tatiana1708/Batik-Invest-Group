"use client";

import { useEffect, useState } from "react";
import { ApiError, api, formatDate, label } from "@/lib/api";
import type { Tracking } from "@/lib/types";
import { StatusBadge } from "@/components/StatusBadge";

export function TrackingForm() {
  const [reference, setReference] = useState("");
  const [tracking, setTracking] = useState<Tracking | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const value = new URLSearchParams(window.location.search).get("reference");
    if (value) {
      setReference(value);
      void search(value);
    }
  }, []);

  async function search(value: string) {
    setLoading(true);
    setError(null);
    setTracking(null);
    try {
      setTracking(await api<Tracking>(`/api/public/requests/${encodeURIComponent(value.trim())}`));
    } catch (exception) {
      setError(
        exception instanceof ApiError
          ? exception.message
          : "Suivi indisponible pour le moment. Merci de réessayer.",
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="space-y-6">
      <form
        className="card p-6"
        onSubmit={(event) => {
          event.preventDefault();
          void search(reference);
        }}
      >
        <label className="label" htmlFor="reference">Référence de la demande</label>
        <div className="flex flex-col gap-3 sm:flex-row">
          <input
            id="reference"
            className="input font-mono uppercase tracking-wide"
            placeholder="BIG-SRV-20261126-XXXX"
            value={reference}
            onChange={(event) => setReference(event.target.value)}
            required
          />
          <button type="submit" disabled={loading} className="btn btn-gold sm:w-48">
            {loading ? "Recherche..." : "Suivre"}
          </button>
        </div>
        <p className="mt-2 text-xs text-steel-400">
          La référence figure dans l&apos;accusé affiché après l&apos;envoi de votre demande.
        </p>
      </form>

      {error && (
        <div className="rounded-lg border border-red-400/30 bg-red-500/10 p-4 text-sm text-red-100">{error}</div>
      )}

      {tracking && (
        <div className="card p-6">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div>
              <p className="font-mono text-xs uppercase tracking-widest text-gold-400">{tracking.reference}</p>
              <h3 className="mt-2 text-xl font-bold text-steel-50">{tracking.subject}</h3>
              <p className="mt-1 text-sm text-steel-400">
                {label(tracking.type)} · déposée le {formatDate(tracking.createdAt)}
              </p>
            </div>
            <StatusBadge value={tracking.status} />
          </div>

          {(tracking.desiredStart || tracking.desiredEnd) && (
            <p className="mt-4 rounded-lg border border-white/10 bg-white/5 px-4 py-3 text-sm text-steel-200">
              Période souhaitée : {formatDate(tracking.desiredStart)} → {formatDate(tracking.desiredEnd)}
            </p>
          )}

          <div className="mt-6 space-y-4">
            {tracking.timeline.map((entry, index) => (
              <div key={`${entry.status}-${entry.at}-${index}`} className="flex gap-4">
                <div className="flex flex-col items-center">
                  <span
                    className={`mt-1 h-3 w-3 rounded-full ${
                      index === 0 ? "bg-gold-400" : "bg-white/25"
                    }`}
                  />
                  {index < tracking.timeline.length - 1 && <span className="mt-1 w-px flex-1 bg-white/12" />}
                </div>
                <div className="pb-4">
                  <p className="text-sm font-semibold text-steel-50">{label(entry.status)}</p>
                  <p className="text-xs text-steel-400">{formatDate(entry.at)}</p>
                  {entry.note && <p className="mt-1 text-sm text-steel-300">{entry.note}</p>}
                </div>
              </div>
            ))}
          </div>

          <p className="mt-4 rounded-lg border border-gold-500/25 bg-gold-500/10 px-4 py-3 text-xs text-gold-100">
            Ce suivi est informatif. Toute réservation ou intervention doit être confirmée explicitement par
            notre équipe.
          </p>
        </div>
      )}
    </div>
  );
}
