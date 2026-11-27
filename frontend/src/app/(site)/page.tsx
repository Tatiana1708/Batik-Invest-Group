import Image from "next/image";
import Link from "next/link";
import { ServiceCard } from "@/components/ServiceCard";
import { SectionHeading } from "@/components/SectionHeading";
import { VehicleCard } from "@/components/VehicleCard";
import { api } from "@/lib/api";
import type { PageResponse, RentalSummary, SaleSummary, ServiceDto } from "@/lib/types";

export const dynamic = "force-dynamic";

async function safe<T>(promise: Promise<T>, fallback: T): Promise<T> {
  try {
    return await promise;
  } catch {
    return fallback;
  }
}

const emptySales: PageResponse<SaleSummary> = {
  content: [],
  page: 0,
  size: 3,
  totalElements: 0,
  totalPages: 0,
};

const steps = [
  {
    number: "01",
    title: "Vous décrivez votre besoin",
    text: "Formulaire, téléphone ou WhatsApp : dites-nous ce qu'il vous faut, où et pour quand.",
  },
  {
    number: "02",
    title: "Un conseiller vous rappelle",
    text: "Nous qualifions la demande, vérifions la faisabilité et les disponibilités réelles.",
  },
  {
    number: "03",
    title: "Devis et confirmation écrite",
    text: "Prix, conditions et délais sont figés dans un devis. Rien ne démarre sans votre accord.",
  },
  {
    number: "04",
    title: "Intervention et suivi",
    text: "Nos équipes exécutent, vous suivez l'avancement et nous restons joignables après la livraison.",
  },
];

