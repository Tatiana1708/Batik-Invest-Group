"use client";

import Image from "next/image";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useState } from "react";

const links = [
  { href: "/", label: "Accueil" },
  { href: "/services", label: "Services" },
  { href: "/vente", label: "Vente" },
  { href: "/location", label: "Location" },
  { href: "/suivi", label: "Suivi" },
  { href: "/contact", label: "Contact" },
];

export function SiteHeader() {
  const pathname = usePathname();
  const [open, setOpen] = useState(false);

  return (
    <header className="sticky top-0 z-40 border-b border-white/10 bg-navy-950/85 backdrop-blur-md">
      <div className="shell flex h-[72px] items-center justify-between gap-4">
        <Link href="/" className="flex items-center gap-3" onClick={() => setOpen(false)}>
          <Image
            src="/brand/logo-mark.webp"
            alt="Batik Invest Group"
            width={320}
            height={320}
            priority
            className="h-11 w-11 rounded-lg object-cover ring-1 ring-white/15"
          />
          <span className="leading-tight">
            <span className="block text-[0.95rem] font-extrabold tracking-[0.12em] text-steel-50">
              BATIK INVEST
            </span>
            <span className="block text-[0.58rem] font-semibold tracking-[0.32em] text-gold-400">
              GROUP
            </span>
          </span>
        </Link>

        <nav className="hidden items-center gap-1 lg:flex">
          {links.map((link) => {
            const active = pathname === link.href || pathname.startsWith(`${link.href}/`);
            return (
              <Link
                key={link.href}
                href={link.href}
                className={`rounded-full px-4 py-2 text-sm font-semibold transition-colors ${
                  active ? "bg-white/8 text-gold-300" : "text-steel-200 hover:text-gold-300"
                }`}
              >
                {link.label}
              </Link>
            );
          })}
        </nav>

        <div className="hidden items-center gap-3 lg:flex">
          <Link href="/contact" className="btn btn-gold">
            Demander un devis
          </Link>
        </div>

        <button
          type="button"
          className="grid h-10 w-10 place-items-center rounded-lg border border-white/15 text-steel-100 lg:hidden"
          onClick={() => setOpen((value) => !value)}
          aria-label="Ouvrir le menu"
          aria-expanded={open}
        >
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" aria-hidden="true">
            {open ? (
              <path d="m6 6 12 12M18 6 6 18" stroke="currentColor" strokeWidth="1.8" />
            ) : (
              <path d="M4 7h16M4 12h16M4 17h16" stroke="currentColor" strokeWidth="1.8" />
            )}
          </svg>
        </button>
      </div>

      {open && (
        <div className="border-t border-white/10 bg-navy-950/98 lg:hidden">
          <div className="shell flex flex-col gap-1 py-4">
            {links.map((link) => (
              <Link
                key={link.href}
                href={link.href}
                onClick={() => setOpen(false)}
                className="rounded-lg px-3 py-2.5 text-sm font-semibold text-steel-200 hover:bg-white/5 hover:text-gold-300"
              >
                {link.label}
              </Link>
            ))}

            <Link href="/contact" onClick={() => setOpen(false)} className="btn btn-gold mt-2">
              Demander un devis
            </Link>
          </div>
        </div>
      )}
    </header>
  );
}
