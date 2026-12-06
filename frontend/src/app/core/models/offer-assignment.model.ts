export type OfferAssignmentStatus =
  | 'PENDING_ACTIVATION'
  | 'ACTIVE'
  | 'EXPIRED';

export interface AssignmentFormationRequest {
  formationId: string;
  accessDurationMonths: number;
}

export interface AssignOfferRequest {
  offerId: string;
  formations: AssignmentFormationRequest[];
}

export interface AssignmentFormationResponse {
  id: string;
  formationId: string;
  title: string;
  accessDurationMonths: number;
  startsAt: string | null;
  expiresAt: string | null;
  active: boolean;
  status: OfferAssignmentStatus;
  expiresSoon: boolean;
}

export interface OfferAssignmentResponse {
  id: string;
  clientId: string;
  sourceOfferId: string;
  offerName: string;
  offerDescription: string;
  price: number;
  currency: string;
  coachingIncluded: boolean;
  coachingSessions: number;
  coachingDescription: string;
  assignedById: string;
  assignedAt: string;
  activatedAt: string | null;
  status: OfferAssignmentStatus;
  formations: AssignmentFormationResponse[];
}

export interface OfferAssignmentSelection {
  request: AssignOfferRequest | null;
  valid: boolean;
  loading: boolean;
}