export default async function HomePage() {
  const [services, sales, rentals] = await Promise.all([
    safe(api<ServiceDto[]>("/api/public/services"), [] as ServiceDto[]),
    safe(api<PageResponse<SaleSummary>>("/api/public/vehicles/sale?size=3"), emptySales),
    safe(api<RentalSummary[]>("/api/public/vehicles/rental"), [] as RentalSummary[]),
  ]);

  return (
    <>
      <section className="relative overflow-hidden">
        <div className="shell grid items-center gap-12 py-14 lg:grid-cols-[1.05fr_0.95fr] lg:py-24">
          <div>
            <span className="eyebrow">Douala · Cameroun</span>
            <h1 className="display mt-5 text-4xl sm:text-5xl lg:text-[3.85rem]">
              Des solutions
              <br />
              conçues pour <span className="text-gold-400">durer.</span>
            </h1>
            <p className="mt-6 max-w-xl text-base leading-relaxed text-steel-400">
              Électricité, sanitaire, jardinage, peinture, vente et location de véhicules. Une seule
              équipe pour vos installations, vos espaces verts et votre mobilité — avec des devis
              clairs et des interventions suivies.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link href="/contact" className="btn btn-gold">
                Demander un devis
              </Link>
              <Link href="/location" className="btn btn-outline">
                Réserver un véhicule
              </Link>
            </div>
            <p className="mt-5 text-xs text-steel-400">
              Réponse sous 24h ouvrées · Confirmation écrite avant toute intervention.
            </p>
          </div>

          <div className="relative">
            <div className="card overflow-hidden p-3">
              <Image
                src="/brand/affiche-BIG.png"
                alt="Logo Batik Invest Group"
                width={1024}
                height={1024}
                priority
                className="h-auto w-full rounded-xl"
              />
            </div>
            <div className="card absolute -bottom-6 -left-4 hidden w-56 p-4 sm:block">
              <p className="text-[0.62rem] font-bold uppercase tracking-[0.16em] text-steel-400">
                Urgences techniques
              </p>
              <p className="mt-1 text-2xl font-extrabold text-gold-400">7j/7</p>
              <p className="text-xs text-steel-400">Électricité &amp; sanitaire</p>
            </div>
          </div>
        </div>
      </section>

      <section className="border-y border-white/8 bg-navy-900/40">
        <div className="shell grid grid-cols-2 gap-6 py-8 md:grid-cols-4">
          {[
            { value: "4", label: "pôles de services" },
            { value: `${sales.totalElements + rentals.length}`, label: "véhicules au catalogue" },
            { value: "24h", label: "délai de première réponse" },
//             { value: "XAF", label: "devise et prix affichés" },
          ].map((stat) => (
            <div key={stat.label}>
              <p className="text-2xl font-extrabold text-gold-400 sm:text-3xl">{stat.value}</p>
              <p className="mt-1 text-xs uppercase tracking-[0.1em] text-steel-400">{stat.label}</p>
            </div>
          ))}
        </div>
      </section>

      <section className="shell py-16 lg:py-20">
        <SectionHeading
          eyebrow="Nos prestations"
          title="Quatre expertises, un seul interlocuteur"
          description="Des équipes qualifiées, des interventions propres et des garanties écrites sur chaque chantier."
          action={
            <Link href="/services" className="btn btn-outline">
              Tous les services
            </Link>
          }
        />
        <div className="mt-10 grid gap-5 sm:grid-cols-2 xl:grid-cols-4">
          {services.length === 0 && (
            <p className="text-sm text-steel-400">Le catalogue est momentanément indisponible.</p>
          )}
          {services.map((service) => (
            <ServiceCard key={service.id} service={service} />
          ))}
        </div>
      </section>

      <section className="shell pb-4">
        <SectionHeading
          eyebrow="Mobilité"
          title="Véhicules à vendre"
          description="Chaque fiche est vérifiée : kilométrage, entretien et disponibilité. Essai sur rendez-vous."
          action={
            <Link href="/vente" className="btn btn-outline">
              Voir les annonces
            </Link>
          }
        />
        <div className="mt-10 grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {sales.content.map((vehicle) => (
            <VehicleCard
              key={vehicle.id}
              href={`/vente/${vehicle.id}`}
              image={vehicle.imageUrl}
              alt={`${vehicle.brand} ${vehicle.model}`}
              eyebrow={vehicle.location}
              title={`${vehicle.brand} ${vehicle.model}`}
              specs={[
                String(vehicle.year),
                vehicle.mileageKm ? `${vehicle.mileageKm.toLocaleString("fr-FR")} km` : "Kilométrage n.c.",
                vehicle.transmission === "AUTOMATIQUE" ? "Automatique" : "Manuelle",
              ]}
              priceLabel={vehicle.priceLabel}
              note="Prix TTC, carte grise en sus"
            />
          ))}
        </div>
      </section>

      <section className="shell py-16 lg:py-20">
        <SectionHeading
          eyebrow="Location"
          title="Roulez sans immobiliser votre trésorerie"
          description="Berlines, SUV et minibus, avec ou sans chauffeur. Tarifs à la journée, à la semaine ou au mois."
          action={
            <Link href="/location" className="btn btn-outline">
              Toutes les locations
            </Link>
          }
        />
        <div className="mt-10 grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {rentals.slice(0, 3).map((vehicle) => (
            <VehicleCard
              key={vehicle.id}
              href={`/location/${vehicle.id}`}
              image={vehicle.imageUrl}
              alt={`${vehicle.brand} ${vehicle.model}`}
              eyebrow={vehicle.withDriverAvailable ? "Avec chauffeur" : "Sans chauffeur"}
              title={`${vehicle.brand} ${vehicle.model}`}
              specs={[String(vehicle.year), `${vehicle.seats ?? "—"} places`, vehicle.pickupZone ?? "Douala"]}
              priceLabel={vehicle.dailyRateLabel}
              note={`Caution ${vehicle.depositAmount ? vehicle.depositAmount.toLocaleString("fr-FR") : "—"} XAF · ${vehicle.minDurationDays} jour(s) min.`}
            />
          ))}
        </div>
      </section>

      <section className="shell py-4">
        <div className="card p-8 lg:p-12">
          <SectionHeading
            eyebrow="Notre méthode"
            title="Un processus simple et traçable"
            description="Chaque demande reçoit une référence unique et un historique consultable en ligne."
          />
          <div className="mt-10 grid gap-6 md:grid-cols-2 xl:grid-cols-4">
            {steps.map((step) => (
              <div key={step.number} className="border-t border-white/10 pt-5">
                <p className="text-sm font-extrabold text-gold-400">{step.number}</p>
                <h3 className="mt-3 text-base font-bold text-steel-50">{step.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-steel-400">{step.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="shell py-16">
        <div className="grid gap-6 lg:grid-cols-[1.1fr_0.9fr]">
          <div className="card border-gold-500/25 p-8">
            <span className="badge badge-gold">À retenir</span>
            <h2 className="mt-4 text-2xl font-extrabold text-steel-50">
              Une demande en ligne n&apos;est ni un contrat ni une réservation ferme.
            </h2>
            <p className="mt-3 text-sm leading-relaxed text-steel-400">
              Nous enregistrons votre besoin, vérifions la faisabilité et revenons vers vous avec un devis
              ou une proposition. Seule une confirmation écrite de notre équipe engage les deux parties.
              Les prix et conditions affichés au moment de la demande sont figés dans votre dossier.
            </p>
          </div>
          <div className="card flex flex-col justify-between p-8">
            <div>
              <p className="eyebrow">Parlons de votre projet</p>
              <h2 className="mt-4 text-2xl font-extrabold text-steel-50">Besoin urgent ou devis détaillé ?</h2>
              <p className="mt-3 text-sm leading-relaxed text-steel-400">
                Écrivez-nous : un conseiller reprend votre dossier et vous propose un créneau.
              </p>
            </div>
            <div className="mt-6 flex flex-wrap gap-3">
              <Link href="/contact" className="btn btn-gold">
                Nous écrire
              </Link>
              <a href="tel:+237690000000" className="btn btn-outline">
                 +237 656 510 673
              </a>
            </div>
          </div>
        </div>
      </section>
    </>
  );
}
