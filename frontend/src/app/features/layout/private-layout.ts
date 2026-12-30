import { Component, inject, signal , computed } from '@angular/core';
import { finalize } from 'rxjs';
import {
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet
} from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

import {
  AuthStateService
} from '../../core/services/auth-state.service';
import { ClientNavbar } from './client-navbar/client-navbar';



@Component({
  selector: 'app-private-layout',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    ClientNavbar
  ],
  templateUrl: './private-layout.html',
  styleUrl: './private-layout.scss'
})
export class PrivateLayout {
  readonly auth = inject(AuthService);

  private readonly router = inject(Router);

  readonly loggingOut = signal(false);
  readonly logoutError = signal('');

  private readonly layoutAuthState = inject(AuthStateService);

  readonly isClientLayout = computed(
    () => this.layoutAuthState.user()?.role === 'USER'
  );

  logout(): void {
    if (this.loggingOut()) {
      return;
    }

    this.loggingOut.set(true);
    this.logoutError.set('');

    this.auth.logout()
      .pipe(
        finalize(() => this.loggingOut.set(false))
      )
      .subscribe({
        next: () => {
          void this.router.navigate(['/login'], {
            queryParams: { loggedOut: 'true' },
            replaceUrl: true
          });
        },

        error: () => {
          this.logoutError.set(
            'La déconnexion a échoué. Réessayez.'
          );
        }
      });
  }
}