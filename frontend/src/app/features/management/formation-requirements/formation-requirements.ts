import {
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
  AfterViewInit,
} from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  catchError,
  finalize,
  of,
  Subject,
  switchMap,
} from 'rxjs';

import { FormationResponse } from '../../../core/models/formation.model';
import {
  FormationLevel,
  FormationRequirementsResponse,
  PrerequisiteOption,
} from '../../../core/models/formation-requirements.model';
import { FormationRequirementsService } from '../../../core/services/formation-requirements.service';

@Component({
  selector: 'app-formation-requirements',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './formation-requirements.html',
  styleUrl: './formation-requirements.scss',
})
export class FormationRequirements
  implements OnInit, AfterViewInit, OnDestroy
{
  @Input({ required: true })
  formation!: FormationResponse;

  @Output()
  closed = new EventEmitter<void>();

  @Output()
  saved = new EventEmitter<FormationRequirementsResponse>();

  @ViewChild('requirementsDialog', { static: true })
  private requirementsDialog!: ElementRef<HTMLDialogElement>;

  private readonly fb = inject(FormBuilder);
  private readonly service = inject(FormationRequirementsService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly optionsRequests = new Subject<FormationLevel>();

  readonly levels: FormationLevel[] = ['N1', 'N2', 'N3'];

  readonly loading = signal(false);
  readonly optionsLoading = signal(false);
  readonly working = signal(false);

  readonly busy = computed(
    () => this.loading() || this.optionsLoading() || this.working(),
  );

  readonly loadFailed = signal(false);
  readonly optionsFailed = signal(false);

  readonly error = signal('');
  readonly optionsError = signal('');

  readonly currentLevel = signal<FormationLevel>('N1');

  readonly selectedIds = signal<string[]>([]);
  readonly availableOptions = signal<PrerequisiteOption[]>([]);
  readonly knownOptions = signal<PrerequisiteOption[]>([]);

  readonly form = this.fb.nonNullable.group({
    level: this.fb.nonNullable.control<FormationLevel>(
      'N1',
      Validators.required,
    ),
  });

  readonly displayedOptions = computed(() => {
    const options = new Map<string, PrerequisiteOption>();

    // Les options normalement sélectionnables.
    for (const option of this.availableOptions()) {
      options.set(option.id, option);
    }

    // Conserver l'affichage des éléments déjà sélectionnés,
    // y compris un ancien prérequis archivé ou devenu incompatible.
    const selected = new Set(this.selectedIds());

    for (const option of this.knownOptions()) {
      if (selected.has(option.id) && !options.has(option.id)) {
        options.set(option.id, option);
      }
    }

    return [...options.values()].sort(
      (a, b) =>
        this.rank(a.level) - this.rank(b.level) ||
        a.title.localeCompare(b.title),
    );
  });

  readonly incompatibleSelections = computed(() => {
    const selected = new Set(this.selectedIds());

    return this.knownOptions().filter(
      (option) =>
        selected.has(option.id) &&
        this.rank(option.level) >= this.rank(this.currentLevel()),
    );
  });

  get archived(): boolean {
    return this.formation.status === 'ARCHIVED';
  }

  ngOnInit(): void {
    this.optionsRequests
      .pipe(
        switchMap((level) => {
          this.optionsLoading.set(true);
          this.optionsFailed.set(false);
          this.optionsError.set('');

          return this.service
            .getOptions(this.formation.id, level)
            .pipe(
              catchError((error: HttpErrorResponse) => {
                this.optionsFailed.set(true);
                this.optionsError.set(this.errorMessage(error));

                return of(null);
              }),
              finalize(() => this.optionsLoading.set(false)),
            );
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((options) => {
        if (options !== null) {
          this.availableOptions.set(options);
          this.rememberOptions(options);
        }
      });

    this.load();
  }

  ngAfterViewInit(): void {
    this.requirementsDialog.nativeElement.showModal();
  }

  ngOnDestroy(): void {
    if (this.requirementsDialog.nativeElement.open) {
      this.requirementsDialog.nativeElement.close();
    }
  }

  load(): void {
    if (this.busy()) {
      return;
    }

    this.loading.set(true);
    this.loadFailed.set(false);
    this.optionsFailed.set(false);
    this.error.set('');
    this.optionsError.set('');

    this.service
      .getRequirements(this.formation.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (response) => {
          this.form.reset(
            { level: response.level },
            { emitEvent: false },
          );

          this.currentLevel.set(response.level);

          this.selectedIds.set(
            response.prerequisites.map((option) => option.id),
          );

          this.knownOptions.set(response.prerequisites);
          this.availableOptions.set([]);

          if (!this.archived) {
            this.optionsRequests.next(response.level);
          }
        },
        error: (error: HttpErrorResponse) => {
          this.loadFailed.set(true);
          this.error.set(this.errorMessage(error));
        },
      });
  }

  onLevelChange(): void {
    if (this.archived || this.loading() || this.working()) {
      return;
    }

    const level = this.form.controls.level.value;

    this.currentLevel.set(level);
    this.error.set('');

    // Les sélections sont conservées pour que l'utilisateur
    // retire explicitement celles qui deviennent incompatibles.
    this.availableOptions.set([]);
    this.optionsRequests.next(level);
  }

  retryOptions(): void {
    if (this.busy() || this.archived) {
      return;
    }

    this.optionsRequests.next(this.currentLevel());
  }

  isSelected(id: string): boolean {
    return this.selectedIds().includes(id);
  }

  isIncompatible(option: PrerequisiteOption): boolean {
    return this.rank(option.level) >= this.rank(this.currentLevel());
  }

  togglePrerequisite(
    option: PrerequisiteOption,
    event: Event,
  ): void {
    if (this.busy() || this.archived) {
      return;
    }

    const checked = (event.target as HTMLInputElement).checked;

    if (checked && this.isIncompatible(option)) {
      return;
    }

    this.error.set('');

    this.selectedIds.update((current) =>
      checked
        ? [...new Set([...current, option.id])]
        : current.filter((id) => id !== option.id),
    );
  }

  save(): void {
    if (
      this.busy() ||
      this.archived ||
      this.loadFailed() ||
      this.optionsFailed()
    ) {
      return;
    }

    this.error.set('');
    this.form.markAllAsTouched();

    if (this.form.invalid) {
      return;
    }

    if (this.incompatibleSelections().length > 0) {
      this.error.set(
        'Retirez les prérequis dont le niveau est supérieur ' +
        'ou égal au niveau choisi.',
      );
      return;
    }

    this.working.set(true);

    this.service
      .update(this.formation.id, {
        level: this.form.controls.level.value,
        prerequisiteIds: this.selectedIds(),
      })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (response) => {
          this.requirementsDialog.nativeElement.close();
          this.saved.emit(response);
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

    this.requirementsDialog.nativeElement.close();
    this.closed.emit();
  }

  onDialogCancel(event: Event): void {
    event.preventDefault();
    this.close();
  }

  statusLabel(status: string): string {
    switch (status) {
      case 'DRAFT':
        return 'Brouillon';

      case 'PUBLISHED':
        return 'Publiée';

      case 'ARCHIVED':
        return 'Archivée';

      default:
        return status;
    }
  }

  private rememberOptions(options: PrerequisiteOption[]): void {
    const known = new Map(
      this.knownOptions().map((option) => [option.id, option]),
    );

    for (const option of options) {
      known.set(option.id, option);
    }

    this.knownOptions.set([...known.values()]);
  }

  private rank(level: FormationLevel): number {
    switch (level) {
      case 'N1':
        return 1;

      case 'N2':
        return 2;

      case 'N3':
        return 3;
    }
  }

  private errorMessage(error: HttpErrorResponse): string {
    switch (error.status) {
      case 0:
        return 'Impossible de contacter le serveur.';

      case 400:
        return 'Vérifiez le niveau et les prérequis sélectionnés.';

      case 401:
        return 'Votre session a expiré. Reconnectez-vous.';

      case 403:
        return "Vous n'avez pas accès à cette formation.";

      case 404:
        return 'Une formation est introuvable. Actualisez les données.';

      case 409:
        return (
          error.error?.message ??
          'Cette configuration est incompatible avec les formations existantes.'
        );

      default:
        return 'Une erreur est survenue. Réessayez.';
    }
  }
}