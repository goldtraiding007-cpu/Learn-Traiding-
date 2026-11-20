import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'accept-invitation',
    loadComponent: () =>
      import(
        './features/auth/accept-invitation/accept-invitation'
      ).then(component => component.AcceptInvitation)
  },
  {
    path: 'admin/users',
    loadComponent: () =>
      import('./features/admin/users/users')
        .then(component => component.Users)
  },
  {
    path: '',
    redirectTo: 'admin/users',
    pathMatch: 'full'
  },
  {
    path: '**',
    redirectTo: 'admin/users'
  }
];