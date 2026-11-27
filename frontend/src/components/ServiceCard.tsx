import Image from "next/image";
import Link from "next/link";
import type { ServiceDto } from "@/lib/types";
import { label } from "@/lib/api";

export function ServiceCard({ service }: { service: ServiceDto }) {
  return (
    <Link
      href={`/services/${service.slug}`}
      className="card group flex flex-col overflow-hidden transition duration-300 hover:-translate-y-1 hover:border-gold-500/40"
    >
      <div className="relative aspect-[4/3] overflow-hidden bg-navy-900">
        <Image
          src={service.imageUrl ?? "/images/services/electricite.jpg"}
          alt={service.title}
          fill
          sizes="(max-width: 768px) 100vw, (max-width: 1280px) 50vw, 25vw"
          className="object-cover transition duration-500 group-hover:scale-105"
        />
        <span className="badge absolute left-3 top-3 bg-navy-950/80">{label(service.category)}</span>
      </div>
      <div className="flex flex-1 flex-col p-5">
        <h3 className="text-lg font-bold text-steel-50">{service.title}</h3>
        <p className="mt-2 flex-1 text-sm leading-relaxed text-steel-400">{service.shortDescription}</p>
        <span className="mt-4 text-xs font-bold uppercase tracking-[0.14em] text-gold-400">
          Découvrir la prestation →
        </span>
      </div>
    </Link>
  );
}
