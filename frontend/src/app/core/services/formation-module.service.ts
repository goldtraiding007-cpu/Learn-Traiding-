import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  FormationModuleRequest,
  FormationModuleResponse,
  ReorderModulesRequest,
} from '../models/formation-module.model';

@Injectable({
  providedIn: 'root',
})
export class FormationModuleService {
  private readonly http = inject(HttpClient);

  getModules(formationId: string): Observable<FormationModuleResponse[]> {
    return this.http.get<FormationModuleResponse[]>(
      this.baseUrl(formationId),
    );
  }

  create(
    formationId: string,
    request: FormationModuleRequest,
  ): Observable<FormationModuleResponse> {
    return this.http.post<FormationModuleResponse>(
      this.baseUrl(formationId),
      request,
    );
  }

  update(
    formationId: string,
    moduleId: string,
    request: FormationModuleRequest,
  ): Observable<FormationModuleResponse> {
    return this.http.put<FormationModuleResponse>(
      `${this.baseUrl(formationId)}/${encodeURIComponent(moduleId)}`,
      request,
    );
  }

  delete(formationId: string, moduleId: string): Observable<void> {
    return this.http.delete<void>(
      `${this.baseUrl(formationId)}/${encodeURIComponent(moduleId)}`,
    );
  }

  reorder(
    formationId: string,
    moduleIds: string[],
  ): Observable<FormationModuleResponse[]> {
    const request: ReorderModulesRequest = { moduleIds };

    return this.http.put<FormationModuleResponse[]>(
      `${this.baseUrl(formationId)}/order`,
      request,
    );
  }

  private baseUrl(formationId: string): string {
    return (
      `/api/management/formations/${encodeURIComponent(formationId)}` +
      '/modules'
    );
  }
}