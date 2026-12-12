import type { FormationLevel } from './formation-requirements.model';
import type { OfferAssignmentStatus } from './offer-assignment.model';

export type FormationAccessStatus =
  | 'ACCESSIBLE'
  | 'LOCKED'
  | 'EXPIRED'
  | 'PENDING_ACTIVATION'
  | 'UNAVAILABLE';

export interface MissingPrerequisite {
  id: string;
  title: string;
  level: FormationLevel;
}

export interface FormationAccessResponse {
  formationId: string;
  evaluatedAt: string;
  rightStatus: OfferAssignmentStatus;
  status: FormationAccessStatus;
  accessible: boolean;
  reason: string;
  expiresAt: string | null;
  expiresSoon: boolean;
  missingPrerequisites: MissingPrerequisite[];
}

export interface MyFormationResponse {
  id: string;
  title: string;
  description: string;
  level: FormationLevel;
  access: FormationAccessResponse;
}

export interface MyFormationsResponse {
  evaluatedAt: string;
  expiringSoonThresholdDays: number;
  formations: MyFormationResponse[];
}