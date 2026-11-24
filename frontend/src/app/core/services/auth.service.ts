import { inject, Injectable } from '@angular/core';
import {
  HttpClient,
  HttpErrorResponse
} from '@angular/common/http';
import {
  catchError,
  map,
  Observable,
  of,
  tap,
  throwError
} from 'rxjs';

import {
  AuthenticatedUser,
  LoginRequest
} from '../models/auth.model';
import { AuthStateService } from './auth-state.service';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly state = inject(AuthStateService);

  readonly user = this.state.user;

  login(request: LoginRequest): Observable<AuthenticatedUser> {
    return this.http.post<AuthenticatedUser>(
      '/api/auth/login',
      request
    ).pipe(
      tap(user => this.state.setUser(user))
    );
  }

  restoreSession(): Observable<AuthenticatedUser | null> {
    return this.http.get<AuthenticatedUser>(
      '/api/auth/me'
    ).pipe(
      tap(user => this.state.setUser(user)),

      catchError((error: HttpErrorResponse) => {
        this.state.clear();

        if (error.status === 401) {
          return of(null);
        }

        return throwError(() => error);
      })
    );
  }

  logout(): Observable<void> {
    return this.http.post<void>(
      '/api/auth/logout',
      {}
    ).pipe(
      tap(() => this.state.clear()),

      catchError((error: HttpErrorResponse) => {
        if (error.status === 401) {
          this.state.clear();
          return of(void 0);
        }

        return throwError(() => error);
      }),

      map(() => void 0)
    );
  }
}