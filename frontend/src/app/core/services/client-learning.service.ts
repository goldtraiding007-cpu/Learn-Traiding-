import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  FormationContentResponse,
  LearningVideoResponse
} from '../models/learning.model';

@Injectable({
  providedIn: 'root'
})
export class ClientLearningService {
  private readonly http = inject(HttpClient);

  getContent(
    formationId: string
  ): Observable<FormationContentResponse> {
    return this.http.get<FormationContentResponse>(
      `/api/client/formations/${encodeURIComponent(formationId)}/content`
    );
  }

  getVideo(
    formationId: string,
    moduleId: string,
    videoId: string
  ): Observable<LearningVideoResponse> {
    return this.http.get<LearningVideoResponse>(
      `/api/client/formations/${encodeURIComponent(formationId)}` +
      `/modules/${encodeURIComponent(moduleId)}` +
      `/videos/${encodeURIComponent(videoId)}`
    );
  }
}