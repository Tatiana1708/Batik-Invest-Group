import Image from "next/image";
import Link from "next/link";
import { notFound } from "next/navigation";
import { AvailabilityChecker } from "@/components/AvailabilityChecker";
import { RequestForm } from "@/components/RequestForm";
import { api, formatDate, formatMoney, label } from "@/lib/api";
import type { RentalDetail } from "@/lib/types";

export const dynamic = "force-dynamic";

export default async function RentalDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  let vehicle: RentalDetail;
  try {
    vehicle = await api<RentalDetail>(`/api/public/vehicles/rental/${id}`);
  } catch {
    notFound();
  }

  const rates = [
    { label: "Journée", value: vehicle.dailyRate },
    { label: "Semaine", value: vehicle.weeklyRate },
    { label: "Mois", value: vehicle.monthlyRate },
  ];

  return (
    <div className="shell py-10 lg:py-16">
      <nav className="text-xs text-steel-400">
        <Link href="/location" className="hover:text-gold-300">Location</Link>
        <span className="mx-2">/</span>
        <span className="text-steel-200">{vehicle.brand} {vehicle.model}</span>
      </nav>

      <div className="mt-6 grid gap-10 lg:grid-cols-[1.5fr_1fr]">
        <div>
          <div className="relative aspect-[16/10] overflow-hidden rounded-2xl border border-white/10 bg-navy-900">
            <Image
              src={vehicle.images[0] ?? "/images/vehicles/sedan2.jpg"}
              alt={`${vehicle.brand} ${vehicle.model}`}
              fill
              priority
              sizes="(max-width: 1024px) 100vw, 60vw"
              className="object-cover"
            />
            <span className="badge badge-gold absolute left-4 top-4">
              {vehicle.withDriverAvailable ? "Chauffeur disponible" : "Sans chauffeur"}
            </span>
          </div>

          <div className="mt-7 flex flex-wrap items-start justify-between gap-4">
            <div>
              <h1 className="text-3xl font-extrabold text-steel-50 sm:text-4xl">
                {vehicle.brand} {vehicle.model}
              </h1>
              <p className="mt-2 text-sm text-steel-400">
                {vehicle.year} · {vehicle.seats ?? "—"} places · {label(vehicle.transmission)} · Retrait{" "}
                {vehicle.pickupZone ?? "Douala"}
              </p>
            </div>
            <div className="text-right">
              <p className="text-2xl font-extrabold text-gold-400">{vehicle.dailyRateLabel}</p>
              <p className="text-xs text-steel-400">{vehicle.minDurationDays} jour(s) minimum</p>
            </div>
          </div>

          {vehicle.description && (
            <p className="mt-6 text-base leading-relaxed text-steel-300">{vehicle.description}</p>
          )}

          <div className="mt-8 grid gap-3 sm:grid-cols-3">
            {rates.map((rate) => (
              <div key={rate.label} className="card-flat p-4">
                <p className="text-[0.62rem] font-bold uppercase tracking-[0.14em] text-steel-400">{rate.label}</p>
                <p className="mt-1 text-sm font-semibold text-steel-50">
                  {rate.value ? formatMoney(rate.value, vehicle.currency) : "Sur demande"}
                </p>
              </div>
            ))}
          </div>

          <div className="mt-4 grid gap-3 sm:grid-cols-3">
            <div className="card-flat p-4">
              <p className="text-[0.62rem] font-bold uppercase tracking-[0.14em] text-steel-400">Caution</p>
              <p className="mt-1 text-sm font-semibold text-steel-50">
                {vehicle.depositAmount ? formatMoney(vehicle.depositAmount, vehicle.currency) : "Selon contrat"}
              </p>
            </div>
            <div className="card-flat p-4">
              <p className="text-[0.62rem] font-bold uppercase tracking-[0.14em] text-steel-400">Km inclus</p>
              <p className="mt-1 text-sm font-semibold text-steel-50">
                {vehicle.kmIncluded ?? "—"} km / jour
              </p>
            </div>
            <div className="card-flat p-4">
              <p className="text-[0.62rem] font-bold uppercase tracking-[0.14em] text-steel-400">Offre valable</p>
              <p className="mt-1 text-sm font-semibold text-steel-50">
                {vehicle.validUntil ? formatDate(vehicle.validUntil) : "Jusqu'à nouvel ordre"}
              </p>
            </div>
          </div>

          {vehicle.conditions && (
            <div className="mt-6 rounded-xl border border-white/10 bg-white/5 p-5">
              <p className="label">Conditions de location</p>
              <p className="text-sm leading-relaxed text-steel-300">{vehicle.conditions}</p>
            </div>
          )}

          <div className="mt-6">
            <AvailabilityChecker rentalOfferId={vehicle.id} />
          </div>

          <div className="mt-4 rounded-xl border border-gold-500/25 bg-gold-500/8 p-5 text-sm text-gold-100">
            La vérification de disponibilité ne réserve pas le véhicule. Seule une confirmation écrite de
            notre équipe bloque le calendrier.
          </div>
        </div>

        <aside className="space-y-5 lg:sticky lg:top-24 lg:self-start">
          <RequestForm
            type="VEHICULE_LOCATION"
            rentalOfferId={vehicle.id}
            vehicleId={vehicle.vehicleId}
            requireDates
            withDriverOption={vehicle.withDriverAvailable}
            sourcePage={`/location/${vehicle.id}`}
            title="Demander cette location"
            description="Indiquez vos dates : nous vérifions le calendrier et revenons vers vous avec une proposition ferme."
          />
        </aside>
      </div>
    </div>
  );
}
