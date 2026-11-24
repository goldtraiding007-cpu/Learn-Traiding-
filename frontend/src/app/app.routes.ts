import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () =>
      import('./features/auth/login/login')
        .then(component => component.Login)
  },
  {
    path: 'forgot-password',
    loadComponent: () =>
      import('./features/auth/forgot-password/forgot-password')
        .then(component => component.ForgotPassword)
  },
  {
    path: 'reset-password',
    loadComponent: () =>
      import('./features/auth/reset-password/reset-password')
        .then(component => component.ResetPassword)
  },
  {
    path: 'accept-invitation',
    loadComponent: () =>
      import('./features/auth/accept-invitation/accept-invitation')
        .then(component => component.AcceptInvitation)
  },

  // Pages privées avec le layout et la navigation.
  {
    path: '',
    loadComponent: () =>
      import('./features/layout/private-layout')
        .then(component => component.PrivateLayout),

    canActivateChild: [authGuard],

    children: [
      {
        path: 'admin/users',
        canActivate: [authGuard],
        data: {
          roles: ['ADMIN']
        },
        loadComponent: () =>
          import('./features/admin/users/users')
            .then(component => component.Users)
      },

      // US07 : gestion des formations.
      {
        path: 'management/formations',
        canActivate: [authGuard],
        data: {
          roles: ['ADMIN', 'CONTENT_MANAGER']
        },
        loadComponent: () =>
          import('./features/management/formations/formations')
            .then(component => component.Formations)
      },

      {
        path: 'content-manager',
        canActivate: [authGuard],
        data: {
          roles: ['CONTENT_MANAGER'],
          title: 'Espace Content Manager'
        },
        loadComponent: () =>
          import('./features/home/home')
            .then(component => component.Home)
      },
      {
        path: 'client',
        canActivate: [authGuard],
        data: {
          roles: ['USER'],
          title: 'Espace client'
        },
        loadComponent: () =>
          import('./features/home/home')
            .then(component => component.Home)
      }
    ]
  },

  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'login'
  },
  {
    path: '**',
    redirectTo: 'login'
  }
];