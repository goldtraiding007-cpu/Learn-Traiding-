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

import {
  ClientProgressService
} from '../../../core/services/client-progress.service';

import {
  FORMATION_COVERS
} from '../../../core/config/course-media';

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
  readonly loading = signal(true);
  readonly error = signal('');

  readonly formations = computed(() =>
    [...(this.data()?.formations ?? [])].sort(
      (a, b) =>
        a.formationTitle.localeCompare(b.formationTitle, 'fr')
    )
  );

  readonly totalCount = computed(
    () => this.formations().length
  );

  readonly notStartedCount = computed(
    () => this.formations().filter(
      formation => !formation.started && !formation.completed
    ).length
  );

  readonly inProgressCount = computed(
    () => this.formations().filter(
      formation => formation.started && !formation.completed
    ).length
  );

  readonly completedCount = computed(
    () => this.formations().filter(
      formation => formation.completed
    ).length
  );

  ngOnInit(): void {
    this.service.getMyProgress()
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
              : 'Impossible de charger ta progression.'
          );
        }
      });
  }

  coverFor(formationId: string): string | null {
    return FORMATION_COVERS[formationId] ?? null;
  }

  statusLabel(formation: FormationProgressResponse): string {
    if (formation.completed) {
      return 'Terminée';
    }

    return formation.started ? 'En cours' : 'Non commencée';
  }

  progressValue(value: number): number {
    if (!Number.isFinite(value)) {
      return 0;
    }

    return Math.max(0, Math.min(100, value));
  }
}