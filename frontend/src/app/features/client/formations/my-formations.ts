import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal
} from '@angular/core';

import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import {
  MyFormationResponse
} from '../../../core/models/my-formation.model';

import {
  MyFormationService
} from '../../../core/services/my-formation.service';

import {
  FORMATION_COVERS
} from '../../../core/config/course-media';

type LevelFilter = 'ALL' | 'N1' | 'N2' | 'N3';

type AccessFilter =
  | 'ALL'
  | 'ACCESSIBLE'
  | 'LOCKED'
  | 'EXPIRED'
  | 'PENDING_ACTIVATION'
  | 'UNAVAILABLE';

type SortOrder = 'TITLE_ASC' | 'TITLE_DESC' | 'LEVEL';

@Component({
  selector: 'app-my-formations',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './my-formations.html',
  styleUrl: './my-formations.scss'
})
export class MyFormations implements OnInit {
  private readonly service = inject(MyFormationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly formations = signal<MyFormationResponse[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');

  readonly search = signal('');
  readonly level = signal<LevelFilter>('ALL');
  readonly accessFilter = signal<AccessFilter>('ALL');
  readonly sortOrder = signal<SortOrder>('TITLE_ASC');

  readonly levels: {
    value: LevelFilter;
    label: string;
  }[] = [
    { value: 'ALL', label: 'Toutes' },
    { value: 'N1', label: 'Débutant' },
    { value: 'N2', label: 'Intermédiaire' },
    { value: 'N3', label: 'Avancé' }
  ];

  readonly accessibleCount = computed(() =>
    this.formations().filter(item => item.access.accessible).length
  );

  readonly filteredFormations = computed(() => {
    const query = this.search().trim().toLocaleLowerCase();

    const result = this.formations().filter(formation => {
      const matchesSearch =
        !query ||
        formation.title.toLocaleLowerCase().includes(query) ||
        (formation.description ?? '')
          .toLocaleLowerCase()
          .includes(query);

      const matchesLevel =
        this.level() === 'ALL' ||
        formation.level === this.level();

      const matchesAccess =
        this.accessFilter() === 'ALL' ||
        formation.access.status === this.accessFilter();

      return matchesSearch && matchesLevel && matchesAccess;
    });

    return result.sort((a, b) => {
      if (this.sortOrder() === 'TITLE_DESC') {
        return b.title.localeCompare(a.title, 'fr');
      }

      if (this.sortOrder() === 'LEVEL') {
        return (
          this.levelRank(a.level) - this.levelRank(b.level) ||
          a.title.localeCompare(b.title, 'fr')
        );
      }

      return a.title.localeCompare(b.title, 'fr');
    });
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    if (this.loading()) {
      return;
    }

    this.loading.set(true);
    this.error.set('');

    this.service.getMyFormations()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: response => {
          this.formations.set(response.formations);
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(
            error.status === 401
              ? 'Ta session a expiré. Reconnecte-toi.'
              : 'Impossible de charger tes formations. Réessaie.'
          );
        }
      });
  }

  setAccessFilter(value: string): void {
    const allowed: AccessFilter[] = [
      'ALL',
      'ACCESSIBLE',
      'LOCKED',
      'EXPIRED',
      'PENDING_ACTIVATION',
      'UNAVAILABLE'
    ];

    if (allowed.includes(value as AccessFilter)) {
      this.accessFilter.set(value as AccessFilter);
    }
  }

  setSortOrder(value: string): void {
    if (
      value === 'TITLE_ASC' ||
      value === 'TITLE_DESC' ||
      value === 'LEVEL'
    ) {
      this.sortOrder.set(value);
    }
  }

  coverFor(formationId: string): string | null {
    return FORMATION_COVERS[formationId] ?? null;
  }

  levelLabel(level: string): string {
    switch (level) {
      case 'N1':
        return 'Débutant';

      case 'N2':
        return 'Intermédiaire';

      case 'N3':
        return 'Avancé';

      default:
        return level;
    }
  }

  accessLabel(status: string): string {
    switch (status) {
      case 'ACCESSIBLE':
        return 'Accessible';

      case 'LOCKED':
        return 'Verrouillée';

      case 'EXPIRED':
        return 'Accès expiré';

      case 'PENDING_ACTIVATION':
        return 'En attente';

      default:
        return 'Indisponible';
    }
  }

  private levelRank(level: string): number {
    switch (level) {
      case 'N1':
        return 1;

      case 'N2':
        return 2;

      case 'N3':
        return 3;

      default:
        return 4;
    }
  }
}