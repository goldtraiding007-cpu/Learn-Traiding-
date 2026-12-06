import type { UserResponse } from './user.model';
import type { OfferAssignmentResponse } from './offer-assignment.model';

export interface SubscriptionSummary {
  totalOffers: number;
  pendingOffers: number;
  activeOffers: number;
  expiredOffers: number;

  totalFormationAccesses: number;
  pendingFormationAccesses: number;
  activeFormationAccesses: number;
  expiredFormationAccesses: number;
  expiringSoonFormationAccesses: number;
}

export interface ClientSubscriptionsResponse {
  client: UserResponse;
  evaluatedAt: string;
  expiringSoonThresholdDays: number;
  summary: SubscriptionSummary;
  assignments: OfferAssignmentResponse[];
}