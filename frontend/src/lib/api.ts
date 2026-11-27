export const API_BASE = process.env.NEXT_PUBLIC_API_URL ?? "http://127.0.0.1:8083";

export class ApiError extends Error {
  code: string;
  details: string[];
  status: number;

  constructor(message: string, code: string, details: string[], status: number) {
    super(message);
    this.code = code;
    this.details = details;
    this.status = status;
  }
}

type ApiOptions = RequestInit & { token?: string | null };

export async function api<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const { token, headers, ...rest } = options;
  const response = await fetch(`${API_BASE}${path}`, {
    ...rest,
    cache: "no-store",
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
  });

  if (!response.ok) {
    let message = "Une erreur est survenue.";
    let code = "ERROR";
    let details: string[] = [];
    try {
      const body = await response.json();
      message = body.message ?? message;
      code = body.code ?? code;
      details = body.details ?? [];
    } catch {
      // reponse non JSON
    }
    throw new ApiError(message, code, details, response.status);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export function formatMoney(amount?: number, currency = "XAF"): string {
  if (amount === undefined || amount === null) {
    return "Sur demande";
  }
  return `${new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 0 }).format(amount)} ${currency}`;
}

export function formatDate(value?: string): string {
  if (!value) {
    return "—";
  }
  return new Intl.DateTimeFormat("fr-FR", {
    dateStyle: "medium",
    timeStyle: "short",
    timeZone: "Africa/Douala",
  }).format(new Date(value));
}

export function formatDay(value?: string): string {
  if (!value) {
    return "—";
  }
  return new Intl.DateTimeFormat("fr-FR", { dateStyle: "long", timeZone: "Africa/Douala" }).format(
    new Date(value),
  );
}

export const STATUS_LABELS: Record<string, string> = {
  NOUVELLE: "Nouvelle",
  A_QUALIFIER: "À qualifier",
  EN_COURS: "En cours",
  EN_ATTENTE_CLIENT: "En attente client",
  DEVIS_TRANSMIS: "Devis transmis",
  ACCEPTEE: "Acceptée",
  REFUSEE_PERDUE: "Refusée / perdue",
  TERMINEE_CLOTUREE: "Terminée",
  DEMANDE_RECUE: "Demande reçue",
  A_COMPLETER: "À compléter",
  PROPOSITION_ENVOYEE: "Proposition envoyée",
  OPTION_TEMPORAIRE: "Option temporaire",
  CONFIRMEE: "Confirmée",
  RETOURNEE: "Retournée",
  TERMINEE: "Terminée",
  ANNULEE: "Annulée",
  REFUSEE: "Refusée",
  NON_PRESENTATION: "Non-présentation",
  DISPONIBLE: "Disponible",
  RESERVE: "Réservé",
  VENDU: "Vendu",
  RETIRE: "Retiré",
  MAINTENANCE: "Maintenance",
  ARCHIVE: "Archivé",
  BROUILLON: "Brouillon",
  A_VALIDER: "À valider",
  URGENT: "Urgent",
  ELEVE: "Élevé",
  NORMAL: "Normal",
  SERVICE: "Service",
  VEHICULE_VENTE: "Achat véhicule",
  VEHICULE_LOCATION: "Location véhicule",
  PARTENARIAT: "Partenariat",
  AUTRE: "Autre",
  ELECTRICITE: "Électricité",
  SANITAIRE: "Sanitaire",
  JARDINAGE: "Jardinage",
  PEINTURE: "Peinture",
  ESSENCE: "Essence",
  DIESEL: "Diesel",
  HYBRIDE: "Hybride",
  ELECTRIQUE: "Électrique",
  GPL: "GPL",
  INCONNU: "Non précisé",
  MANUELLE: "Manuelle",
  AUTOMATIQUE: "Automatique",
  TELEPHONE: "Téléphone",
  WHATSAPP: "WhatsApp",
  EMAIL: "Email",
  SUCCES: "Succès",
  ECHEC: "Échec",
  SIMULEE: "Simulée",
  ENVOYEE: "Envoyée",
  EN_ATTENTE: "En attente",
};

export function label(value?: string): string {
  if (!value) {
    return "—";
  }
  return STATUS_LABELS[value] ?? value.replaceAll("_", " ").toLowerCase();
}

export function toLocalInput(value?: string): string {
  if (!value) {
    return "";
  }
  const date = new Date(value);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(
    date.getHours(),
  )}:${pad(date.getMinutes())}`;
}
