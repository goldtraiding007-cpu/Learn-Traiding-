export interface SavePlaybackPositionRequest {
  positionSeconds: number;
  version: number | null;
}

export interface PlaybackPositionResponse {
  formationId: string;
  moduleId: string;
  videoId: string;
  positionSeconds: number;
  version: number | null;
  updatedAt: string | null;
  saved: boolean;
}