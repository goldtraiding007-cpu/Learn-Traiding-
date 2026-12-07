import {
  Component,
  computed,
  DestroyRef,
  inject,
  OnInit,
  signal,
} from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import {
  MySubscriptionsResponse,
} from '../../../core/models/my-subscriptions.model';
import {
  OfferAssignmentStatus,
} from '../../../core/models/offer-assignment.model';
import {
  MySubscriptionsService,
} from '../../../core/services/my-subscriptions.service';

type SubscriptionFilter = 'ALL' | OfferAssignmentStatus;

@Component({
  selector: 'app-subscriptions',
  standalone: true,
  imports: [
    CurrencyPipe,
    DatePipe,
    RouterLink,
  ],
  templateUrl: './subscriptions.html',
  styleUrl: './subscriptions.scss',
})
export class Subscriptions implements OnInit {
  private readonly service = inject(MySubscriptionsService);
  private readonly destroyRef = inject(DestroyRef);

  readonly data = signal<MySubscriptionsResponse | null>(null);

  readonly loading = signal(false);
  readonly error = signal('');

  readonly search = signal('');
  readonly statusFilter = signal<SubscriptionFilter>('ALL');
  readonly expiringSoonOnly = signal(false);

  readonly summary = computed(
    () => this.data()?.summary ?? null,
  );

  readonly subscriptions = computed(
    () => this.data()?.subscriptions ?? [],
  );

  readonly filteredSubscriptions = computed(() => {
    const query = this.normalize(this.search().trim());
    const status = this.statusFilter();

    return this.subscriptions().filter((subscription) => {
      const matchesStatus =
        status === 'ALL' ||
        subscription.status === status;

      const matchesSearch =
        !query ||
        this.normalize(subscription.offerName).includes(query) ||
        subscription.formations.some((formation) =>
          this.normalize(formation.title).includes(query),
        );

      const matchesExpiration =
        !this.expiringSoonOnly() ||
        subscription.formations.some(
          (formation) => formation.expiresSoon,
        );

      return matchesStatus && matchesSearch && matchesExpiration;
    });
  });

  ngOnInit(): void {
    this.loadSubscriptions();
  }

  loadSubscriptions(): void {
    if (this.loading()) {
      return;
    }

    this.loading.set(true);
    this.error.set('');

    this.service
      .getMySubscriptions()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (response) => {
          this.data.set(response);
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        },
      });
  }

  onSearchChange(event: Event): void {
    this.search.set(
      (event.target as HTMLInputElement).value,
    );
  }

  onStatusChange(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;

    if (
      value === 'ALL' ||
      value === 'PENDING_ACTIVATION' ||
      value === 'ACTIVE' ||
      value === 'EXPIRED'
    ) {
      this.statusFilter.set(value);
    }
  }

  onExpirationChange(event: Event): void {
    this.expiringSoonOnly.set(
      (event.target as HTMLInputElement).checked,
    );
  }

  resetFilters(): void {
    this.search.set('');
    this.statusFilter.set('ALL');
    this.expiringSoonOnly.set(false);
  }

  offerStatusLabel(status: OfferAssignmentStatus): string {
    switch (status) {
      case 'PENDING_ACTIVATION':
        return 'En attente';

      case 'ACTIVE':
        return 'Active';

      case 'EXPIRED':
        return 'Expirée';
    }
  }

  accessStatusLabel(status: OfferAssignmentStatus): string {
    switch (status) {
      case 'PENDING_ACTIVATION':
        return 'En attente';

      case 'ACTIVE':
        return 'Actif';

      case 'EXPIRED':
        return 'Expiré';
    }
  }

  private normalize(value: string): string {
    return value
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase();
  }

  private errorMessage(error: HttpErrorResponse): string {
    switch (error.status) {
      case 0:
        return 'Impossible de contacter le serveur.';

      case 401:
        return 'Votre session a expiré. Reconnectez-vous.';

      case 403:
        return 'Cet espace est réservé aux comptes clients actifs.';

      default:
        return 'Impossible de charger vos abonnements. Réessayez.';
    }
  }
}