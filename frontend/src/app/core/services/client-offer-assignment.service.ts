import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  AssignOfferRequest,
  OfferAssignmentResponse,
} from '../models/offer-assignment.model';
import {
  ClientSubscriptionsResponse,
} from '../models/client-subscriptions.model';

@Injectable({
  providedIn: 'root',
})
export class ClientOfferAssignmentService {
  private readonly http = inject(HttpClient);

  assign(
    clientId: string,
    request: AssignOfferRequest,
  ): Observable<OfferAssignmentResponse> {
    return this.http.post<OfferAssignmentResponse>(
      this.assignmentsUrl(clientId),
      request,
    );
  }

  getAssignments(
    clientId: string,
  ): Observable<OfferAssignmentResponse[]> {
    return this.http.get<OfferAssignmentResponse[]>(
      this.assignmentsUrl(clientId),
    );
  }

  getById(
    clientId: string,
    assignmentId: string,
  ): Observable<OfferAssignmentResponse> {
    return this.http.get<OfferAssignmentResponse>(
      `${this.assignmentsUrl(clientId)}/${encodeURIComponent(assignmentId)}`,
    );
  }

  getSubscriptions(
    clientId: string,
  ): Observable<ClientSubscriptionsResponse> {
    return this.http.get<ClientSubscriptionsResponse>(
      `/api/admin/users/${encodeURIComponent(clientId)}/subscriptions`,
    );
  }

  private assignmentsUrl(clientId: string): string {
    return (
      `/api/admin/users/${encodeURIComponent(clientId)}` +
      '/offer-assignments'
    );
  }
}