"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { ApiError, api, formatDate } from "@/lib/api";
import { getToken } from "@/lib/auth";
import { bool, num, text } from "@/lib/forms";
import type { AdminVehicle } from "@/lib/types";
import { ErrorBanner, PageHeader, Spinner, SuccessBanner } from "@/components/admin/ui";

const fuels = ["ESSENCE", "DIESEL", "HYBRIDE", "ELECTRIQUE", "GPL", "INCONNU"];
const transmissions = ["MANUELLE", "AUTOMATIQUE", "INCONNU"];
const statuses = ["DISPONIBLE", "RESERVE", "VENDU", "RETIRE", "MAINTENANCE", "ARCHIVE"];
const owners = ["PROPRE", "PARTENAIRE", "RECHERCHE"];
const saleStatuses = ["BROUILLON", "A_VALIDER", "DISPONIBLE", "RESERVE", "VENDU", "RETIRE", "ARCHIVE"];

export default function AdminVehicleEditorPage() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const isNew = params.id === "nouveau";
  const [vehicle, setVehicle] = useState<AdminVehicle | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const list = await api<AdminVehicle[]>("/api/admin/vehicles", { token: getToken() });
      if (isNew) {
        setVehicle(null);
      } else {
        const found = list.find((item) => String(item.id) === params.id);
        if (!found) {
          setError("Véhicule introuvable.");
        }
        setVehicle(found ?? null);
      }
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Chargement impossible.");
    } finally {
      setLoading(false);
    }
  }, [isNew, params.id]);

  useEffect(() => {
    void load();
  }, [load]);

  async function saveVehicle(form: FormData) {
    setSaving(true);
    setError(null);
    setNotice(null);
    const payload = {
      internalReference: text(form, "internalReference"),
      brand: text(form, "brand"),
      model: text(form, "model"),
      year: num(form, "year"),
      mileageKm: num(form, "mileageKm"),
      fuel: text(form, "fuel"),
      transmission: text(form, "transmission"),
      seats: num(form, "seats"),
      description: text(form, "description"),
      ownerType: text(form, "ownerType"),
      status: text(form, "status"),
      lastVerifiedAt: text(form, "lastVerifiedAt"),
      location: text(form, "location"),
      imageUrls: (text(form, "imageUrls") ?? "")
        .split(",")
        .map((url) => url.trim())
        .filter(Boolean),
    };
    try {
      if (isNew) {
        const created = await api<AdminVehicle>("/api/admin/vehicles", {
          method: "POST",
          token: getToken(),
          body: JSON.stringify(payload),
        });
        router.replace(`/admin/vehicules/${created.id}`);
      } else {
        setVehicle(
          await api<AdminVehicle>(`/api/admin/vehicles/${params.id}`, {
            method: "PUT",
            token: getToken(),
            body: JSON.stringify(payload),
          }),
        );
        setNotice("Fiche véhicule enregistrée.");
      }
    } catch (exception) {
      setError(exception instanceof ApiError ? `${exception.message} ${exception.details.join(" ")}` : "Enregistrement impossible.");
    } finally {
      setSaving(false);
    }
  }

  async function saveSaleOffer(form: FormData) {
    setSaving(true);
    setError(null);
    setNotice(null);
    const payload = {
      priceAmount: num(form, "priceAmount"),
      currency: text(form, "currency") ?? "XAF",
      priceOnRequest: bool(form, "priceOnRequest"),
      status: text(form, "saleStatus"),
      validUntil: text(form, "validUntil"),
      conditions: text(form, "conditions"),
    };
    try {
      await api(`/api/admin/vehicles/${params.id}/sale-offer`, {
        method: "PUT",
        token: getToken(),
        body: JSON.stringify(payload),
      });
      await load();
      setNotice("Annonce de vente enregistrée.");
    } catch (exception) {
      setError(exception instanceof ApiError ? `${exception.message} ${exception.details.join(" ")}` : "Enregistrement impossible.");
    } finally {
      setSaving(false);
    }
  }

  async function saveRentalOffer(form: FormData) {
    setSaving(true);
    setError(null);
    setNotice(null);
    const payload = {
      dailyRate: num(form, "dailyRate"),
      weeklyRate: num(form, "weeklyRate"),
      monthlyRate: num(form, "monthlyRate"),
      currency: text(form, "currency") ?? "XAF",
      rateOnRequest: bool(form, "rateOnRequest"),
      depositAmount: num(form, "depositAmount"),
      minDurationDays: num(form, "minDurationDays"),
      kmIncluded: num(form, "kmIncluded"),
      withDriverAvailable: bool(form, "withDriverAvailable"),
      pickupZone: text(form, "pickupZone"),
      conditions: text(form, "conditions"),
      validUntil: text(form, "validUntil"),
    };
    try {
      await api(`/api/admin/vehicles/${params.id}/rental-offer`, {
        method: "PUT",
        token: getToken(),
        body: JSON.stringify(payload),
      });
      await load();
      setNotice("Offre de location enregistrée.");
    } catch (exception) {
      setError(exception instanceof ApiError ? `${exception.message} ${exception.details.join(" ")}` : "Enregistrement impossible.");
    } finally {
      setSaving(false);
    }
  }

  async function toggle(kind: "sale" | "rental", published: boolean) {
    setError(null);
    setNotice(null);
    try {
      await api(`/api/admin/vehicles/${params.id}/${kind}-offer/publication`, {
        method: "PATCH",
        token: getToken(),
        body: JSON.stringify({ published }),
      });
      await load();
      setNotice(published ? "Annonce publiée." : "Annonce dépubliée.");
    } catch (exception) {
      setError(exception instanceof ApiError ? `${exception.message} ${exception.details.join(" ")}` : "Action impossible.");
    }
  }

  if (loading) return <Spinner label="Chargement de la fiche..." />;
  if (!isNew && !vehicle) return <ErrorBanner message={error ?? "Véhicule introuvable."} />;

  return (
    <div className="space-y-6">
      <Link href="/admin/vehicules" className="text-xs text-steel-400 hover:text-gold-300">
        ← Retour à la flotte
      </Link>

      <PageHeader
        title={isNew ? "Nouveau véhicule" : `${vehicle?.brand} ${vehicle?.model}`}
        subtitle={
          isNew
            ? "Créez la fiche technique, puis ajoutez une annonce de vente et/ou une offre de location."
            : `Référence ${vehicle?.internalReference} · créée le ${formatDate(vehicle?.createdAt)}`
        }
      />

      {error && <ErrorBanner message={error} />}
      {notice && <SuccessBanner message={notice} />}

      <form
        key={`vehicle-${vehicle?.id ?? "new"}`}
        onSubmit={(event) => {
          event.preventDefault();
          void saveVehicle(new FormData(event.currentTarget));
        }}
        className="card p-6"
      >
        <h2 className="text-lg font-bold text-steel-50">Fiche technique</h2>
        <div className="mt-5 grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          <div>
            <label className="label" htmlFor="internalReference">Référence interne</label>
            <input id="internalReference" name="internalReference" className="input" defaultValue={vehicle?.internalReference ?? ""} placeholder="Auto si vide" />
          </div>
          <div>
            <label className="label" htmlFor="brand">Marque *</label>
            <input id="brand" name="brand" className="input" required defaultValue={vehicle?.brand ?? ""} />
          </div>
          <div>
            <label className="label" htmlFor="model">Modèle *</label>
            <input id="model" name="model" className="input" required defaultValue={vehicle?.model ?? ""} />
          </div>
          <div>
            <label className="label" htmlFor="year">Année *</label>
            <input id="year" name="year" type="number" min={1950} max={2100} className="input" required defaultValue={vehicle?.year ?? new Date().getFullYear()} />
          </div>
          <div>
            <label className="label" htmlFor="mileageKm">Kilométrage</label>
            <input id="mileageKm" name="mileageKm" type="number" min={0} className="input" defaultValue={vehicle?.mileageKm ?? ""} />
          </div>
          <div>
            <label className="label" htmlFor="seats">Places</label>
            <input id="seats" name="seats" type="number" min={1} className="input" defaultValue={vehicle?.seats ?? ""} />
          </div>
          <div>
            <label className="label" htmlFor="fuel">Carburant</label>
            <select id="fuel" name="fuel" className="input" defaultValue={vehicle?.fuel ?? "ESSENCE"}>
              {fuels.map((fuel) => <option key={fuel} value={fuel}>{fuel}</option>)}
            </select>
          </div>
          <div>
            <label className="label" htmlFor="transmission">Boîte</label>
            <select id="transmission" name="transmission" className="input" defaultValue={vehicle?.transmission ?? "MANUELLE"}>
              {transmissions.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
          </div>
          <div>
            <label className="label" htmlFor="ownerType">Provenance</label>
            <select id="ownerType" name="ownerType" className="input" defaultValue={vehicle?.ownerType ?? "PROPRE"}>
              {owners.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
          </div>
          <div>
            <label className="label" htmlFor="status">Statut véhicule</label>
            <select id="status" name="status" className="input" defaultValue={vehicle?.status ?? "DISPONIBLE"}>
              {statuses.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
          </div>
          <div>
            <label className="label" htmlFor="lastVerifiedAt">Dernière vérification</label>
            <input id="lastVerifiedAt" name="lastVerifiedAt" type="date" className="input" defaultValue={vehicle?.lastVerifiedAt ?? ""} />
          </div>
          <div>
            <label className="label" htmlFor="location">Localisation</label>
            <input id="location" name="location" className="input" defaultValue={vehicle?.location ?? "Douala"} />
          </div>
          <div className="md:col-span-2 xl:col-span-3">
            <label className="label" htmlFor="imageUrls">Images (URLs séparées par des virgules)</label>
            <input id="imageUrls" name="imageUrls" className="input" defaultValue={vehicle?.imageUrls.join(", ") ?? "/images/vehicles/suv.jpg"} />
          </div>
          <div className="md:col-span-2 xl:col-span-3">
            <label className="label" htmlFor="description">Description</label>
            <textarea id="description" name="description" className="input" defaultValue={vehicle?.description ?? ""} />
          </div>
        </div>
        <div className="mt-5 flex justify-end">
          <button type="submit" disabled={saving} className="btn btn-gold">
            {isNew ? "Créer le véhicule" : "Enregistrer la fiche"}
          </button>
        </div>
      </form>

      {!isNew && vehicle && (
        <div className="grid gap-6 xl:grid-cols-2">
          <form
            key={`sale-${vehicle.id}-${vehicle.saleOffer?.status ?? "none"}`}
            onSubmit={(event) => {
              event.preventDefault();
              void saveSaleOffer(new FormData(event.currentTarget));
            }}
            className="card p-6"
          >
            <div className="flex flex-wrap items-center justify-between gap-3">
              <h2 className="text-lg font-bold text-steel-50">Annonce de vente</h2>
              {vehicle.saleOffer && (
                <button
                  type="button"
                  onClick={() => toggle("sale", !vehicle.saleOffer?.published)}
                  className={`badge ${vehicle.saleOffer.published ? "badge-green" : ""}`}
                >
                  {vehicle.saleOffer.published ? "Publiée" : "Publier"}
                </button>
              )}
            </div>
            <div className="mt-4 grid gap-4 sm:grid-cols-2">
              <div>
                <label className="label" htmlFor="priceAmount">Prix (XAF)</label>
                <input id="priceAmount" name="priceAmount" type="number" min={0} step={50000} className="input" defaultValue={vehicle.saleOffer?.priceAmount ?? ""} />
              </div>
              <div>
                <label className="label" htmlFor="sale-currency">Devise</label>
                <input id="sale-currency" name="currency" className="input" maxLength={3} defaultValue={vehicle.saleOffer?.currency ?? "XAF"} />
              </div>
              <div>
                <label className="label" htmlFor="saleStatus">Statut annonce</label>
                <select id="saleStatus" name="saleStatus" className="input" defaultValue={vehicle.saleOffer?.status ?? "BROUILLON"}>
                  {saleStatuses.map((value) => <option key={value} value={value}>{value}</option>)}
                </select>
              </div>
              <div>
                <label className="label" htmlFor="sale-validUntil">Valable jusqu&apos;au</label>
                <input id="sale-validUntil" name="validUntil" type="date" className="input" defaultValue={vehicle.saleOffer?.validUntil ?? ""} />
              </div>
              <label className="flex items-center gap-2 text-sm text-steel-200 sm:col-span-2">
                <input type="checkbox" name="priceOnRequest" defaultChecked={vehicle.saleOffer?.priceOnRequest ?? false} className="h-4 w-4 accent-[#e3a13c]" />
                Prix sur demande
              </label>
              <div className="sm:col-span-2">
                <label className="label" htmlFor="sale-conditions">Conditions</label>
                <textarea id="sale-conditions" name="conditions" className="input" defaultValue={vehicle.saleOffer?.conditions ?? ""} />
              </div>
            </div>
            <div className="mt-4 flex justify-end">
              <button type="submit" disabled={saving} className="btn btn-outline">Enregistrer l&apos;annonce</button>
            </div>
          </form>

          <form
            key={`rental-${vehicle.id}-${vehicle.rentalOffer?.minDurationDays ?? "none"}`}
            onSubmit={(event) => {
              event.preventDefault();
              void saveRentalOffer(new FormData(event.currentTarget));
            }}
            className="card p-6"
          >
            <div className="flex flex-wrap items-center justify-between gap-3">
              <h2 className="text-lg font-bold text-steel-50">Offre de location</h2>
              {vehicle.rentalOffer && (
                <button
                  type="button"
                  onClick={() => toggle("rental", !vehicle.rentalOffer?.published)}
                  className={`badge ${vehicle.rentalOffer.published ? "badge-green" : ""}`}
                >
                  {vehicle.rentalOffer.published ? "Publiée" : "Publier"}
                </button>
              )}
            </div>
            <div className="mt-4 grid gap-4 sm:grid-cols-3">
              <div>
                <label className="label" htmlFor="dailyRate">Jour</label>
                <input id="dailyRate" name="dailyRate" type="number" min={0} className="input" defaultValue={vehicle.rentalOffer?.dailyRate ?? ""} />
              </div>
              <div>
                <label className="label" htmlFor="weeklyRate">Semaine</label>
                <input id="weeklyRate" name="weeklyRate" type="number" min={0} className="input" defaultValue={vehicle.rentalOffer?.weeklyRate ?? ""} />
              </div>
              <div>
                <label className="label" htmlFor="monthlyRate">Mois</label>
                <input id="monthlyRate" name="monthlyRate" type="number" min={0} className="input" defaultValue={vehicle.rentalOffer?.monthlyRate ?? ""} />
              </div>
              <div>
                <label className="label" htmlFor="rental-currency">Devise</label>
                <input id="rental-currency" name="currency" className="input" maxLength={3} defaultValue={vehicle.rentalOffer?.currency ?? "XAF"} />
              </div>
              <div>
                <label className="label" htmlFor="depositAmount">Caution</label>
                <input id="depositAmount" name="depositAmount" type="number" min={0} className="input" defaultValue={vehicle.rentalOffer?.depositAmount ?? ""} />
              </div>
              <div>
                <label className="label" htmlFor="minDurationDays">Durée min. (jours)</label>
                <input id="minDurationDays" name="minDurationDays" type="number" min={1} className="input" defaultValue={vehicle.rentalOffer?.minDurationDays ?? 1} />
              </div>
              <div>
                <label className="label" htmlFor="kmIncluded">Km inclus</label>
                <input id="kmIncluded" name="kmIncluded" type="number" min={0} className="input" defaultValue={vehicle.rentalOffer?.kmIncluded ?? ""} />
              </div>
              <div>
                <label className="label" htmlFor="pickupZone">Zone de retrait</label>
                <input id="pickupZone" name="pickupZone" className="input" defaultValue={vehicle.rentalOffer?.pickupZone ?? ""} />
              </div>
              <div>
                <label className="label" htmlFor="rental-validUntil">Valable jusqu&apos;au</label>
                <input id="rental-validUntil" name="validUntil" type="date" className="input" defaultValue={vehicle.rentalOffer?.validUntil ?? ""} />
              </div>
              <label className="flex items-center gap-2 text-sm text-steel-200">
                <input type="checkbox" name="rateOnRequest" defaultChecked={vehicle.rentalOffer?.rateOnRequest ?? false} className="h-4 w-4 accent-[#e3a13c]" />
                Tarif sur demande
              </label>
              <label className="flex items-center gap-2 text-sm text-steel-200">
                <input type="checkbox" name="withDriverAvailable" defaultChecked={vehicle.rentalOffer?.withDriverAvailable ?? false} className="h-4 w-4 accent-[#e3a13c]" />
                Chauffeur disponible
              </label>
              <div className="sm:col-span-3">
                <label className="label" htmlFor="rental-conditions">Conditions</label>
                <textarea id="rental-conditions" name="conditions" className="input" defaultValue={vehicle.rentalOffer?.conditions ?? ""} />
              </div>
            </div>
            <div className="mt-4 flex justify-end">
              <button type="submit" disabled={saving} className="btn btn-outline">Enregistrer l&apos;offre</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
