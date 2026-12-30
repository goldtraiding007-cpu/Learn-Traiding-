export interface VideoResponse {
  id: string;
  moduleId: string;
  title: string;
  videoUrl: string;
  associatedText: string;
  position: number;
  createdAt: string;
  updatedAt: string;
}

export interface VideoRequest {
  title: string;
  videoUrl: string;
  associatedText: string | null;
  durationSeconds: number;
}

export interface ReorderVideosRequest {
  videoIds: string[];
}