"use client";

import { useState } from "react";
import { ApiError, api, formatDate, formatMoney } from "@/lib/api";
import type { AvailabilityResponse } from "@/lib/types";

function defaultWindow() {
  const start = new Date();
  start.setDate(start.getDate() + 1);
  start.setHours(9, 0, 0, 0);
  const end = new Date(start);
  end.setDate(end.getDate() + 3);
  end.setHours(18, 0, 0, 0);
  const pad = (n: number) => String(n).padStart(2, "0");
  const format = (date: Date) =>
    `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(
      date.getMinutes(),
    )}`;
  return { start: format(start), end: format(end) };
}

export function AvailabilityChecker({ rentalOfferId }: { rentalOfferId: number }) {
  const initial = defaultWindow();
  const [start, setStart] = useState(initial.start);
  const [end, setEnd] = useState(initial.end);
  const [result, setResult] = useState<AvailabilityResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function check() {
    setLoading(true);
    setError(null);
    setResult(null);
    try {
      const query = new URLSearchParams({ startAt: start, endAt: end });
      setResult(
        await api<AvailabilityResponse>(
          `/api/public/vehicles/rental/${rentalOfferId}/availability?${query.toString()}`,
        ),
      );
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Vérification impossible.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="card p-5">
      <p className="text-sm font-bold text-steel-50">Vérifier la disponibilité</p>
      <p className="mt-1 text-xs text-steel-400">
        Indication en temps réel. Elle ne réserve pas le véhicule.
      </p>
      <div className="mt-4 grid gap-3 sm:grid-cols-2">
        <div>
          <label className="label" htmlFor="availability-start">Départ</label>
          <input
            id="availability-start"
            type="datetime-local"
            className="input"
            value={start}
            onChange={(event) => setStart(event.target.value)}
          />
        </div>
        <div>
          <label className="label" htmlFor="availability-end">Retour</label>
          <input
            id="availability-end"
            type="datetime-local"
            className="input"
            value={end}
            onChange={(event) => setEnd(event.target.value)}
          />
        </div>
      </div>
      <button type="button" onClick={check} disabled={loading} className="btn btn-outline mt-4 w-full">
        {loading ? "Vérification..." : "Vérifier"}
      </button>

      {error && <p className="field-error">{error}</p>}

      {result && (
        <div
          className={`mt-4 rounded-lg border p-3 text-sm ${
            result.available
              ? "border-green-400/30 bg-green-500/10 text-green-100"
              : "border-red-400/30 bg-red-500/10 text-red-100"
          }`}
        >
          <p className="font-semibold">{result.message}</p>
          {result.estimatedTotal !== undefined && (
            <p className="mt-1 text-xs opacity-80">
              Estimation indicative : {formatMoney(result.estimatedTotal, result.currency)} sur la période.
            </p>
          )}
          {result.conflicts.length > 0 && (
            <ul className="mt-2 space-y-1 text-xs opacity-90">
              {result.conflicts.map((conflict) => (
                <li key={`${conflict.kind}-${conflict.id}`}>
                  • {conflict.label} — {formatDate(conflict.startAt)} → {formatDate(conflict.endAt)}
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  );
}
