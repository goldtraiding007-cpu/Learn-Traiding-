export type NextFormationAccessStatus =
  | 'ACCESSIBLE'
  | 'LOCKED'
  | 'EXPIRED'
  | 'PENDING_ACTIVATION'
  | 'UNAVAILABLE';

export interface NextFormationPrerequisite {
  id: string;
  title: string;
  level: string;
}

// Champs de FormationAccessResponse utilisés par ce composant.
export interface NextFormationAccess {
  status: NextFormationAccessStatus;
  accessible: boolean;
  reason: string;
  expiresAt: string | null;
  missingPrerequisites: NextFormationPrerequisite[];
}

export interface NextFormationResponse {
  formationId: string;
  title: string;
  level: string;
  access: NextFormationAccess;
}

export interface NextFormationsResponse {
  formationId: string;

  completed: boolean;
  completedAt: string | null;

  evaluatedAt: string;

  nextFormations: NextFormationResponse[];
}