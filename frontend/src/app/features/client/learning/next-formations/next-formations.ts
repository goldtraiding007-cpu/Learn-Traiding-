import {
  Component,
  Input,
  OnChanges,
  OnDestroy,
  inject,
  signal
} from '@angular/core';

import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';

import { Subscription, finalize } from 'rxjs';

import {
  NextFormationAccessStatus,
  NextFormationsResponse
} from '../../../../core/models/next-formation.model';

import {
  NextFormationService
} from '../../../../core/services/next-formation.service';

@Component({
  selector: 'app-next-formations',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './next-formations.html',
  styleUrl: './next-formations.scss'
})
export class NextFormations implements OnChanges, OnDestroy {
  private readonly service = inject(NextFormationService);

  @Input({ required: true })
  formationId = '';

  @Input()
  refreshToken = 0;

  readonly data = signal<NextFormationsResponse | null>(null);
  readonly loading = signal(false);
  readonly error = signal('');
  readonly notification = signal('');

  private request?: Subscription;

  private loadedFormationId = '';
  private loadedRefreshToken = -1;

  private previousCompleted: boolean | null = null;

  ngOnChanges(): void {
    if (!this.formationId) {
      this.reset();
      return;
    }

    const formationChanged =
      this.formationId !== this.loadedFormationId;

    const refreshChanged =
      this.refreshToken !== this.loadedRefreshToken;

    if (!formationChanged && !refreshChanged) {
      return;
    }

    if (formationChanged) {
      this.reset();
    }

    this.loadedFormationId = this.formationId;
    this.loadedRefreshToken = this.refreshToken;

    this.load();
  }

  ngOnDestroy(): void {
    this.request?.unsubscribe();
  }

  load(): void {
    if (!this.formationId) {
      return;
    }

    this.request?.unsubscribe();

    this.loading.set(true);
    this.error.set('');

    this.request = this.service
      .getNextFormations(this.formationId)
      .pipe(
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: response => {
          this.updateNotification(response);

          this.previousCompleted = response.completed;
          this.data.set(response);
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(
            error.status === 401
              ? 'Ta session a expiré. Reconnecte-toi.'
              : error.status === 403 || error.status === 404
                ? 'Les formations suivantes ne sont pas disponibles.'
                : 'Impossible d’actualiser les accès. Réessaie.'
          );
        }
      });
  }

  dismissNotification(): void {
    this.notification.set('');
  }

  statusLabel(status: NextFormationAccessStatus): string {
    switch (status) {
      case 'ACCESSIBLE':
        return 'Accessible';

      case 'LOCKED':
        return 'Verrouillée';

      case 'EXPIRED':
        return 'Accès expiré';

      case 'PENDING_ACTIVATION':
        return 'En attente d’activation';

      case 'UNAVAILABLE':
        return 'Indisponible';
    }
  }

  private updateNotification(
    response: NextFormationsResponse
  ): void {
    /*
     * Ne pas afficher de notification lors du premier chargement
     * d'une formation déjà terminée.
     *
     * Afficher uniquement lors du passage observé :
     * non terminée → terminée.
     */
    const justCompleted =
      this.previousCompleted === false &&
      response.completed;

    if (!justCompleted) {
      return;
    }

    const accessibleFormations = response.nextFormations
      .filter(formation => formation.access.accessible);

    if (accessibleFormations.length > 0) {
      const titles = accessibleFormations
        .map(formation => formation.title)
        .join(', ');

      this.notification.set(
        `Formation validée ! Tu peux maintenant accéder à : ${titles}.`
      );

      return;
    }

    this.notification.set(
      'Formation validée ! Consulte ci-dessous les conditions ' +
      'd’accès aux formations suivantes.'
    );
  }

  private reset(): void {
    this.request?.unsubscribe();

    this.data.set(null);
    this.error.set('');
    this.notification.set('');
    this.loading.set(false);

    this.previousCompleted = null;
    this.loadedFormationId = '';
    this.loadedRefreshToken = -1;
  }
}