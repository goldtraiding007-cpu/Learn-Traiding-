export type VideoProgressStatus =
  | 'NOT_STARTED'
  | 'IN_PROGRESS'
  | 'COMPLETED';

export interface VideoProgressResponse {
  videoId: string;
  title: string;
  position: number;

  durationSeconds: number | null;
  maxPositionSeconds: number;

  progressPercentage: number | null;
  durationConfigured: boolean;

  status: VideoProgressStatus;

  startedAt: string | null;
  lastWatchedAt: string | null;
  completedAt: string | null;
}

export interface ModuleProgressResponse {
  moduleId: string;
  title: string;
  position: number;
  videos: VideoProgressResponse[];
}

export interface FormationProgressResponse {
  formationId: string;
  formationTitle: string;

  totalVideos: number;
  completedVideos: number;
  progressPercentage: number;

  started: boolean;
  completed: boolean;

  completedAt: string | null;
  evaluatedAt: string;

  modules: ModuleProgressResponse[];
}

export interface MyProgressResponse {
  evaluatedAt: string;
  formations: FormationProgressResponse[];
}