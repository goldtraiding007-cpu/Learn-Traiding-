import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  ContentAssignment,
  ContentManagerOption
} from '../models/content-assignment.model';

@Injectable({
  providedIn: 'root'
})
export class ContentAssignmentService {
  private readonly http = inject(HttpClient);

  getContentManagers(): Observable<ContentManagerOption[]> {
    return this.http.get<ContentManagerOption[]>(
      '/api/admin/content-managers'
    );
  }

  getAssignments(
    formationId: string
  ): Observable<ContentAssignment[]> {
    return this.http.get<ContentAssignment[]>(
      this.assignmentsUrl(formationId)
    );
  }

  assign(
    formationId: string,
    userId: string
  ): Observable<ContentAssignment> {
    return this.http.post<ContentAssignment>(
      this.assignmentsUrl(formationId),
      { userId }
    );
  }

  remove(
    formationId: string,
    userId: string
  ): Observable<void> {
    return this.http.delete<void>(
      `${this.assignmentsUrl(formationId)}/${encodeURIComponent(userId)}`
    );
  }

  private assignmentsUrl(formationId: string): string {
    return `/api/admin/formations/${encodeURIComponent(formationId)}/assignments`;
  }
}