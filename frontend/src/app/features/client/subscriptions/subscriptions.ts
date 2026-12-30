import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal
} from '@angular/core';

import {
  CurrencyPipe,
  DatePipe
} from '@angular/common';

import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';

import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import {
  MySubscriptionsResponse
} from '../../../core/models/my-subscriptions.model';

import {
  MySubscriptionsService
} from '../../../core/services/my-subscriptions.service';

type SubscriptionFilter =
  | 'ALL'
  | 'ACTIVE'
  | 'PENDING_ACTIVATION'
  | 'EXPIRED';

@Component({
  selector: 'app-subscriptions',
  standalone: true,
  imports: [
    CurrencyPipe,
    DatePipe,
    RouterLink
  ],
  templateUrl: './subscriptions.html',
  styleUrl: './subscriptions.scss'
})
export class Subscriptions implements OnInit {
  private readonly service = inject(MySubscriptionsService);
  private readonly destroyRef = inject(DestroyRef);

  readonly data = signal<MySubscriptionsResponse | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');

  readonly filter = signal<SubscriptionFilter>('ALL');

  readonly filters: {
    value: SubscriptionFilter;
    label: string;
  }[] = [
    { value: 'ALL', label: 'Tous' },
    { value: 'ACTIVE', label: 'Actifs' },
    { value: 'PENDING_ACTIVATION', label: 'En attente' },
    { value: 'EXPIRED', label: 'Expirés' }
  ];

  readonly subscriptions = computed(
    () => this.data()?.subscriptions ?? []
  );

  readonly filteredSubscriptions = computed(() =>
    this.subscriptions().filter(subscription =>
      this.filter() === 'ALL' ||
      subscription.status === this.filter()
    )
  );

  ngOnInit(): void {
    this.service.getMySubscriptions()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: response => {
          this.data.set(response);
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(
            error.status === 401
              ? 'Ta session a expiré. Reconnecte-toi.'
              : 'Impossible de charger tes abonnements.'
          );
        }
      });
  }

  statusLabel(status: string): string {
    switch (status) {
      case 'ACTIVE':
        return 'Actif';

      case 'PENDING_ACTIVATION':
        return 'En attente d’activation';

      case 'EXPIRED':
        return 'Expiré';

      default:
        return status;
    }
  }

  /*
   * Accepte les noms utilisés selon la version du DTO :
   * offerName/name et offerDescription/description.
   */
  offerTitle(value: unknown): string {
    const offer = value as {
      offerName?: string;
      name?: string;
    };

    return offer.offerName || offer.name || 'Offre';
  }

  offerDescription(value: unknown): string {
    const offer = value as {
      offerDescription?: string | null;
      description?: string | null;
    };

    return offer.offerDescription || offer.description || '';
  }

  formationTitle(value: unknown): string {
    const formation = value as {
      formationTitle?: string;
      title?: string;
    };

    return formation.formationTitle ||
      formation.title ||
      'Formation';
  }
}