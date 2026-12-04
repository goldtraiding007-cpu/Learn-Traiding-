import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  ReorderVideosRequest,
  VideoRequest,
  VideoResponse,
} from '../models/module-video.model';

@Injectable({
  providedIn: 'root',
})
export class ModuleVideoService {
  private readonly http = inject(HttpClient);

  getVideos(
    formationId: string,
    moduleId: string,
  ): Observable<VideoResponse[]> {
    return this.http.get<VideoResponse[]>(
      this.baseUrl(formationId, moduleId),
    );
  }

  getById(
    formationId: string,
    moduleId: string,
    videoId: string,
  ): Observable<VideoResponse> {
    return this.http.get<VideoResponse>(
      this.videoUrl(formationId, moduleId, videoId),
    );
  }

  create(
    formationId: string,
    moduleId: string,
    request: VideoRequest,
  ): Observable<VideoResponse> {
    return this.http.post<VideoResponse>(
      this.baseUrl(formationId, moduleId),
      request,
    );
  }

  update(
    formationId: string,
    moduleId: string,
    videoId: string,
    request: VideoRequest,
  ): Observable<VideoResponse> {
    return this.http.put<VideoResponse>(
      this.videoUrl(formationId, moduleId, videoId),
      request,
    );
  }

  delete(
    formationId: string,
    moduleId: string,
    videoId: string,
  ): Observable<void> {
    return this.http.delete<void>(
      this.videoUrl(formationId, moduleId, videoId),
    );
  }

  reorder(
    formationId: string,
    moduleId: string,
    videoIds: string[],
  ): Observable<VideoResponse[]> {
    const request: ReorderVideosRequest = { videoIds };

    return this.http.put<VideoResponse[]>(
      `${this.baseUrl(formationId, moduleId)}/order`,
      request,
    );
  }

  private baseUrl(formationId: string, moduleId: string): string {
    return (
      `/api/management/formations/${encodeURIComponent(formationId)}` +
      `/modules/${encodeURIComponent(moduleId)}/videos`
    );
  }

  private videoUrl(
    formationId: string,
    moduleId: string,
    videoId: string,
  ): string {
    return (
      `${this.baseUrl(formationId, moduleId)}/` +
      encodeURIComponent(videoId)
    );
  }
}