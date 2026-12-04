import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  FormationLevel,
  FormationRequirementsResponse,
  PrerequisiteOption,
  UpdateFormationRequirementsRequest,
} from '../models/formation-requirements.model';

@Injectable({
  providedIn: 'root',
})
export class FormationRequirementsService {
  private readonly http = inject(HttpClient);

  getRequirements(
    formationId: string,
  ): Observable<FormationRequirementsResponse> {
    return this.http.get<FormationRequirementsResponse>(
      `${this.baseUrl(formationId)}/requirements`,
    );
  }

  getOptions(
    formationId: string,
    level: FormationLevel,
  ): Observable<PrerequisiteOption[]> {
    const params = new HttpParams().set('level', level);

    return this.http.get<PrerequisiteOption[]>(
      `${this.baseUrl(formationId)}/prerequisite-options`,
      { params },
    );
  }

  update(
    formationId: string,
    request: UpdateFormationRequirementsRequest,
  ): Observable<FormationRequirementsResponse> {
    return this.http.put<FormationRequirementsResponse>(
      `${this.baseUrl(formationId)}/requirements`,
      request,
    );
  }

  private baseUrl(formationId: string): string {
    return `/api/management/formations/${encodeURIComponent(formationId)}`;
  }
}