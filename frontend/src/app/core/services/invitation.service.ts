import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  AcceptInvitationRequest,
  AcceptInvitationResponse
} from '../models/invitation.model';

@Injectable({
  providedIn: 'root'
})
export class InvitationService {
  private readonly http = inject(HttpClient);

  private readonly apiUrl = '/api/auth/invitations/accept';

  acceptInvitation(
    request: AcceptInvitationRequest
  ): Observable<AcceptInvitationResponse> {
    return this.http.post<AcceptInvitationResponse>(
      this.apiUrl,
      request
    );
  }
}