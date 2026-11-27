import { label } from "@/lib/api";

const GREEN = new Set(["ACCEPTEE", "CONFIRMEE", "DISPONIBLE", "TERMINEE", "TERMINEE_CLOTUREE", "ENVOYEE", "SUCCES"]);
const BLUE = new Set(["EN_COURS", "EN_ATTENTE_CLIENT", "OPTION_TEMPORAIRE", "PROPOSITION_ENVOYEE", "RESERVE", "SIMULEE"]);
const RED = new Set(["REFUSEE_PERDUE", "REFUSEE", "ANNULEE", "NON_PRESENTATION", "ECHEC", "MAINTENANCE", "RETIRE"]);
const GOLD = new Set(["NOUVELLE", "URGENT", "ELEVE", "DEVIS_TRANSMIS", "A_QUALIFIER", "A_VALIDER", "DEMANDE_RECUE"]);

export function StatusBadge({ value }: { value?: string }) {
  let tone = "";
  if (value && GREEN.has(value)) tone = "badge-green";
  if (value && BLUE.has(value)) tone = "badge-blue";
  if (value && RED.has(value)) tone = "badge-red";
  if (value && GOLD.has(value)) tone = "badge-gold";
  return <span className={`badge ${tone}`}>{label(value)}</span>;
}
