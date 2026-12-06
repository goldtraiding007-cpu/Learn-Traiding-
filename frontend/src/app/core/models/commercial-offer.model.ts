import type { FormationLevel } from './formation-requirements.model';
import type { FormationStatus } from './formation.model';

export interface OfferFormationRequest {
  formationId: string;
  accessDurationMonths: number;
}

export interface CommercialOfferRequest {
  name: string;
  description: string;
  price: number;
  coachingIncluded: boolean;
  coachingSessions: number;
  coachingDescription: string;
  formations: OfferFormationRequest[];
}

export interface OfferFormationResponse {
  formationId: string;
  title: string;
  level: FormationLevel;
  status: FormationStatus;
  accessDurationMonths: number;
}

export interface CommercialOfferResponse {
  id: string;
  name: string;
  description: string;
  price: number;
  currency: string;
  coachingIncluded: boolean;
  coachingSessions: number;
  coachingDescription: string;
  formations: OfferFormationResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface OfferFormationOption {
  id: string;
  title: string;
  level: FormationLevel;
  status: FormationStatus;
}