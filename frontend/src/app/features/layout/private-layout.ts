import { Component, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import {
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet
} from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-private-layout',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive
  ],
  templateUrl: './private-layout.html',
  styles: [`
    :host {
      display: block;
      min-height: 100vh;
      font-family: Arial, sans-serif;
      color: #17233b;
      background: #f3f6fb;
    }

    header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 16px;
      padding: 18px 24px;
      background: white;
      border-bottom: 1px solid #e1e7ef;
    }

    .profile {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 16px;
    }

    button {
      padding: 10px 16px;
      border: 0;
      border-radius: 6px;
      background: #3659d9;
      color: white;
      cursor: pointer;
    }

    button:disabled {
      opacity: .55;
      cursor: not-allowed;
    }

    .error {
      padding: 12px 24px;
      color: #991b1b;
    }

    .private-nav {
      display: flex;
      flex-wrap: wrap;
      gap: 12px;
      padding: 12px 24px;
      background: white;
      border-bottom: 1px solid #e1e7ef;
    }

    .private-nav a {
      padding: 8px 12px;
      border-radius: 6px;
      color: #475569;
      text-decoration: none;
    }

    .private-nav a.active {
      background: #eaf0ff;
      color: #2945a5;
      font-weight: 600;
    }
  `]
})
export class PrivateLayout {
  readonly auth = inject(AuthService);

  private readonly router = inject(Router);

  readonly loggingOut = signal(false);
  readonly logoutError = signal('');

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