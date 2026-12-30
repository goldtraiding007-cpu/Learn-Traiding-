import {
  Component,
  DestroyRef,
  computed,
  inject,
  signal
} from '@angular/core';

import { HttpErrorResponse } from '@angular/common/http';

import {
  Router,
  RouterLink,
  RouterLinkActive
} from '@angular/router';

import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import { AuthService } from '../../../core/services/auth.service';

import {
  AuthStateService
} from '../../../core/services/auth-state.service';

@Component({
  selector: 'app-client-navbar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './client-navbar.html',
  styleUrl: './client-navbar.scss'
})
export class ClientNavbar {
  private readonly authService = inject(AuthService);
  private readonly authState = inject(AuthStateService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly loggingOut = signal(false);
  readonly logoutError = signal('');

  readonly fullName = computed(() => {
    const user = this.authState.user();

    return [
      user?.firstName?.trim(),
      user?.lastName?.trim()
    ]
      .filter(Boolean)
      .join(' ') || 'Mon compte';
  });

  readonly initials = computed(() => {
    const user = this.authState.user();

    const firstInitial = Array.from(
      user?.firstName?.trim() ?? ''
    )[0] ?? '';

    const lastInitial = Array.from(
      user?.lastName?.trim() ?? ''
    )[0] ?? '';

    return (
      `${firstInitial}${lastInitial}`.toLocaleUpperCase() || 'U'
    );
  });

  logout(): void {
    if (this.loggingOut()) {
      return;
    }

    this.loggingOut.set(true);
    this.logoutError.set('');

    this.authService.logout()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loggingOut.set(false))
      )
      .subscribe({
        next: () => {
          this.authState.clear();
          void this.router.navigateByUrl('/login');
        },
        error: (error: HttpErrorResponse) => {
          if (error.status === 401) {
            this.authState.clear();
            void this.router.navigateByUrl('/login');
            return;
          }

          this.logoutError.set(
            'La déconnexion a échoué. Réessaie.'
          );
        }
      });
  }
}