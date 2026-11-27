"use client";

import Link from "next/link";
import { useState } from "react";
import { API_BASE, ApiError, api } from "@/lib/api";
import type { ContactPreference, CreatedRequest, RequestType } from "@/lib/types";

type Props = {
  type: RequestType;
  serviceOfferId?: number;
  saleOfferId?: number;
  rentalOfferId?: number;
  vehicleId?: number;
  requireDates?: boolean;
  withDriverOption?: boolean;
  defaultStart?: string;
  defaultEnd?: string;
  sourcePage?: string;
  title?: string;
  description?: string;
  typeChoices?: RequestType[];
};

const emptyForm = {
  fullName: "",
  phone: "",
  email: "",
  contactPreference: "TELEPHONE" as ContactPreference,
  city: "Douala",
  district: "",
  message: "",
  start: "",
  end: "",
  withDriver: false,
  consent: false,
  website: "",
};

export function RequestForm({
  type,
  serviceOfferId,
  saleOfferId,
  rentalOfferId,
  vehicleId,
  requireDates = false,
  withDriverOption = false,
  defaultStart,
  defaultEnd,
  sourcePage,
  title = "Demander un devis",
  description = "Renseignez vos coordonnées : un conseiller vous rappelle pour valider les détails et confirmer la suite.",
  typeChoices,
}: Props) {
  const [selectedType, setSelectedType] = useState<RequestType>(type);
  const [form, setForm] = useState({
    ...emptyForm,
    start: defaultStart ?? "",
    end: defaultEnd ?? "",
  });
  const [state, setState] = useState<"idle" | "loading" | "success" | "error">("idle");
  const [error, setError] = useState<{ message: string; details: string[] } | null>(null);
  const [created, setCreated] = useState<CreatedRequest | null>(null);
  const [uploaded, setUploaded] = useState<string[]>([]);
  const [uploading, setUploading] = useState(false);

  const update = (key: keyof typeof form, value: string | boolean) =>
    setForm((current) => ({ ...current, [key]: value }));

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setState("loading");
    setError(null);
    try {
      const payload = {
        type: selectedType,
        fullName: form.fullName,
        phone: form.phone,
        email: form.email || undefined,
        contactPreference: form.contactPreference,
        message: form.message || undefined,
        city: form.city || undefined,
        district: form.district || undefined,
        serviceOfferId,
        saleOfferId,
        rentalOfferId,
        vehicleId,
        desiredStart: requireDates ? form.start : undefined,
        desiredEnd: requireDates ? form.end : undefined,
        withDriver: withDriverOption ? form.withDriver : undefined,
        sourcePage: sourcePage ?? (typeof window !== "undefined" ? window.location.pathname : undefined),
        consentVersion: "2026-01",
        website: form.website,
      };
      const result = await api<CreatedRequest>("/api/public/requests", {
        method: "POST",
        body: JSON.stringify(payload),
      });
      setCreated(result);
      setState("success");
    } catch (exception) {
      setState("error");
      if (exception instanceof ApiError) {
        setError({ message: exception.message, details: exception.details });
      } else {
        setError({ message: "Impossible de joindre le serveur. Merci de réessayer.", details: [] });
      }
    }
  }

  async function upload(file: File) {
    if (!created) return;
    setUploading(true);
    try {
      const data = new FormData();
      data.append("file", file);
      const response = await fetch(`${API_BASE}/api/public/requests/${created.reference}/attachments`, {
        method: "POST",
        body: data,
      });
      if (!response.ok) {
        const body = await response.json().catch(() => ({}));
        throw new Error(body.message ?? "Envoi impossible.");
      }
      const attachment = await response.json();
      setUploaded((current) => [...current, attachment.fileName]);
    } catch (exception) {
      setError({ message: exception instanceof Error ? exception.message : "Envoi impossible.", details: [] });
    } finally {
      setUploading(false);
    }
  }

  if (state === "success" && created) {
    return (
      <div className="card p-6">
        <span className="badge badge-green">Demande enregistrée</span>
        <h3 className="mt-4 text-xl font-bold text-steel-50">Votre référence de suivi</h3>
        <p className="mt-3 rounded-lg border border-gold-500/30 bg-gold-500/10 px-4 py-3 text-lg font-extrabold tracking-wide text-gold-300">
          {created.reference}
        </p>
        <p className="mt-4 text-sm leading-relaxed text-steel-400">{created.nextSteps}</p>
        {created.possibleDuplicates.length > 0 && (
          <p className="mt-3 rounded-lg border border-white/10 bg-white/5 px-4 py-3 text-xs text-steel-300">
            Une demande similaire existe déjà ({created.possibleDuplicates.join(", ")}). Notre équipe
            regroupera le suivi pour éviter les doublons.
          </p>
        )}

        <div className="mt-5">
          <p className="label">Joindre un document (optionnel, 3 max)</p>
          <input
            type="file"
            accept="image/jpeg,image/png,image/webp,application/pdf"
            disabled={uploading || uploaded.length >= 3}
            onChange={(event) => {
              const file = event.target.files?.[0];
              if (file) void upload(file);
              event.target.value = "";
            }}
            className="block w-full text-xs text-steel-400 file:mr-3 file:rounded-full file:border-0 file:bg-white/10 file:px-4 file:py-2 file:text-xs file:font-semibold file:text-steel-100"
          />
          {uploaded.length > 0 && (
            <ul className="mt-2 space-y-1 text-xs text-steel-300">
              {uploaded.map((name) => (
                <li key={name}>✓ {name}</li>
              ))}
            </ul>
          )}
        </div>

        {error && <p className="field-error mt-3">{error.message}</p>}

        <div className="mt-6 flex flex-wrap gap-3">
          <Link href={`/suivi?reference=${created.reference}`} className="btn btn-gold">
            Suivre ma demande
          </Link>
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => {
              setCreated(null);
              setUploaded([]);
              setForm({ ...emptyForm });
              setState("idle");
            }}
          >
            Envoyer une autre demande
          </button>
        </div>
      </div>
    );
  }

  return (
    <form onSubmit={submit} className="card p-6">
      <h3 className="text-xl font-bold text-steel-50">{title}</h3>
      <p className="mt-2 text-sm leading-relaxed text-steel-400">{description}</p>

      <div className="mt-5 space-y-4">
        {typeChoices && (
          <div>
            <label className="label" htmlFor="request-type">Motif</label>
            <select
              id="request-type"
              className="input"
              value={selectedType}
              onChange={(event) => setSelectedType(event.target.value as RequestType)}
            >
              {typeChoices.map((choice) => (
                <option key={choice} value={choice}>
                  {choice === "PARTENARIAT" ? "Partenariat" : choice === "AUTRE" ? "Autre demande" : choice}
                </option>
              ))}
            </select>
          </div>
        )}

        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="label" htmlFor="fullName">Nom complet *</label>
            <input
              id="fullName"
              className="input"
              required
              maxLength={160}
              value={form.fullName}
              onChange={(event) => update("fullName", event.target.value)}
              placeholder="Ex. Aline Ngo"
            />
          </div>
          <div>
            <label className="label" htmlFor="phone">Téléphone *</label>
            <input
              id="phone"
              className="input"
              required
              value={form.phone}
              onChange={(event) => update("phone", event.target.value)}
              placeholder="+237 6 90 00 00 00"
            />
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="label" htmlFor="email">Email</label>
            <input
              id="email"
              type="email"
              className="input"
              value={form.email}
              onChange={(event) => update("email", event.target.value)}
              placeholder="vous@exemple.cm"
            />
          </div>
          <div>
            <label className="label" htmlFor="preference">Contact préféré</label>
            <select
              id="preference"
              className="input"
              value={form.contactPreference}
              onChange={(event) => update("contactPreference", event.target.value)}
            >
              <option value="TELEPHONE">Téléphone</option>
              <option value="WHATSAPP">WhatsApp</option>
              <option value="EMAIL">Email</option>
            </select>
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="label" htmlFor="city">Ville</label>
            <input
              id="city"
              className="input"
              value={form.city}
              onChange={(event) => update("city", event.target.value)}
            />
          </div>
          <div>
            <label className="label" htmlFor="district">Quartier</label>
            <input
              id="district"
              className="input"
              value={form.district}
              onChange={(event) => update("district", event.target.value)}
              placeholder="Ex. Makepe"
            />
          </div>
        </div>

        {requireDates && (
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="label" htmlFor="start">Départ souhaité *</label>
              <input
                id="start"
                type="datetime-local"
                className="input"
                required
                value={form.start}
                onChange={(event) => update("start", event.target.value)}
              />
            </div>
            <div>
              <label className="label" htmlFor="end">Retour souhaité *</label>
              <input
                id="end"
                type="datetime-local"
                className="input"
                required
                value={form.end}
                onChange={(event) => update("end", event.target.value)}
              />
            </div>
          </div>
        )}

        {withDriverOption && (
          <label className="flex items-center gap-3 text-sm text-steel-200">
            <input
              type="checkbox"
              checked={form.withDriver}
              onChange={(event) => update("withDriver", event.target.checked)}
              className="h-4 w-4 accent-[#e3a13c]"
            />
            Je souhaite un véhicule avec chauffeur
          </label>
        )}

        <div>
          <label className="label" htmlFor="message">Votre besoin</label>
          <textarea
            id="message"
            className="input"
            maxLength={4000}
            value={form.message}
            onChange={(event) => update("message", event.target.value)}
            placeholder="Décrivez le contexte, la surface, la période ou toute contrainte utile."
          />
        </div>

        <input
          type="text"
          tabIndex={-1}
          autoComplete="off"
          value={form.website}
          onChange={(event) => update("website", event.target.value)}
          className="hidden"
          aria-hidden="true"
        />

        <label className="flex items-start gap-3 text-xs leading-relaxed text-steel-400">
          <input
            type="checkbox"
            required
            checked={form.consent}
            onChange={(event) => update("consent", event.target.checked)}
            className="mt-0.5 h-4 w-4 accent-[#e3a13c]"
          />
          <span>
            J&apos;accepte que mes informations soient utilisées pour traiter ma demande. Je comprends
            qu&apos;une demande en ligne ne constitue ni un contrat ni une réservation ferme : seule une
            confirmation écrite de Batik Invest Group engage les parties.
          </span>
        </label>

        {error && (
          <div className="rounded-lg border border-red-400/30 bg-red-500/10 p-3">
            <p className="text-sm font-semibold text-red-200">{error.message}</p>
            {error.details.length > 0 && (
              <ul className="mt-1 list-inside list-disc text-xs text-red-200/80">
                {error.details.map((detail) => (
                  <li key={detail}>{detail}</li>
                ))}
              </ul>
            )}
          </div>
        )}

        <button type="submit" disabled={state === "loading"} className="btn btn-gold w-full">
          {state === "loading" ? "Envoi en cours..." : "Envoyer ma demande"}
        </button>
        <p className="text-center text-[0.7rem] text-steel-400">
          Vos coordonnées restent confidentielles. Aucun paiement n&apos;est demandé en ligne.
        </p>
      </div>
    </form>
  );
}
