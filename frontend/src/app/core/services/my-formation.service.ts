import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  FormationAccessResponse,
  MyFormationsResponse,
} from '../models/my-formation.model';

@Injectable({
  providedIn: 'root',
})
export class MyFormationService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/client/formations';

  getMyFormations(): Observable<MyFormationsResponse> {
    return this.http.get<MyFormationsResponse>(this.baseUrl);
  }

  getAccess(formationId: string): Observable<FormationAccessResponse> {
    return this.http.get<FormationAccessResponse>(
      `${this.baseUrl}/${encodeURIComponent(formationId)}/access`,
    );
  }
}