import { inject } from '@angular/core';
import {
  HttpErrorResponse,
  HttpInterceptorFn,
  HttpRequest,
  HttpResponse
} from '@angular/common/http';
import { Router } from '@angular/router';
import {
  catchError,
  filter,
  switchMap,
  throwError
} from 'rxjs';

import { CsrfResponse } from '../models/auth.model';
import { AuthStateService } from '../services/auth-state.service';

export const sessionInterceptor: HttpInterceptorFn = (
  request,
  next
) => {
  if (!request.url.startsWith('/api/')) {
    return next(request);
  }

  const authState = inject(AuthStateService);
  const router = inject(Router);

  const sessionRequest = request.clone({
    withCredentials: true
  });

  const safeMethod = ['GET', 'HEAD', 'OPTIONS'].includes(
    request.method.toUpperCase()
  );

  const response$ = safeMethod
    ? next(sessionRequest)
    : next(
        new HttpRequest(
          'GET',
          '/api/auth/csrf',
          {
            withCredentials: true
          }
        )
      ).pipe(
        filter(
          (event): event is HttpResponse<unknown> =>
            event instanceof HttpResponse
        ),
        switchMap(response => {
          const csrf = response.body as CsrfResponse | null;

          if (!csrf?.headerName || !csrf.token) {
            return throwError(
              () => new Error('Réponse CSRF invalide.')
            );
          }

          return next(
            sessionRequest.clone({
              headers: sessionRequest.headers.set(
                csrf.headerName,
                csrf.token
              )
            })
          );
        })
      );

  return response$.pipe(
    catchError((error: unknown) => {
      const path = request.url.split('?')[0];

      const handledByAuthService = [
        '/api/auth/login',
        '/api/auth/me',
        '/api/auth/logout',
        '/api/auth/csrf',
        '/api/auth/invitations/accept',
        '/api/auth/password/forgot',
        '/api/auth/password/reset'
      ].includes(path);

      if (
        error instanceof HttpErrorResponse
        && error.status === 401
        && !handledByAuthService
      ) {
        authState.clear();

        void router.navigate(['/login'], {
          queryParams: { expired: 'true' }
        });
      }

      return throwError(() => error);
    })
  );
};