export type RequestStatus =
  | "NOUVELLE"
  | "A_QUALIFIER"
  | "EN_COURS"
  | "EN_ATTENTE_CLIENT"
  | "DEVIS_TRANSMIS"
  | "ACCEPTEE"
  | "REFUSEE_PERDUE"
  | "TERMINEE_CLOTUREE";

export type RequestType = "SERVICE" | "VEHICULE_VENTE" | "VEHICULE_LOCATION" | "PARTENARIAT" | "AUTRE";
export type RequestPriority = "URGENT" | "ELEVE" | "NORMAL";
export type ContactPreference = "TELEPHONE" | "WHATSAPP" | "EMAIL";
export type ServiceCategory = "ELECTRICITE" | "SANITAIRE" | "JARDINAGE" | "PEINTURE";
export type FuelType = "ESSENCE" | "DIESEL" | "HYBRIDE" | "ELECTRIQUE" | "GPL" | "INCONNU";
export type TransmissionType = "MANUELLE" | "AUTOMATIQUE" | "INCONNU";
export type VehicleStatus = "DISPONIBLE" | "RESERVE" | "VENDU" | "RETIRE" | "MAINTENANCE" | "ARCHIVE";
export type SaleOfferStatus = "BROUILLON" | "A_VALIDER" | "DISPONIBLE" | "RESERVE" | "VENDU" | "RETIRE" | "ARCHIVE";
export type ReservationStatus =
  | "DEMANDE_RECUE"
  | "A_COMPLETER"
  | "PROPOSITION_ENVOYEE"
  | "OPTION_TEMPORAIRE"
  | "CONFIRMEE"
  | "EN_COURS"
  | "RETOURNEE"
  | "TERMINEE"
  | "ANNULEE"
  | "REFUSEE"
  | "NON_PRESENTATION";

export interface ServiceDto {
  id: number;
  slug: string;
  category: ServiceCategory;
  title: string;
  shortDescription: string;
  description: string;
  benefits: string[];
  zones: string[];
  warranty?: string;
  conditions?: string;
  imageUrl?: string;
  displayOrder: number;
  published: boolean;
}

export interface SaleSummary {
  id: number;
  vehicleId: number;
  brand: string;
  model: string;
  year: number;
  mileageKm?: number;
  fuel: FuelType;
  transmission: TransmissionType;
  seats?: number;
  priceAmount?: number;
  currency: string;
  priceOnRequest: boolean;
  priceLabel: string;
  imageUrl?: string;
  location?: string;
  lastVerifiedAt?: string;
}

export interface SaleDetail extends SaleSummary {
  description?: string;
  images: string[];
  validUntil?: string;
  conditions?: string;
}

export interface RentalSummary {
  id: number;
  vehicleId: number;
  brand: string;
  model: string;
  year: number;
  seats?: number;
  fuel: FuelType;
  transmission: TransmissionType;
  dailyRate?: number;
  weeklyRate?: number;
  monthlyRate?: number;
  currency: string;
  rateOnRequest: boolean;
  dailyRateLabel: string;
  depositAmount?: number;
  minDurationDays: number;
  kmIncluded?: number;
  withDriverAvailable: boolean;
  pickupZone?: string;
  imageUrl?: string;
}

