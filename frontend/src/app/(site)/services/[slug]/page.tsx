import Image from "next/image";
import Link from "next/link";
import { notFound } from "next/navigation";
import { RequestForm } from "@/components/RequestForm";
import { api, label } from "@/lib/api";
import type { ServiceDto } from "@/lib/types";

export const dynamic = "force-dynamic";

export default async function ServiceDetailPage({ params }: { params: Promise<{ slug: string }> }) {
  const { slug } = await params;
  let service: ServiceDto;
  try {
    service = await api<ServiceDto>(`/api/public/services/${slug}`);
  } catch {
    notFound();
  }

  return (
    <div className="shell py-10 lg:py-16">
      <nav className="text-xs text-steel-400">
        <Link href="/services" className="hover:text-gold-300">
          Services
        </Link>
        <span className="mx-2">/</span>
        <span className="text-steel-200">{service.title}</span>
      </nav>

      <div className="mt-6 grid gap-10 lg:grid-cols-[1.5fr_1fr]">
        <div>
          <div className="relative aspect-[16/9] overflow-hidden rounded-2xl border border-white/10 bg-navy-900">
            <Image
              src={service.imageUrl ?? "/images/services/electricite.jpg"}
              alt={service.title}
              fill
              priority
              sizes="(max-width: 1024px) 100vw, 60vw"
              className="object-cover"
            />
            <span className="badge badge-gold absolute left-4 top-4">{label(service.category)}</span>
          </div>

          <h1 className="mt-7 text-3xl font-extrabold text-steel-50 sm:text-4xl">{service.title}</h1>
          <p className="mt-4 text-base leading-relaxed text-steel-400">{service.shortDescription}</p>

          <div className="prose-dark mt-6 space-y-4">
            {service.description.split("\n").map((paragraph) => (
              <p key={paragraph}>{paragraph}</p>
            ))}
          </div>

          {service.benefits.length > 0 && (
            <div className="mt-8">
              <h2 className="text-lg font-bold text-steel-50">Ce que vous obtenez</h2>
              <ul className="mt-4 grid gap-3 sm:grid-cols-2">
                {service.benefits.map((benefit) => (
                  <li key={benefit} className="flex items-start gap-3 text-sm text-steel-200">
                    <span className="mt-0.5 grid h-5 w-5 shrink-0 place-items-center rounded-full bg-gold-500/15 text-[0.65rem] text-gold-300">
                      ✓
                    </span>
                    {benefit}
                  </li>
                ))}
              </ul>
            </div>
          )}

          <div className="mt-8 grid gap-4 sm:grid-cols-2">
            {service.zones.length > 0 && (
              <div className="card-flat p-5">
                <p className="label">Zones d&apos;intervention</p>
                <ul className="space-y-1 text-sm text-steel-200">
                  {service.zones.map((zone) => (
                    <li key={zone}>{zone}</li>
                  ))}
                </ul>
              </div>
            )}
            {service.warranty && (
              <div className="card-flat p-5">
                <p className="label">Garantie</p>
                <p className="text-sm text-steel-200">{service.warranty}</p>
              </div>
            )}
          </div>

          {service.conditions && (
            <div className="mt-4 rounded-xl border border-gold-500/25 bg-gold-500/8 p-5">
              <p className="label text-gold-300">Conditions</p>
              <p className="text-sm text-steel-200">{service.conditions}</p>
            </div>
          )}
        </div>

        <aside className="lg:sticky lg:top-24 lg:self-start">
          <RequestForm
            type="SERVICE"
            serviceOfferId={service.id}
            sourcePage={`/services/${service.slug}`}
            title="Demander cette prestation"
            description="Un conseiller vous rappelle pour préciser le besoin, la visite technique et le devis."
          />
        </aside>
      </div>
    </div>
  );
}
