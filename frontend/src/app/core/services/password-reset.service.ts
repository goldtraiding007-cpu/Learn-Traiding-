import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  ResetPasswordRequest,
  PasswordResetResponse
} from '../models/password-reset.model';

@Injectable({
  providedIn: 'root'
})
export class PasswordResetService {
  private readonly http = inject(HttpClient);

  requestReset(email: string): Observable<PasswordResetResponse> {
    return this.http.post<PasswordResetResponse>(
      '/api/auth/password/forgot',
      { email: email.trim().toLowerCase() }
    );
  }

  resetPassword(
    request: ResetPasswordRequest
  ): Observable<PasswordResetResponse> {
    return this.http.post<PasswordResetResponse>(
      '/api/auth/password/reset',
      request
    );
  }
}