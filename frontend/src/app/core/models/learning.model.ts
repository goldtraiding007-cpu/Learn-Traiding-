import type { FormationLevel } from './formation-requirements.model';

export interface LearningVideoSummary {
  id: string;
  title: string;
  position: number;
}

export interface LearningModule {
  id: string;
  title: string;
  description: string;
  position: number;
  videos: LearningVideoSummary[];
}

export interface FormationContentResponse {
  id: string;
  title: string;
  description: string;
  level: FormationLevel;
  accessEvaluatedAt: string;
  accessExpiresAt: string | null;
  modules: LearningModule[];
}

export interface LearningVideoResponse {
  id: string;
  formationId: string;
  moduleId: string;
  title: string;
  position: number;
  videoUrl: string;
  associatedText: string;
  accessEvaluatedAt: string;
  accessExpiresAt: string | null;
}

export interface LearningNavigationItem {
  moduleId: string;
  moduleTitle: string;
  video: LearningVideoSummary;
}