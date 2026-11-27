import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: {
    default: "Batik Invest Group — Des solutions conçues pour durer",
    template: "%s | Batik Invest Group",
  },
  description:
    "Électricité, sanitaire, jardinage, peinture, vente et location de véhicules au Cameroun. Demandez un devis, suivez votre dossier, parlez à un conseiller.",
  metadataBase: new URL("http://localhost:3000"),
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="fr">
      <body>{children}</body>
    </html>
  );
}
