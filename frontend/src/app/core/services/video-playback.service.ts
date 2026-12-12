import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  PlaybackPositionResponse,
  SavePlaybackPositionRequest
} from '../models/video-playback.model';

@Injectable({
  providedIn: 'root'
})
export class VideoPlaybackService {
  private readonly http = inject(HttpClient);

  getPosition(
    formationId: string,
    moduleId: string,
    videoId: string
  ): Observable<PlaybackPositionResponse> {
    return this.http.get<PlaybackPositionResponse>(
      this.url(formationId, moduleId, videoId)
    );
  }

  savePosition(
    formationId: string,
    moduleId: string,
    videoId: string,
    request: SavePlaybackPositionRequest
  ): Observable<PlaybackPositionResponse> {
    return this.http.put<PlaybackPositionResponse>(
      this.url(formationId, moduleId, videoId),
      request
    );
  }

  private url(
    formationId: string,
    moduleId: string,
    videoId: string
  ): string {
    return (
      `/api/client/formations/${encodeURIComponent(formationId)}` +
      `/modules/${encodeURIComponent(moduleId)}` +
      `/videos/${encodeURIComponent(videoId)}` +
      '/playback-position'
    );
  }
}