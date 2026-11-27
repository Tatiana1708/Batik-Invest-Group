import Link from "next/link";
import { SectionHeading } from "@/components/SectionHeading";
import { VehicleCard } from "@/components/VehicleCard";
import { api } from "@/lib/api";
import type { RentalSummary } from "@/lib/types";

export const dynamic = "force-dynamic";

export const metadata = { title: "Location de véhicules" };

export default async function RentalPage() {
  let rentals: RentalSummary[] = [];
  try {
    rentals = await api<RentalSummary[]>("/api/public/vehicles/rental");
  } catch {
    rentals = [];
  }

  return (
    <div className="shell py-14 lg:py-20">
      <SectionHeading
        eyebrow="Location"
        title="La bonne voiture, au bon moment"
        description="Berlines, SUV et minibus disponibles à la journée, à la semaine ou au mois. Avec ou sans chauffeur, assurance et entretien inclus selon contrat."
      />

      <div className="mt-8 grid gap-4 sm:grid-cols-3">
        {[
          { title: "Sans chauffeur", text: "Permis valide, caution et carburant à votre charge." },
          { title: "Avec chauffeur", text: "Chauffeur professionnel, idéal pour les groupes et transferts." },
          { title: "Entreprise", text: "Facturation mensuelle et véhicule de remplacement sur contrat." },
        ].map((item) => (
          <div key={item.title} className="card-flat p-5">
            <p className="text-sm font-bold text-steel-50">{item.title}</p>
            <p className="mt-1 text-sm text-steel-400">{item.text}</p>
          </div>
        ))}
      </div>

      <div className="mt-10 grid gap-5 md:grid-cols-2 xl:grid-cols-3">
        {rentals.map((vehicle) => (
          <VehicleCard
            key={vehicle.id}
            href={`/location/${vehicle.id}`}
            image={vehicle.imageUrl}
            alt={`${vehicle.brand} ${vehicle.model}`}
            eyebrow={vehicle.withDriverAvailable ? "Avec chauffeur" : "Sans chauffeur"}
            title={`${vehicle.brand} ${vehicle.model}`}
            specs={[String(vehicle.year), `${vehicle.seats ?? "—"} places`, vehicle.pickupZone ?? "Douala"]}
            priceLabel={vehicle.dailyRateLabel}
            note={`${vehicle.minDurationDays} jour(s) minimum · ${vehicle.kmIncluded ?? "—"} km inclus`}
          />
        ))}
      </div>

      {rentals.length === 0 && (
        <p className="mt-10 rounded-lg border border-white/10 bg-white/5 p-6 text-sm text-steel-400">
          Aucun véhicule publié pour le moment.{" "}
          <Link href="/contact" className="link-gold">Contactez-nous</Link> pour une demande spécifique.
        </p>
      )}

      <div className="card mt-14 border-gold-500/25 p-8">
        <h2 className="text-xl font-bold text-steel-50">Comment se passe une location ?</h2>
        <div className="mt-5 grid gap-5 md:grid-cols-3">
          <div>
            <p className="text-xs font-extrabold text-gold-400">01</p>
            <p className="mt-1 text-sm font-semibold text-steel-100">Vous vérifiez la disponibilité</p>
            <p className="mt-1 text-sm text-steel-400">Les dates affichées sont indicatives et mises à jour en temps réel.</p>
          </div>
          <div>
            <p className="text-xs font-extrabold text-gold-400">02</p>
            <p className="mt-1 text-sm font-semibold text-steel-100">Nous confirmons par écrit</p>
            <p className="mt-1 text-sm text-steel-400">Devis, caution et conditions vous sont transmis avant tout engagement.</p>
          </div>
          <div>
            <p className="text-xs font-extrabold text-gold-400">03</p>
            <p className="mt-1 text-sm font-semibold text-steel-100">État des lieux et remise des clés</p>
            <p className="mt-1 text-sm text-steel-400">Le véhicule est vérifié avec vous au départ et au retour.</p>
          </div>
        </div>
      </div>
    </div>
  );
}
