import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  FormationProgressResponse,
  MyProgressResponse
} from '../models/progress.model';

@Injectable({
  providedIn: 'root'
})
export class ClientProgressService {
  private readonly http = inject(HttpClient);

  getMyProgress(): Observable<MyProgressResponse> {
    return this.http.get<MyProgressResponse>(
      '/api/client/progress'
    );
  }

  getFormationProgress(
    formationId: string
  ): Observable<FormationProgressResponse> {
    return this.http.get<FormationProgressResponse>(
      `/api/client/formations/${encodeURIComponent(formationId)}/progress`
    );
  }
}