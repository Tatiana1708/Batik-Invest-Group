import Image from "next/image";
import Link from "next/link";

export function VehicleCard({
  href,
  image,
  alt,
  eyebrow,
  title,
  specs,
  priceLabel,
  note,
}: {
  href: string;
  image?: string;
  alt: string;
  eyebrow?: string;
  title: string;
  specs: string[];
  priceLabel: string;
  note?: string;
}) {
  return (
    <Link
      href={href}
      className="card group flex flex-col overflow-hidden transition duration-300 hover:-translate-y-1 hover:border-gold-500/40"
    >
      <div className="relative aspect-[4/3] overflow-hidden bg-navy-900">
        <Image
          src={image ?? "/images/vehicles/suv.jpg"}
          alt={alt}
          fill
          sizes="(max-width: 768px) 100vw, 33vw"
          className="object-cover transition duration-500 group-hover:scale-105"
        />
        {eyebrow && <span className="badge absolute left-3 top-3 bg-navy-950/85">{eyebrow}</span>}
      </div>
      <div className="flex flex-1 flex-col p-5">
        <h3 className="text-lg font-bold text-steel-50">{title}</h3>
        <p className="mt-1 text-sm text-steel-400">{specs.join(" · ")}</p>
        <div className="mt-auto pt-4">
          <p className="text-base font-extrabold text-gold-400">{priceLabel}</p>
          {note && <p className="mt-1 text-xs text-steel-400">{note}</p>}
        </div>
      </div>
    </Link>
  );
}
