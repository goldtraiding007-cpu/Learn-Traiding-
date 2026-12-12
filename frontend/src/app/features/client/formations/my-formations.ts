import {
  Component,
  computed,
  DestroyRef,
  ElementRef,
  inject,
  OnDestroy,
  OnInit,
  signal,
  ViewChild,
} from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import {
  FormationAccessStatus,
  MyFormationResponse,
  MyFormationsResponse,
} from '../../../core/models/my-formation.model';
import {
  FormationLevel,
} from '../../../core/models/formation-requirements.model';
import {
  OfferAssignmentStatus,
} from '../../../core/models/offer-assignment.model';
import { MyFormationService } from '../../../core/services/my-formation.service';

type AccessFilter = 'ALL' | FormationAccessStatus;
type LevelFilter = 'ALL' | FormationLevel;

@Component({
  selector: 'app-my-formations',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './my-formations.html',
  styleUrl: './my-formations.scss',
})
export class MyFormations implements OnInit, OnDestroy {
  private readonly service = inject(MyFormationService);
  private readonly destroyRef = inject(DestroyRef);

  @ViewChild('detailsDialog', { static: true })
  private detailsDialog!: ElementRef<HTMLDialogElement>;

  private readonly router = inject(Router);

  readonly data = signal<MyFormationsResponse | null>(null);

  readonly loading = signal(false);
  readonly checkingAccess = signal(false);

  readonly busy = computed(
    () => this.loading() || this.checkingAccess(),
  );

  readonly error = signal('');
  readonly detailsError = signal('');

  readonly search = signal('');
  readonly statusFilter = signal<AccessFilter>('ALL');
  readonly levelFilter = signal<LevelFilter>('ALL');
  readonly expiringSoonOnly = signal(false);

  readonly selectedFormation =
    signal<MyFormationResponse | null>(null);

  readonly modalOpen = computed(
    () => this.selectedFormation() !== null,
  );

  readonly formations = computed(
    () => this.data()?.formations ?? [],
  );

  readonly counters = computed(() => {
    const formations = this.formations();

    return {
      total: formations.length,
      accessible: formations.filter(
        (formation) => formation.access.status === 'ACCESSIBLE',
      ).length,
      locked: formations.filter(
        (formation) => formation.access.status === 'LOCKED',
      ).length,
      expired: formations.filter(
        (formation) => formation.access.status === 'EXPIRED',
      ).length,
      pending: formations.filter(
        (formation) =>
          formation.access.status === 'PENDING_ACTIVATION',
      ).length,
      unavailable: formations.filter(
        (formation) => formation.access.status === 'UNAVAILABLE',
      ).length,
    };
  });

  readonly filteredFormations = computed(() => {
    const query = this.normalize(this.search().trim());

    return this.formations().filter((formation) => {
      const matchesSearch =
        !query ||
        this.normalize(formation.title).includes(query) ||
        this.normalize(formation.description).includes(query);

      const matchesStatus =
        this.statusFilter() === 'ALL' ||
        formation.access.status === this.statusFilter();

      const matchesLevel =
        this.levelFilter() === 'ALL' ||
        formation.level === this.levelFilter();

      const matchesExpiration =
        !this.expiringSoonOnly() ||
        formation.access.expiresSoon;

      return (
        matchesSearch &&
        matchesStatus &&
        matchesLevel &&
        matchesExpiration
      );
    });
  });

  ngOnInit(): void {
    this.loadFormations();
  }

  ngOnDestroy(): void {
    if (this.detailsDialog.nativeElement.open) {
      this.detailsDialog.nativeElement.close();
    }
  }

  loadFormations(): void {
    if (this.busy()) {
      return;
    }

    this.loading.set(true);
    this.error.set('');

    this.service
      .getMyFormations()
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

  viewDetails(formation: MyFormationResponse): void {
    if (this.busy()) {
      return;
    }

    this.detailsError.set('');
    this.selectedFormation.set(formation);

    if (!this.detailsDialog.nativeElement.open) {
      this.detailsDialog.nativeElement.showModal();
    }

    this.refreshSelectedAccess();
  }

  refreshSelectedAccess(): void {
    const formation = this.selectedFormation();

    if (!formation || this.busy()) {
      return;
    }

    this.detailsError.set('');
    this.checkingAccess.set(true);

    this.service
      .getAccess(formation.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.checkingAccess.set(false)),
      )
      .subscribe({
        next: (access) => {
          this.data.update((current) => {
            if (!current) {
              return current;
            }

            return {
              ...current,
              formations: current.formations.map((item) =>
                item.id === formation.id
                  ? { ...item, access }
                  : item,
              ),
            };
          });

          // Ne pas rouvrir une fenêtre fermée pendant la requête.
          if (this.selectedFormation()?.id === formation.id) {
            this.selectedFormation.update((current) =>
              current ? { ...current, access } : current,
            );
          }
        },
        error: (error: HttpErrorResponse) => {
          if (this.selectedFormation()?.id === formation.id) {
            this.detailsError.set(this.errorMessage(error));
          }
        },
      });
  }

  closeDetails(): void {
    if (this.detailsDialog.nativeElement.open) {
      this.detailsDialog.nativeElement.close();
    }

    this.selectedFormation.set(null);
    this.detailsError.set('');
  }

  onDialogCancel(event: Event): void {
    event.preventDefault();
    this.closeDetails();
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
      value === 'ACCESSIBLE' ||
      value === 'LOCKED' ||
      value === 'EXPIRED' ||
      value === 'PENDING_ACTIVATION' ||
      value === 'UNAVAILABLE'
    ) {
      this.statusFilter.set(value);
    }
  }

  onLevelChange(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;

    if (
      value === 'ALL' ||
      value === 'N1' ||
      value === 'N2' ||
      value === 'N3'
    ) {
      this.levelFilter.set(value);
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
    this.levelFilter.set('ALL');
    this.expiringSoonOnly.set(false);
  }

  statusLabel(status: FormationAccessStatus): string {
    switch (status) {
      case 'ACCESSIBLE':
        return 'Accessible';

      case 'LOCKED':
        return 'Verrouillée';

      case 'EXPIRED':
        return 'Expirée';

      case 'PENDING_ACTIVATION':
        return 'En attente';

      case 'UNAVAILABLE':
        return 'Indisponible';
    }
  }

  openFormation(formation: MyFormationResponse): void {
    if (this.busy() || !formation.access.accessible) {
      return;
    }

    void this.router.navigate([
      '/client/formations',
      formation.id,
      'learn',
    ]);
  }

  rightStatusLabel(status: OfferAssignmentStatus): string {
    switch (status) {
      case 'ACTIVE':
        return 'Actif';

      case 'EXPIRED':
        return 'Expiré';

      case 'PENDING_ACTIVATION':
        return 'En attente';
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
        return 'Cet espace est réservé aux clients actifs.';

      case 404:
        return 'Cette formation n’est plus disponible dans vos droits. Actualisez la liste.';

      default:
        return 'Impossible de charger les informations. Réessayez.';
    }
  }
}