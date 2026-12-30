import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  NextFormationsResponse
} from '../models/next-formation.model';

@Injectable({
  providedIn: 'root'
})
export class NextFormationService {
  private readonly http = inject(HttpClient);

  getNextFormations(
    formationId: string
  ): Observable<NextFormationsResponse> {
    return this.http.get<NextFormationsResponse>(
      `/api/client/formations/${encodeURIComponent(formationId)}` +
      '/next-formations'
    );
  }
}