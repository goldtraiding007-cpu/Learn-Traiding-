import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  FormationRequest,
  FormationResponse
} from '../models/formation.model';

@Injectable({
  providedIn: 'root'
})
export class FormationService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/management/formations';

  getFormations(): Observable<FormationResponse[]> {
    return this.http.get<FormationResponse[]>(this.apiUrl);
  }

  getById(id: string): Observable<FormationResponse> {
    return this.http.get<FormationResponse>(
      `${this.apiUrl}/${encodeURIComponent(id)}`
    );
  }

  create(request: FormationRequest): Observable<FormationResponse> {
    return this.http.post<FormationResponse>(
      this.apiUrl,
      request
    );
  }

  update(
    id: string,
    request: FormationRequest
  ): Observable<FormationResponse> {
    return this.http.put<FormationResponse>(
      `${this.apiUrl}/${encodeURIComponent(id)}`,
      request
    );
  }

  publish(id: string): Observable<FormationResponse> {
    return this.http.patch<FormationResponse>(
      `${this.apiUrl}/${encodeURIComponent(id)}/publish`,
      {}
    );
  }

  archive(id: string): Observable<FormationResponse> {
    return this.http.patch<FormationResponse>(
      `${this.apiUrl}/${encodeURIComponent(id)}/archive`,
      {}
    );
  }
}