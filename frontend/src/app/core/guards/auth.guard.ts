import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';

import { AuthService } from '../services/auth.service';
import { Role } from '../models/user.model';
import { homeForRole } from '../models/auth.model';

export const authGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.restoreSession().pipe(
    map((user) => {
      if (!user) {
        return router.createUrlTree(['/login']);
      }

      const allowedRoles = route.data['roles'] as Role[] | undefined;

      if (allowedRoles?.length && !allowedRoles.includes(user.role)) {
        return router.parseUrl(homeForRole(user.role));
      }

      return true;
    }),
    catchError(() =>
      of(router.createUrlTree(['/login'])),
    ),
  );
};