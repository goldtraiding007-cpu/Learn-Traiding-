import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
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
  ViewChild
} from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, forkJoin, of } from 'rxjs';

import {
  ContentAssignment,
  ContentManagerOption
} from '../../../core/models/content-assignment.model';
import { FormationResponse } from '../../../core/models/formation.model';
import { ContentAssignmentService } from '../../../core/services/content-assignment.service';

@Component({
  selector: 'app-formation-assignments',
  standalone: true,
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './formation-assignments.html',
  styleUrl: './formation-assignments.scss'
})
export class FormationAssignments
  implements OnInit, AfterViewInit, OnDestroy {

  @Input({ required: true })
  formation!: FormationResponse;

  @Output()
  closed = new EventEmitter<void>();

  @ViewChild('dialog', { static: true })
  private dialog!: ElementRef<HTMLDialogElement>;

  private readonly fb = inject(FormBuilder);
  private readonly service = inject(ContentAssignmentService);
  private readonly destroyRef = inject(DestroyRef);

  readonly assignments = signal<ContentAssignment[]>([]);
  readonly managers = signal<ContentManagerOption[]>([]);

  readonly loading = signal(false);
  readonly working = signal(false);
  readonly loadFailed = signal(false);

  readonly success = signal('');
  readonly error = signal('');

  readonly pendingRemoval = signal<ContentAssignment | null>(null);

  readonly busy = computed(
    () => this.loading() || this.working()
  );

  readonly availableManagers = computed(() => {
    const assignedIds = new Set(
      this.assignments().map(assignment => assignment.userId)
    );

    return this.managers().filter(
      manager => !assignedIds.has(manager.id)
    );
  });

  readonly form = this.fb.nonNullable.group({
    userId: ['', Validators.required]
  });

  get archived(): boolean {
    return this.formation.status === 'ARCHIVED';
  }

  ngOnInit(): void {
    this.load();
  }

  ngAfterViewInit(): void {
    this.dialog.nativeElement.showModal();
  }

  ngOnDestroy(): void {
    if (this.dialog.nativeElement.open) {
      this.dialog.nativeElement.close();
    }
  }

  load(): void {
    if (this.busy()) {
      return;
    }

    this.loading.set(true);
    this.loadFailed.set(false);
    this.error.set('');
    this.pendingRemoval.set(null);
    this.form.reset();

    forkJoin({
      assignments: this.service.getAssignments(this.formation.id),

      managers: this.archived
        ? of<ContentManagerOption[]>([])
        : this.service.getContentManagers()
    })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: result => {
          this.assignments.set(result.assignments);
          this.managers.set(result.managers);
        },

        error: (error: HttpErrorResponse) => {
          this.loadFailed.set(true);
          this.error.set(this.errorMessage(error));
        }
      });
  }

  assign(): void {
    if (
      this.busy()
      || this.archived
      || this.loadFailed()
    ) {
      return;
    }

    this.clearMessages();

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const userId = this.form.getRawValue().userId;

    if (!this.availableManagers().some(manager => manager.id === userId)) {
      this.error.set('Sélectionnez un Content Manager disponible.');
      return;
    }

    this.working.set(true);

    this.service.assign(this.formation.id, userId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: assignment => {
          this.assignments.update(
            assignments => [...assignments, assignment]
          );

          this.form.reset();
          this.pendingRemoval.set(null);

          this.success.set(
            'Content Manager affecté avec succès.'
          );
        },

        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        }
      });
  }

  askRemove(assignment: ContentAssignment): void {
    if (
      this.busy()
      || this.archived
      || this.loadFailed()
    ) {
      return;
    }

    this.clearMessages();
    this.pendingRemoval.set(assignment);
  }

  cancelRemoval(): void {
    if (this.busy()) {
      return;
    }

    this.pendingRemoval.set(null);
  }

  confirmRemoval(): void {
    const assignment = this.pendingRemoval();

    if (
      !assignment
      || this.busy()
      || this.archived
      || this.loadFailed()
    ) {
      return;
    }

    this.clearMessages();
    this.working.set(true);

    this.service.remove(
      this.formation.id,
      assignment.userId
    )
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: () => {
          this.assignments.update(assignments =>
            assignments.filter(
              item => item.userId !== assignment.userId
            )
          );

          this.pendingRemoval.set(null);

          this.success.set(
            'Affectation retirée avec succès.'
          );
        },

        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        }
      });
  }

  close(): void {
    if (this.busy()) {
      return;
    }

    this.dialog.nativeElement.close();
    this.closed.emit();
  }

  onCancel(event: Event): void {
    event.preventDefault();
    this.close();
  }

  private clearMessages(): void {
    this.success.set('');
    this.error.set('');
  }

  private errorMessage(error: HttpErrorResponse): string {
    switch (error.status) {
      case 0:
        return 'Impossible de contacter le serveur.';

      case 400:
        return 'Vérifiez le Content Manager sélectionné.';

      case 401:
        return 'Votre session a expiré.';

      case 403:
        return 'Seul un administrateur peut gérer les affectations.';

      case 404:
        return 'La formation ou le compte n’existe plus. Actualisez les données.';

      case 409:
        return error.error?.message
          ?? 'Les données ont changé. Actualisez les affectations.';

      default:
        return 'Une erreur est survenue. Réessayez.';
    }
  }
}