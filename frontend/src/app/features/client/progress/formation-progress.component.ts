import {
  Component,
  Input,
  Output,
  OnChanges,
  OnDestroy,
  inject,
  signal,
  EventEmitter
} from '@angular/core';

import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';

import { Subscription, finalize } from 'rxjs';

import {
  FormationProgressResponse,
  VideoProgressStatus
} from '../../../core/models/progress.model';

import { ClientProgressService } from '../../../core/services/client-progress.service';

@Component({
  selector: 'app-formation-progress',
  standalone: true,
  imports: [DatePipe, DecimalPipe],
  templateUrl: './formation-progress.component.html',
  styleUrl: './formation-progress.component.scss'
})
export class FormationProgressComponent
  implements OnChanges, OnDestroy {

  private readonly service = inject(ClientProgressService);

  @Input({ required: true })
  formationId = '';

  @Input()
  refreshToken = 0;

  @Input()
  selectedVideoId: string | null = null;

  @Output()
  readonly progressLoaded =
  new EventEmitter<FormationProgressResponse>();

  readonly data = signal<FormationProgressResponse | null>(null);
  readonly loading = signal(false);
  readonly error = signal('');

  private request?: Subscription;
  private loadedFormationId = '';
  private loadedRefreshToken = -1;

  ngOnChanges(): void {
    if (!this.formationId) {
      this.request?.unsubscribe();
      this.data.set(null);
      return;
    }

    const formationChanged =
      this.formationId !== this.loadedFormationId;

    const refreshChanged =
      this.refreshToken !== this.loadedRefreshToken;

    // Changer uniquement la vidéo sélectionnée ne relance pas le GET.
    if (formationChanged || refreshChanged) {
      if (formationChanged) {
        this.data.set(null);
      }

      this.loadedFormationId = this.formationId;
      this.loadedRefreshToken = this.refreshToken;

      this.load();
    }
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
      .getFormationProgress(this.formationId)
      .pipe(
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: response => {
          this.data.set(response);
          this.progressLoaded.emit(response);
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(
            error.status === 401
              ? 'Ta session a expiré.'
              : 'Impossible d’actualiser la progression.'
          );
        }
      });
  }

  statusLabel(status: VideoProgressStatus): string {
    switch (status) {
      case 'COMPLETED':
        return 'Terminée';

      case 'IN_PROGRESS':
        return 'En cours';

      default:
        return 'Non commencée';
    }
  }

  progressValue(value: number | null): number {
    return Math.max(0, Math.min(100, value ?? 0));
  }
}