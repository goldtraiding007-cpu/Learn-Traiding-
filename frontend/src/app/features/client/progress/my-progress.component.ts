import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal
} from '@angular/core';

import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';

import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import {
  FormationProgressResponse,
  MyProgressResponse
} from '../../../core/models/progress.model';

import { ClientProgressService } from '../../../core/services/client-progress.service';

type ProgressFilter =
  | 'ALL'
  | 'NOT_STARTED'
  | 'IN_PROGRESS'
  | 'COMPLETED';

@Component({
  selector: 'app-my-progress',
  standalone: true,
  imports: [DatePipe, DecimalPipe, RouterLink],
  templateUrl: './my-progress.component.html',
  styleUrl: './my-progress.component.scss'
})
export class MyProgressComponent implements OnInit {
  private readonly service = inject(ClientProgressService);
  private readonly destroyRef = inject(DestroyRef);

  readonly data = signal<MyProgressResponse | null>(null);
  readonly loading = signal(false);
  readonly error = signal('');

  readonly search = signal('');
  readonly status = signal<ProgressFilter>('ALL');

  readonly formations = computed(
    () => this.data()?.formations ?? []
  );

  readonly completedCount = computed(
    () => this.formations().filter(item => item.completed).length
  );

  readonly inProgressCount = computed(
    () => this.formations().filter(
      item => item.started && !item.completed
    ).length
  );

  readonly notStartedCount = computed(
    () => this.formations().filter(
      item => !item.started && !item.completed
    ).length
  );

  readonly filteredFormations = computed(() => {
    const query = this.search().trim().toLocaleLowerCase();
    const status = this.status();

    return this.formations().filter(item => {
      const matchesSearch =
        !query ||
        item.formationTitle.toLocaleLowerCase().includes(query);

      const matchesStatus =
        status === 'ALL' ||
        (status === 'COMPLETED' && item.completed) ||
        (
          status === 'IN_PROGRESS' &&
          item.started &&
          !item.completed
        ) ||
        (
          status === 'NOT_STARTED' &&
          !item.started &&
          !item.completed
        );

      return matchesSearch && matchesStatus;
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

    this.service.getMyProgress()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: response => this.data.set(response),
        error: (error: HttpErrorResponse) => {
          this.error.set(
            error.status === 401
              ? 'Ta session a expiré. Reconnecte-toi.'
              : 'Impossible de charger ta progression. Réessaie.'
          );
        }
      });
  }

  changeStatus(value: string): void {
    const allowed: ProgressFilter[] = [
      'ALL',
      'NOT_STARTED',
      'IN_PROGRESS',
      'COMPLETED'
    ];

    if (allowed.includes(value as ProgressFilter)) {
      this.status.set(value as ProgressFilter);
    }
  }

  statusLabel(item: FormationProgressResponse): string {
    if (item.completed) {
      return 'Terminée';
    }

    return item.started ? 'En cours' : 'Non commencée';
  }

  progressValue(value: number): number {
    return Math.max(0, Math.min(100, value));
  }
}