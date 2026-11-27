import Image from "next/image";
import Link from "next/link";

export function SiteFooter() {
  return (
    <footer className="mt-24 border-t border-white/10 bg-navy-950/80">
      <div className="shell grid gap-10 py-14 md:grid-cols-4">
        <div className="md:col-span-1">
          <Image
            src="/brand/logo-mark.webp"
            alt="Batik Invest Group"
            width={320}
            height={320}
            className="h-14 w-14 rounded-xl object-cover ring-1 ring-white/10"
          />
          <p className="mt-4 text-sm font-extrabold tracking-[0.18em] text-steel-50">BATIK INVEST GROUP</p>
          <p className="mt-2 text-[0.6rem] font-semibold uppercase tracking-[0.3em] text-gold-400">
            Des solutions conçues pour durer
          </p>
          <p className="mt-5 text-sm leading-relaxed text-steel-400">
            Services techniques, vente et location de véhicules au Cameroun. Une équipe unique pour vos
            installations, vos espaces et votre mobilité.
          </p>
        </div>

        <div>
          <p className="text-xs font-bold uppercase tracking-[0.16em] text-steel-50">Services</p>
          <ul className="mt-4 space-y-2 text-sm text-steel-400">
            <li><Link className="hover:text-gold-300" href="/services/electricite">Électricité</Link></li>
            <li><Link className="hover:text-gold-300" href="/services/sanitaire">Sanitaire</Link></li>
            <li><Link className="hover:text-gold-300" href="/services/jardinage">Jardinage</Link></li>
            <li><Link className="hover:text-gold-300" href="/services/peinture">Peinture</Link></li>
          </ul>
        </div>

        <div>
          <p className="text-xs font-bold uppercase tracking-[0.16em] text-steel-50">Véhicules</p>
          <ul className="mt-4 space-y-2 text-sm text-steel-400">
            <li><Link className="hover:text-gold-300" href="/vente">Véhicules à vendre</Link></li>
            <li><Link className="hover:text-gold-300" href="/location">Location avec ou sans chauffeur</Link></li>
            <li><Link className="hover:text-gold-300" href="/suivi">Suivre une demande</Link></li>
            <li><Link className="hover:text-gold-300" href="/admin/login">Espace équipe</Link></li>
          </ul>
        </div>

        <div>
          <p className="text-xs font-bold uppercase tracking-[0.16em] text-steel-50">Contact</p>
          <ul className="mt-4 space-y-2 text-sm text-steel-400">
            <li>Douala, Cameroun</li>
            <li><a className="hover:text-gold-300" href="tel:+237690000000"> +237 656 510 673</a></li>
            <li><a className="hover:text-gold-300" href="tel:+237690000000"> +237 651 611 996</a></li>
            <li><a className="hover:text-gold-300" href="mailto:contact@batikinvest.cm">contact@batikinvest.cm</a></li>
//             <li>Lun–Sam, 8h–18h</li>
          </ul>
        </div>
      </div>

      <div className="shell flex flex-col gap-3 border-t border-white/8 py-6 text-xs text-steel-400 md:items-center md:justify-between">
        <p>© {new Date().getFullYear()} Batik Invest Group. Tous droits réservés.</p>
      </div>
    </footer>
  );
}
