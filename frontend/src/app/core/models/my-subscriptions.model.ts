import type { OfferAssignmentStatus } from './offer-assignment.model';
import type { SubscriptionSummary } from './client-subscriptions.model';

export interface MyFormationAccess {
  id: string;
  formationId: string;
  title: string;
  accessDurationMonths: number;
  startsAt: string | null;
  expiresAt: string | null;
  status: OfferAssignmentStatus;
  expiresSoon: boolean;
}

export interface MyOfferSubscription {
  id: string;
  offerName: string;
  offerDescription: string;
  price: number;
  currency: string;
  coachingIncluded: boolean;
  coachingSessions: number;
  coachingDescription: string;
  assignedAt: string;
  activatedAt: string | null;
  status: OfferAssignmentStatus;
  formations: MyFormationAccess[];
}

export interface MySubscriptionsResponse {
  evaluatedAt: string;
  expiringSoonThresholdDays: number;
  summary: SubscriptionSummary;
  subscriptions: MyOfferSubscription[];
}