export interface RentalDetail extends RentalSummary {
  description?: string;
  images: string[];
  conditions?: string;
  validUntil?: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface CreatedRequest {
  id: number;
  reference: string;
  type: RequestType;
  status: RequestStatus;
  priority: RequestPriority;
  createdAt: string;
  possibleDuplicates: string[];
  nextSteps: string;
}

export interface TrackingEntry {
  status: RequestStatus;
  at: string;
  note?: string;
}

export interface Tracking {
  reference: string;
  type: RequestType;
  status: RequestStatus;
  priority: RequestPriority;
  subject: string;
  desiredStart?: string;
  desiredEnd?: string;
  createdAt: string;
  updatedAt: string;
  timeline: TrackingEntry[];
}

export interface ConflictDto {
  kind: string;
  id: number;
  label: string;
  startAt: string;
  endAt: string;
  status?: string;
}

export interface AvailabilityResponse {
  available: boolean;
  message: string;
  priceLabel: string;
  estimatedTotal?: number;
  currency: string;
  conflicts: ConflictDto[];
}

export interface UserDto {
  id: number;
  fullName: string;
  email: string;
  role: string;
  active: boolean;
  lastLoginAt?: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresInMinutes: number;
  user: UserDto;
}

export interface RequestSummary {
  id: number;
  reference: string;
  type: RequestType;
  status: RequestStatus;
  priority: RequestPriority;
  fullName: string;
  phone: string;
  email?: string;
  subject: string;
  city?: string;
  district?: string;
  createdAt: string;
  firstResponseAt?: string;
  assignedToId?: number;
  assignedToName?: string;
}

export interface NoteDto {
  id: number;
  authorName: string;
  body: string;
  internal: boolean;
  createdAt: string;
}

export interface HistoryDto {
  fromStatus?: RequestStatus;
  toStatus: RequestStatus;
  changedBy: string;
  note?: string;
  createdAt: string;
}

export interface AttachmentDto {
  id: number;
  fileName: string;
  contentType: string;
  sizeBytes: number;
  createdAt: string;
}

export interface RequestDetail {
  id: number;
  reference: string;
  type: RequestType;
  channel: string;
  fullName: string;
  phone: string;
  email?: string;
  contactPreference: ContactPreference;
  message?: string;
  region?: string;
  city?: string;
  district?: string;
  landmark?: string;
  serviceOfferId?: number;
  serviceTitle?: string;
  serviceCategory?: ServiceCategory;
  saleOfferId?: number;
  saleOfferLabel?: string;
  rentalOfferId?: number;
  rentalOfferLabel?: string;
  vehicleId?: number;
  vehicleLabel?: string;
  desiredStart?: string;
  desiredEnd?: string;
  withDriver?: boolean;
  budgetAmount?: number;
  budgetCurrency?: string;
  priority: RequestPriority;
  status: RequestStatus;
  assignedToId?: number;
  assignedToName?: string;
  sourcePage?: string;
  consentVersion: string;
  firstResponseAt?: string;
  createdAt: string;
  updatedAt: string;
  snapshotPriceAmount?: number;
  snapshotCurrency?: string;
  snapshotLabel?: string;
  snapshotConditions?: string;
  notes: NoteDto[];
  history: HistoryDto[];
  attachments: AttachmentDto[];
  allowedNextStatuses: RequestStatus[];
}

export interface SaleOfferAdmin {
  id: number;
  priceAmount?: number;
  currency: string;
  priceOnRequest: boolean;
  status: SaleOfferStatus;
  published: boolean;
  publishedAt?: string;
  validUntil?: string;
  conditions?: string;
}

export interface RentalOfferAdmin {
  id: number;
  dailyRate?: number;
  weeklyRate?: number;
  monthlyRate?: number;
  currency: string;
  rateOnRequest: boolean;
  depositAmount?: number;
  minDurationDays: number;
  kmIncluded?: number;
  withDriverAvailable: boolean;
  pickupZone?: string;
  conditions?: string;
  validUntil?: string;
  published: boolean;
}

export interface AdminVehicle {
  id: number;
  internalReference: string;
  brand: string;
  model: string;
  year: number;
  mileageKm?: number;
  fuel: FuelType;
  transmission: TransmissionType;
  seats?: number;
  description?: string;
  ownerType: string;
  status: VehicleStatus;
  lastVerifiedAt?: string;
  location?: string;
  imageUrls: string[];
  saleOffer?: SaleOfferAdmin;
  rentalOffer?: RentalOfferAdmin;
  createdAt: string;
}

export interface ReservationDto {
  id: number;
  vehicleId: number;
  vehicleLabel: string;
  rentalOfferId?: number;
  requestId?: number;
  requestReference?: string;
  startAt: string;
  endAt: string;
  status: ReservationStatus;
  agreedPriceAmount?: number;
  currency: string;
  createdByName: string;
  notes?: string;
  overrideReason?: string;
  optionExpiresAt?: string;
  createdAt: string;
  conflicts: ConflictDto[];
}

export interface UnavailabilityDto {
  id: number;
  vehicleId: number;
  vehicleLabel: string;
  startAt: string;
  endAt: string;
  reason: string;
  createdByName: string;
  createdAt: string;
}

export interface CountByLabel {
  key: string;
  label: string;
  count: number;
}

export interface UpcomingRental {
  id: number;
  vehicleLabel: string;
  startAt: string;
  endAt: string;
  status: string;
  requestReference?: string;
}

export interface Dashboard {
  totalRequests: number;
  newRequests: number;
  unassignedRequests: number;
  overdueRequests: number;
  requestsLast7Days: number;
  publishedSaleOffers: number;
  publishedRentalOffers: number;
  publishedServices: number;
  upcomingConfirmedRentals: number;
  unverifiedListings: number;
  immobilizedVehicles: number;
  failedNotifications: number;
  byStatus: CountByLabel[];
  byType: CountByLabel[];
  byService: CountByLabel[];
  upcomingRentals: UpcomingRental[];
  recentRequests: RequestSummary[];
}

export interface AuditEntry {
  id: number;
  actor: string;
  action: string;
  entityType: string;
  entityId?: string;
  details?: string;
  result: string;
  createdAt: string;
}

export interface NotificationEntry {
  id: number;
  channel: string;
  recipient: string;
  template: string;
  requestReference?: string;
  status: string;
  errorMessage?: string;
  createdAt: string;
}
