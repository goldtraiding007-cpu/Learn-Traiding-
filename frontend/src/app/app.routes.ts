import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { PrivateLayout } from './features/layout/private-layout';

export const routes: Routes = [
  // Routes publiques
  {
    path: 'login',
    loadComponent: () =>
      import('./features/auth/login/login')
        .then(component => component.Login),
  },
  {
    path: 'accept-invitation',
    loadComponent: () =>
      import('./features/auth/accept-invitation/accept-invitation')
        .then(component => component.AcceptInvitation),
  },
  {
    path: 'forgot-password',
    loadComponent: () =>
      import('./features/auth/forgot-password/forgot-password')
        .then(component => component.ForgotPassword),
  },
  {
    path: 'reset-password',
    loadComponent: () =>
      import('./features/auth/reset-password/reset-password')
        .then(component => component.ResetPassword),
  },

  // Toutes les pages privées doivent être dans ces children.
  {
    path: '',
    component: PrivateLayout,

    canActivateChild: [authGuard],

    children: [
      {
        path: 'admin/users',
        data: {
          roles: ['ADMIN'],
        },
        loadComponent: () =>
          import('./features/admin/users/users')
            .then(component => component.Users),
      },
      {
        path: 'admin/offers',
        data: {
          roles: ['ADMIN'],
        },
        loadComponent: () =>
          import('./features/admin/offers/offers')
            .then(component => component.Offers),
      },
      {
        path: 'management/formations',
        data: {
          roles: ['ADMIN', 'CONTENT_MANAGER'],
        },
        loadComponent: () =>
          import('./features/management/formations/formations')
            .then(component => component.Formations),
      },
      {
        path: 'management/formations/:formationId/modules',
        data: {
          roles: ['ADMIN', 'CONTENT_MANAGER'],
        },
        loadComponent: () =>
          import('./features/management/formation-modules/formation-modules')
            .then(component => component.FormationModules),
      },
      {
        path: 'management/formations/:formationId/modules/:moduleId/videos',
        data: {
          roles: ['ADMIN', 'CONTENT_MANAGER'],
        },
        loadComponent: () =>
          import('./features/management/module-videos/module-videos')
            .then(component => component.ModuleVideos),
      },
      {
        path: 'client/subscriptions',
        data: {
          roles: ['USER'],
        },
        loadComponent: () =>
          import('./features/client/subscriptions/subscriptions')
            .then(component => component.Subscriptions),
      },
      {
        path: 'client/formations',
        data: {
          roles: ['USER'],
        },
        loadComponent: () =>
          import('./features/client/formations/my-formations')
            .then(component => component.MyFormations),
      },
      {
        path: 'client/formations/:formationId/learn',
        data: {
          roles: ['USER'],
        },
        loadComponent: () =>
          import('./features/client/learning/learning')
            .then(component => component.Learning),
      },
      {
        path: 'client/progress',
        data: {
          roles: ['USER']
        },
        loadComponent: () =>
          import('./features/client/progress/my-progress.component')
            .then(component => component.MyProgressComponent)
      },

      // Garde ici tes routes content-manager et client existantes,
      // avec leurs composants et leurs data.roles.

      {
        path: '',
        pathMatch: 'full',
        redirectTo: '/login',
      },
    ],
  },

  // Une adresse inconnue redirige aussi vers login.
  {
    path: '**',
    redirectTo: '/login',
  },
];