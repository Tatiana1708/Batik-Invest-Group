import { SectionHeading } from "@/components/SectionHeading";
import { TrackingForm } from "@/components/TrackingForm";

export const metadata = { title: "Suivre ma demande" };

export default function TrackingPage() {
  return (
    <div className="shell max-w-3xl py-14 lg:py-20">
      <SectionHeading
        eyebrow="Suivi"
        title="Où en est ma demande ?"
        description="Saisissez la référence reçue lors de l'envoi. Vous verrez le statut actuel et les étapes validées par notre équipe."
      />
      <div className="mt-10">
        <TrackingForm />
      </div>
      <p className="mt-6 text-xs leading-relaxed text-steel-400">
        Les notes internes ne sont jamais affichées ici. Si vous avez perdu votre référence, contactez-nous
        en précisant votre nom et votre numéro de téléphone.
      </p>
    </div>
  );
}
