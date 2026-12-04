import type { FormationStatus } from './formation.model';

export type FormationLevel = 'N1' | 'N2' | 'N3';

export interface PrerequisiteOption {
  id: string;
  title: string;
  level: FormationLevel;
  status: FormationStatus;
}

export interface FormationRequirementsResponse {
  formationId: string;
  level: FormationLevel;
  prerequisites: PrerequisiteOption[];
}

export interface UpdateFormationRequirementsRequest {
  level: FormationLevel;
  prerequisiteIds: string[];
}