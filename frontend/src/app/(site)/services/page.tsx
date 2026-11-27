import Link from "next/link";
import { ServiceCard } from "@/components/ServiceCard";
import { SectionHeading } from "@/components/SectionHeading";
import { api } from "@/lib/api";
import type { ServiceDto } from "@/lib/types";

export const dynamic = "force-dynamic";

export const metadata = { title: "Nos services" };

export default async function ServicesPage() {
  let services: ServiceDto[] = [];
  try {
    services = await api<ServiceDto[]>("/api/public/services");
  } catch {
    services = [];
  }

  return (
    <div className="shell py-14 lg:py-20">
      <SectionHeading
        eyebrow="Prestations"
        title="Des experts pour vos installations et vos espaces"
        description="Électricité, sanitaire, jardinage et peinture : nous intervenons à Douala et dans les villes voisines, avec devis préalable et garantie écrite."
      />

      <div className="mt-10 grid gap-5 sm:grid-cols-2 xl:grid-cols-4">
        {services.map((service) => (
          <ServiceCard key={service.id} service={service} />
        ))}
      </div>

      {services.length === 0 && (
        <p className="mt-10 rounded-lg border border-white/10 bg-white/5 p-6 text-sm text-steel-400">
          Le catalogue est momentanément indisponible. Contactez-nous directement pour un devis.
        </p>
      )}

      <div className="card mt-14 flex flex-col items-start justify-between gap-6 p-8 md:flex-row md:items-center">
        <div>
          <h2 className="text-xl font-bold text-steel-50">Un besoin qui sort du cadre ?</h2>
          <p className="mt-2 text-sm text-steel-400">
            Décrivez-le nous : nous étudions aussi les projets sur mesure et les interventions en province.
          </p>
        </div>
        <Link href="/contact" className="btn btn-gold">
          Demander une étude
        </Link>
      </div>
    </div>
  );
}
