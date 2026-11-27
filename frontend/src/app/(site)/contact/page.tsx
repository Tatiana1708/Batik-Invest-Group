import { RequestForm } from "@/components/RequestForm";
import { SectionHeading } from "@/components/SectionHeading";

export const metadata = { title: "Contact" };

const channels = [
  { label: "Téléphone", value: "+237 651 611 996", href: "tel:+237690000000", note: "Lun–Sam, 8h–18h" },
  { label: "WhatsApp", value: "+237 656 510 673", href: "https://wa.me/237690000000", note: "Réponse rapide en journée" },
  { label: "Email", value: "contact@batikinvest.cm", href: "mailto:contact@batikinvest.cm", note: "Réponse sous 24h ouvrées" },
];

export default function ContactPage() {
  return (
    <div className="shell py-14 lg:py-20">
      <SectionHeading
        eyebrow="Contact"
        title="Parlons de votre besoin"
        description="Un projet, une urgence, une demande de partenariat ? Écrivez-nous ou appelez directement : nous qualifions votre demande et revenons vers vous rapidement."
      />

      <div className="mt-10 grid gap-8 lg:grid-cols-[0.9fr_1.1fr]">
        <div className="space-y-4">
          {channels.map((channel) => (
            <a key={channel.label} href={channel.href} className="card block p-5 transition hover:border-gold-500/40">
              <p className="text-[0.62rem] font-bold uppercase tracking-[0.16em] text-steel-400">{channel.label}</p>
              <p className="mt-1 text-lg font-bold text-steel-50">{channel.value}</p>
              <p className="mt-1 text-xs text-steel-400">{channel.note}</p>
            </a>
          ))}

          <div className="card p-5">
            <p className="text-[0.62rem] font-bold uppercase tracking-[0.16em] text-steel-400">Bureaux</p>
            <p className="mt-1 text-lg font-bold text-steel-50">Douala, Cameroun</p>
            <p className="mt-1 text-xs text-steel-400">
              Akwa · rendez-vous sur confirmation. Interventions à Douala, Yaoundé et environs.
            </p>
          </div>

          <div className="rounded-xl border border-gold-500/25 bg-gold-500/8 p-5 text-xs leading-relaxed text-gold-100">
            Pour une demande de service, d&apos;achat ou de location, utilisez le formulaire : votre dossier
            reçoit une référence unique et un suivi en ligne. Les demandes urgentes sont priorisées.
          </div>
        </div>

        <RequestForm
          type="AUTRE"
          typeChoices={["AUTRE", "PARTENARIAT"]}
          sourcePage="/contact"
          title="Écrire à l'équipe"
          description="Décrivez votre demande. Si vous cherchez un service ou un véhicule précis, les pages dédiées permettent un traitement plus rapide."
        />
      </div>
    </div>
  );
}
