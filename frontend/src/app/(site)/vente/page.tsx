import Link from "next/link";
import { SectionHeading } from "@/components/SectionHeading";
import { VehicleCard } from "@/components/VehicleCard";
import { api } from "@/lib/api";
import type { PageResponse, SaleSummary } from "@/lib/types";

export const dynamic = "force-dynamic";

export const metadata = { title: "Véhicules à vendre" };

type SearchParams = Record<string, string | string[] | undefined>;

function pick(params: SearchParams, key: string): string {
  const value = params[key];
  return Array.isArray(value) ? value[0] ?? "" : value ?? "";
}

function pageUrl(params: SearchParams, page: number): string {
  const query = new URLSearchParams();
  for (const key of ["q", "brand", "fuel", "transmission", "yearMin", "yearMax", "priceMin", "priceMax"]) {
    const value = pick(params, key);
    if (value) query.set(key, value);
  }
  query.set("page", String(page));
  return `/vente?${query.toString()}`;
}

export default async function SalePage({ searchParams }: { searchParams: Promise<SearchParams> }) {
  const params = await searchParams;
  const query = new URLSearchParams();
  for (const key of ["q", "brand", "fuel", "transmission", "yearMin", "yearMax", "priceMin", "priceMax"]) {
    const value = pick(params, key);
    if (value) query.set(key, value);
  }
  query.set("size", "12");
  query.set("page", pick(params, "page") || "0");

  let results: PageResponse<SaleSummary> = {
    content: [],
    page: 0,
    size: 12,
    totalElements: 0,
    totalPages: 0,
  };
  try {
    results = await api<PageResponse<SaleSummary>>(`/api/public/vehicles/sale?${query.toString()}`);
  } catch {
    results = { content: [], page: 0, size: 12, totalElements: 0, totalPages: 0 };
  }

  return (
    <div className="shell py-14 lg:py-20">
      <SectionHeading
        eyebrow="Vente"
        title="Des véhicules vérifiés, prêts à rouler"
        description="Chaque annonce publiée correspond à un véhicule disponible, avec kilométrage et prix contrôlés. Visite et essai sur rendez-vous à Douala."
      />

      <form method="get" className="card mt-10 grid gap-4 p-5 md:grid-cols-2 xl:grid-cols-4">
        <div className="xl:col-span-2">
          <label className="label" htmlFor="q">Recherche</label>
          <input id="q" name="q" defaultValue={pick(params, "q")} className="input" placeholder="Marque ou modèle" />
        </div>
        <div>
          <label className="label" htmlFor="brand">Marque</label>
          <input id="brand" name="brand" defaultValue={pick(params, "brand")} className="input" placeholder="Toyota" />
        </div>
        <div>
          <label className="label" htmlFor="fuel">Carburant</label>
          <select id="fuel" name="fuel" defaultValue={pick(params, "fuel")} className="input">
            <option value="">Tous</option>
            <option value="ESSENCE">Essence</option>
            <option value="DIESEL">Diesel</option>
            <option value="HYBRIDE">Hybride</option>
            <option value="ELECTRIQUE">Électrique</option>
            <option value="GPL">GPL</option>
          </select>
        </div>
        <div>
          <label className="label" htmlFor="transmission">Boîte</label>
          <select id="transmission" name="transmission" defaultValue={pick(params, "transmission")} className="input">
            <option value="">Toutes</option>
            <option value="MANUELLE">Manuelle</option>
            <option value="AUTOMATIQUE">Automatique</option>
          </select>
        </div>
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label" htmlFor="yearMin">Année min.</label>
            <input id="yearMin" name="yearMin" type="number" min={1950} max={2100} defaultValue={pick(params, "yearMin")} className="input" />
          </div>
          <div>
            <label className="label" htmlFor="yearMax">Année max.</label>
            <input id="yearMax" name="yearMax" type="number" min={1950} max={2100} defaultValue={pick(params, "yearMax")} className="input" />
          </div>
        </div>
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label" htmlFor="priceMin">Prix min. (XAF)</label>
            <input id="priceMin" name="priceMin" type="number" min={0} step={100000} defaultValue={pick(params, "priceMin")} className="input" />
          </div>
          <div>
            <label className="label" htmlFor="priceMax">Prix max. (XAF)</label>
            <input id="priceMax" name="priceMax" type="number" min={0} step={100000} defaultValue={pick(params, "priceMax")} className="input" />
          </div>
        </div>
        <div className="flex items-end gap-3 md:col-span-2 xl:col-span-4">
          <button type="submit" className="btn btn-gold">
            Filtrer
          </button>
          <Link href="/vente" className="btn btn-outline">
            Réinitialiser
          </Link>
          <span className="ml-auto text-xs text-steel-400">
            {results.totalElements} véhicule{results.totalElements > 1 ? "s" : ""} disponible
            {results.totalElements > 1 ? "s" : ""}
          </span>
        </div>
      </form>

      <div className="mt-8 grid gap-5 md:grid-cols-2 xl:grid-cols-3">
        {results.content.map((vehicle) => (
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
              vehicle.fuel === "DIESEL" ? "Diesel" : vehicle.fuel === "ESSENCE" ? "Essence" : "Hybride",
            ]}
            priceLabel={vehicle.priceLabel}
          />
        ))}
      </div>

      {results.content.length === 0 && (
        <div className="mt-10 rounded-xl border border-white/10 bg-white/5 p-8 text-sm text-steel-400">
          Aucun véhicule ne correspond à ces critères. Élargissez la recherche ou{" "}
          <Link href="/contact" className="link-gold">
            dites-nous ce que vous cherchez
          </Link>
          .
        </div>
      )}

      {results.totalPages > 1 && (
        <div className="mt-10 flex items-center justify-center gap-3">
          {results.page > 0 && (
            <Link href={pageUrl(params, results.page - 1)} className="btn btn-outline">
              Précédent
            </Link>
          )}
          <span className="text-xs text-steel-400">
            Page {results.page + 1} / {results.totalPages}
          </span>
          {results.page + 1 < results.totalPages && (
            <Link href={pageUrl(params, results.page + 1)} className="btn btn-outline">
              Suivant
            </Link>
          )}
        </div>
      )}
    </div>
  );
}
