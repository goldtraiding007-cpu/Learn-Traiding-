import {
  AfterViewInit,
  Component,
  computed,
  DestroyRef,
  ElementRef,
  EventEmitter,
  inject,
  Input,
  OnDestroy,
  OnInit,
  Output,
  signal,
  ViewChild,
} from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import { UserResponse } from '../../../core/models/user.model';
import {
  OfferAssignmentSelection,
  OfferAssignmentStatus,
} from '../../../core/models/offer-assignment.model';
import {
  ClientSubscriptionsResponse,
} from '../../../core/models/client-subscriptions.model';

import { ClientOfferAssignmentService } from '../../../core/services/client-offer-assignment.service';
import { OfferAssignmentFields } from '../offer-assignment-fields/offer-assignment-fields';

type StatusFilter = 'ALL' | OfferAssignmentStatus;

@Component({
  selector: 'app-client-offer-assignments',
  standalone: true,
  imports: [
    CurrencyPipe,
    DatePipe,
    OfferAssignmentFields,
  ],
  templateUrl: './client-offer-assignments.html',
  styleUrl: './client-offer-assignments.scss',
})
export class ClientOfferAssignments
  implements OnInit, AfterViewInit, OnDestroy
{
  @Input({ required: true })
  client!: UserResponse;

  @Output()
  closed = new EventEmitter<void>();

  @ViewChild('assignmentsDialog', { static: true })
  private assignmentsDialog!: ElementRef<HTMLDialogElement>;

  private readonly service = inject(ClientOfferAssignmentService);
  private readonly destroyRef = inject(DestroyRef);

  readonly tracking = signal<ClientSubscriptionsResponse | null>(null);

  readonly loading = signal(false);
  readonly working = signal(false);
  readonly loadFailed = signal(false);
  readonly formOpen = signal(false);

  readonly error = signal('');
  readonly success = signal('');

  readonly search = signal('');
  readonly statusFilter = signal<StatusFilter>('ALL');
  readonly expiringSoonOnly = signal(false);

  readonly selection = signal<OfferAssignmentSelection>({
    request: null,
    valid: false,
    loading: false,
  });

  readonly currentClient = computed(
    () => this.tracking()?.client ?? this.client,
  );

  readonly summary = computed(
    () => this.tracking()?.summary ?? null,
  );

  readonly assignments = computed(
    () => this.tracking()?.assignments ?? [],
  );

  readonly busy = computed(
    () =>
      this.loading() ||
      this.working() ||
      this.selection().loading,
  );

  readonly eligibleClient = computed(
    () =>
      this.currentClient().role === 'USER' &&
      this.currentClient().status !== 'DISABLED',
  );

  readonly canAssign = computed(
    () =>
      !this.busy() &&
      !this.loadFailed() &&
      this.tracking() !== null &&
      this.eligibleClient() &&
      this.selection().valid &&
      this.selection().request !== null,
  );

  readonly filteredAssignments = computed(() => {
    const query = this.normalize(this.search().trim());
    const status = this.statusFilter();

    return this.assignments().filter((assignment) => {
      const matchesStatus =
        status === 'ALL' || assignment.status === status;

      const matchesSearch =
        !query ||
        this.normalize(assignment.offerName).includes(query) ||
        assignment.formations.some((formation) =>
          this.normalize(formation.title).includes(query),
        );

      const matchesExpiration =
        !this.expiringSoonOnly() ||
        assignment.formations.some(
          (formation) => formation.expiresSoon,
        );

      return matchesStatus && matchesSearch && matchesExpiration;
    });
  });

  ngOnInit(): void {
    this.refreshTracking();
  }

  ngAfterViewInit(): void {
    this.assignmentsDialog.nativeElement.showModal();
  }

  ngOnDestroy(): void {
    if (this.assignmentsDialog.nativeElement.open) {
      this.assignmentsDialog.nativeElement.close();
    }
  }

  loadSubscriptions(): void {
    if (this.busy()) {
      return;
    }

    this.refreshTracking();
  }

  onSearchChange(event: Event): void {
    this.search.set(
      (event.target as HTMLInputElement).value,
    );
  }

  onStatusFilterChange(event: Event): void {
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

  onExpiringSoonChange(event: Event): void {
    this.expiringSoonOnly.set(
      (event.target as HTMLInputElement).checked,
    );
  }

  resetFilters(): void {
    this.search.set('');
    this.statusFilter.set('ALL');
    this.expiringSoonOnly.set(false);
  }

  openAssignmentForm(): void {
    if (
      this.busy() ||
      this.loadFailed() ||
      !this.tracking() ||
      !this.eligibleClient()
    ) {
      return;
    }

    this.error.set('');
    this.success.set('');

    this.selection.set({
      request: null,
      valid: false,
      loading: false,
    });

    this.formOpen.set(true);
  }

  onSelectionChange(selection: OfferAssignmentSelection): void {
    if (!this.formOpen()) {
      return;
    }

    this.selection.set(selection);
  }

  cancelAssignment(): void {
    if (this.working()) {
      return;
    }

    this.formOpen.set(false);
    this.resetSelection();
    this.error.set('');
  }

  assign(): void {
    const request = this.selection().request;

    if (!this.canAssign() || !request) {
      return;
    }

    this.error.set('');
    this.success.set('');
    this.working.set(true);

    this.service
      .assign(this.currentClient().id, request)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: () => {
          this.formOpen.set(false);
          this.resetSelection();
          this.resetFilters();

          this.success.set('Offre attribuée avec succès.');

          // Recharger les compteurs, les dates et les états.
          this.refreshTracking();
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        },
      });
  }

  close(): void {
    if (this.working()) {
      return;
    }

    this.assignmentsDialog.nativeElement.close();
    this.closed.emit();
  }

  onDialogCancel(event: Event): void {
    event.preventDefault();
    this.close();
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

  private refreshTracking(): void {
    this.loading.set(true);
    this.loadFailed.set(false);
    this.error.set('');

    this.service
      .getSubscriptions(this.client.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (response) => {
          this.tracking.set(response);

          if (
            response.client.role !== 'USER' ||
            response.client.status === 'DISABLED'
          ) {
            this.formOpen.set(false);
            this.resetSelection();
          }
        },
        error: (error: HttpErrorResponse) => {
          this.loadFailed.set(true);
          this.error.set(this.errorMessage(error));
        },
      });
  }

  private resetSelection(): void {
    this.selection.set({
      request: null,
      valid: false,
      loading: false,
    });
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

      case 400: {
        const fields = error.error?.fieldErrors as
          Record<string, string> | undefined;

        return (
          (fields ? Object.values(fields)[0] : null) ??
          'Vérifiez les données envoyées.'
        );
      }

      case 401:
        return 'Votre session a expiré. Reconnectez-vous.';

      case 403:
        return 'Cette opération est réservée aux administrateurs.';

      case 404:
      case 409:
        return (
          error.error?.message ??
          "L’opération ne peut pas être effectuée."
        );

      default:
        return 'Une erreur est survenue. Réessayez.';
    }
  }
}