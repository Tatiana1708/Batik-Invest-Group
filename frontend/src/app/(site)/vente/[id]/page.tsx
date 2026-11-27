import Image from "next/image";
import Link from "next/link";
import { notFound } from "next/navigation";
import { RequestForm } from "@/components/RequestForm";
import { api, formatDate, formatMoney, label } from "@/lib/api";
import type { SaleDetail } from "@/lib/types";

export const dynamic = "force-dynamic";

export default async function SaleDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  let vehicle: SaleDetail;
  try {
    vehicle = await api<SaleDetail>(`/api/public/vehicles/sale/${id}`);
  } catch {
    notFound();
  }

  const specs = [
    { label: "Année", value: String(vehicle.year) },
    { label: "Kilométrage", value: vehicle.mileageKm ? `${vehicle.mileageKm.toLocaleString("fr-FR")} km` : "Non communiqué" },
    { label: "Carburant", value: label(vehicle.fuel) },
    { label: "Boîte", value: label(vehicle.transmission) },
    { label: "Places", value: vehicle.seats ? String(vehicle.seats) : "—" },
    { label: "Localisation", value: vehicle.location ?? "Douala" },
  ];

  return (
    <div className="shell py-10 lg:py-16">
      <nav className="text-xs text-steel-400">
        <Link href="/vente" className="hover:text-gold-300">Vente</Link>
        <span className="mx-2">/</span>
        <span className="text-steel-200">{vehicle.brand} {vehicle.model}</span>
      </nav>

      <div className="mt-6 grid gap-10 lg:grid-cols-[1.5fr_1fr]">
        <div>
          <div className="relative aspect-[16/10] overflow-hidden rounded-2xl border border-white/10 bg-navy-900">
            <Image
              src={vehicle.images[0] ?? "/images/vehicles/suv.jpg"}
              alt={`${vehicle.brand} ${vehicle.model}`}
              fill
              priority
              sizes="(max-width: 1024px) 100vw, 60vw"
              className="object-cover"
            />
          </div>

          {vehicle.images.length > 1 && (
            <div className="mt-3 grid grid-cols-3 gap-3">
              {vehicle.images.slice(1, 4).map((image) => (
                <div key={image} className="relative aspect-[4/3] overflow-hidden rounded-xl border border-white/10">
                  <Image src={image} alt={vehicle.model} fill sizes="20vw" className="object-cover" />
                </div>
              ))}
            </div>
          )}

          <div className="mt-7 flex flex-wrap items-start justify-between gap-4">
            <div>
              <h1 className="text-3xl font-extrabold text-steel-50 sm:text-4xl">
                {vehicle.brand} {vehicle.model}
              </h1>
              <p className="mt-2 text-sm text-steel-400">
                Réf. annonce #{vehicle.id} · dernière vérification {formatDate(vehicle.lastVerifiedAt)}
              </p>
            </div>
            <div className="text-right">
              <p className="text-2xl font-extrabold text-gold-400">{vehicle.priceLabel}</p>
              <p className="text-xs text-steel-400">Prix TTC, carte grise en sus</p>
            </div>
          </div>

          {vehicle.description && (
            <p className="mt-6 text-base leading-relaxed text-steel-300">{vehicle.description}</p>
          )}

          <div className="mt-8 grid grid-cols-2 gap-3 sm:grid-cols-3">
            {specs.map((spec) => (
              <div key={spec.label} className="card-flat p-4">
                <p className="text-[0.62rem] font-bold uppercase tracking-[0.14em] text-steel-400">{spec.label}</p>
                <p className="mt-1 text-sm font-semibold text-steel-50">{spec.value}</p>
              </div>
            ))}
          </div>

          {vehicle.conditions && (
            <div className="mt-6 rounded-xl border border-white/10 bg-white/5 p-5">
              <p className="label">Conditions de vente</p>
              <p className="text-sm leading-relaxed text-steel-300">{vehicle.conditions}</p>
            </div>
          )}

          <div className="mt-6 rounded-xl border border-gold-500/25 bg-gold-500/8 p-5 text-sm text-gold-100">
            Une demande d&apos;achat n&apos;immobilise pas le véhicule. La vente est confirmée après essai,
            vérification des documents et accord écrit des deux parties.
          </div>
        </div>

        <aside className="space-y-5 lg:sticky lg:top-24 lg:self-start">
          <div className="card p-5">
            <p className="label">Prix affiché</p>
            <p className="text-2xl font-extrabold text-gold-400">{vehicle.priceLabel}</p>
            {!vehicle.priceOnRequest && vehicle.priceAmount !== undefined && (
              <p className="mt-1 text-xs text-steel-400">
                Soit {formatMoney(vehicle.priceAmount, vehicle.currency)} hors frais de transfert.
              </p>
            )}
            {vehicle.validUntil && (
              <p className="mt-3 text-xs text-steel-400">Offre valable jusqu&apos;au {formatDate(vehicle.validUntil)}</p>
            )}
          </div>
          <RequestForm
            type="VEHICULE_VENTE"
            saleOfferId={vehicle.id}
            vehicleId={vehicle.vehicleId}
            sourcePage={`/vente/${vehicle.id}`}
            title="Réserver un essai"
            description="Laissez vos coordonnées : nous vous proposons un créneau de visite et d'essai."
          />
        </aside>
      </div>
    </div>
  );
}
