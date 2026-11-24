export type FormationStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';

export interface FormationRequest {
  title: string;
  description: string;
}

export interface FormationResponse {
  id: string;
  title: string;
  description: string;
  status: FormationStatus;
  createdById: string;
  createdAt: string;
  updatedAt: string;
  publishedAt: string | null;
  archivedAt: string | null;
}