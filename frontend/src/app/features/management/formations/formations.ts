import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  computed,
  DestroyRef,
  HostListener,
  inject,
  OnInit,
  signal
} from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { Router } from '@angular/router';
import { FormationRequirements } from '../formation-requirements/formation-requirements';
import {
  FormationRequirementsResponse,
} from '../../../core/models/formation-requirements.model';
import {
  FormationAssignments
} from '../formation-assignments/formation-assignments';

import {
  FormationResponse,
  FormationStatus
} from '../../../core/models/formation.model';
import { FormationService } from '../../../core/services/formation.service';

type ConfirmationAction = 'publish' | 'archive';

interface FormationConfirmation {
  action: ConfirmationAction;
  formation: FormationResponse;
}

const notBlank: ValidatorFn = (
  control: AbstractControl
): ValidationErrors | null =>
  typeof control.value === 'string'
  && control.value.trim().length > 0
    ? null
    : { blank: true };

@Component({
  selector: 'app-formations',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    DatePipe,
    FormationAssignments,
    FormationRequirements,
  ],
  templateUrl: './formations.html',
  styleUrl: './formations.scss'
})
export class Formations implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly service = inject(FormationService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly formations = signal<FormationResponse[]>([]);

  readonly loading = signal(false);
  readonly working = signal(false);

  readonly busy = computed(
    () => this.loading() || this.working()
  );

  readonly formOpen = signal(false);
  readonly editingId = signal<string | null>(null);
  readonly selectedFormation = signal<FormationResponse | null>(null);
  readonly requirementsFormation =
    signal<FormationResponse | null>(null);
  readonly confirmation = signal<FormationConfirmation | null>(null);
  readonly assignmentsFormation = signal<FormationResponse | null>(null);
  readonly isAdmin = computed(
    () => this.auth.user()?.role === 'ADMIN'
  );

  readonly modalOpen = computed(
    () =>
      this.formOpen() ||
      this.selectedFormation() !== null ||
      this.confirmation() !== null ||
      this.assignmentsFormation() !== null ||
      this.requirementsFormation() !== null,
  );

  readonly success = signal('');
  readonly error = signal('');
  readonly listError = signal('');

  readonly serverErrors = signal<Record<string, string>>({});

  readonly form = this.fb.nonNullable.group({
    title: ['', [
      Validators.required,
      notBlank,
      Validators.maxLength(200)
    ]],

    description: ['', [
      Validators.maxLength(10000)
    ]]
  });

  ngOnInit(): void {
    this.loadFormations();
  }

 @HostListener('document:keydown.escape')
  closeOnEscape(): void {
    if (
      this.assignmentsFormation() ||
      this.requirementsFormation()
    ) {
      return;
    }

    this.closeModal();
  }

  openModules(formation: FormationResponse): void {
    if (this.busy()) {
      return;
    }

    void this.router.navigate([
      '/management/formations',
      formation.id,
      'modules',
    ]);
  }

  statusLabel(status: FormationStatus): string {
    switch (status) {
      case 'DRAFT':
        return 'Brouillon';

      case 'PUBLISHED':
        return 'Publiée';

      case 'ARCHIVED':
        return 'Archivée';
    }
  }

  loadFormations(): void {
    if (this.busy()) {
      return;
    }

    this.loading.set(true);
    this.listError.set('');

    this.service.getFormations()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: formations => this.formations.set(formations),

        error: (error: HttpErrorResponse) => {
          this.listError.set(this.errorMessage(error));
        }
      });
  }

  openCreate(): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.resetPanels();
    this.formOpen.set(true);
  }

  viewFormation(id: string): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.resetPanels();
    this.working.set(true);

    this.service.getById(id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: formation => {
          this.replaceInList(formation);
          this.selectedFormation.set(formation);
        },

        error: (error: HttpErrorResponse) => {
          this.handleError(error);
        }
      });
  }

  editFormation(id: string): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.resetPanels();
    this.working.set(true);

    this.service.getById(id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: formation => {
          this.replaceInList(formation);

          if (formation.status === 'ARCHIVED') {
            this.error.set(
              'Une formation archivée ne peut plus être modifiée.'
            );
            return;
          }

          this.editingId.set(formation.id);

          this.form.reset({
            title: formation.title,
            description: formation.description
          });

          this.formOpen.set(true);
        },

        error: (error: HttpErrorResponse) => {
          this.handleError(error);
        }
      });
  }

  saveFormation(): void {
    if (this.busy() || !this.formOpen()) {
      return;
    }

    this.clearMessages();

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const values = this.form.getRawValue();
    const id = this.editingId();

    const request = {
      title: values.title.trim(),
      description: values.description.trim()
    };

    const operation$ = id
      ? this.service.update(id, request)
      : this.service.create(request);

    this.working.set(true);

    operation$
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: formation => {
          this.replaceInList(formation);
          this.resetPanels();

          this.success.set(
            id
              ? 'Formation modifiée avec succès.'
              : 'Formation créée avec succès.'
          );
        },

        error: (error: HttpErrorResponse) => {
          this.handleError(error);
        }
      });
  }

  askPublish(formation: FormationResponse): void {
    if (this.busy() || formation.status !== 'DRAFT') {
      return;
    }

    this.clearMessages();
    this.resetPanels();

    this.confirmation.set({
      action: 'publish',
      formation
    });
  }

  askArchive(formation: FormationResponse): void {
    if (this.busy() || formation.status === 'ARCHIVED') {
      return;
    }

    this.clearMessages();
    this.resetPanels();

    this.confirmation.set({
      action: 'archive',
      formation
    });
  }

  confirmAction(): void {
    const confirmation = this.confirmation();

    if (!confirmation || this.busy()) {
      return;
    }

    this.clearMessages();
    this.working.set(true);

    const operation$ = confirmation.action === 'publish'
      ? this.service.publish(confirmation.formation.id)
      : this.service.archive(confirmation.formation.id);

    operation$
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: formation => {
          this.replaceInList(formation);
          this.resetPanels();

          this.success.set(
            confirmation.action === 'publish'
              ? 'Formation publiée avec succès.'
              : 'Formation archivée avec succès.'
          );
        },

        error: (error: HttpErrorResponse) => {
          this.handleError(error);
        }
      });
  }

  closeModal(): void {
    if (this.busy()) {
      return;
    }

    this.resetPanels();
    this.clearMessages();
  }

  fieldError(name: 'title' | 'description'): string {
    const serverError = this.serverErrors()[name];

    if (serverError) {
      return serverError;
    }

    const control = this.form.controls[name];

    if (!control.touched || !control.errors) {
      return '';
    }

    if (
      control.hasError('required')
      || control.hasError('blank')
    ) {
      return 'Le titre est obligatoire.';
    }

    if (control.hasError('maxlength')) {
      return name === 'title'
        ? 'Le titre ne doit pas dépasser 200 caractères.'
        : 'La description ne doit pas dépasser 10000 caractères.';
    }

    return 'Valeur invalide.';
  }

  private replaceInList(formation: FormationResponse): void {
    this.formations.update(formations => {
      const exists = formations.some(
        item => item.id === formation.id
      );

      return exists
        ? formations.map(item =>
            item.id === formation.id ? formation : item
          )
        : [formation, ...formations];
    });
  }

  private resetPanels(): void {
    this.formOpen.set(false);
    this.editingId.set(null);
    this.selectedFormation.set(null);
    this.confirmation.set(null);
    this.assignmentsFormation.set(null);
    this.requirementsFormation.set(null);

    this.form.reset({
      title: '',
      description: ''
    });

    this.serverErrors.set({});
  }

  private clearMessages(): void {
    this.error.set('');
    this.success.set('');
    this.serverErrors.set({});
  }

  private handleError(error: HttpErrorResponse): void {
    if (error.status === 400) {
      this.serverErrors.set(
        error.error?.fieldErrors ?? {}
      );
    }

    if (error.status === 404) {
      this.resetPanels();
    }

    this.error.set(this.errorMessage(error));
  }

  private errorMessage(error: HttpErrorResponse): string {
    switch (error.status) {
      case 0:
        return 'Impossible de contacter le serveur.';

      case 400:
        return 'Vérifiez les données envoyées.';

      case 401:
        return 'Votre session a expiré. Reconnectez-vous.';

      case 403:
        return 'Accès refusé. Vérifiez vos droits et votre affectation.';

      case 404:
        return "La formation demandée n'existe plus. Actualisez la liste.";

      case 409:
        return error.error?.message
          ?? 'Cette opération est incompatible avec l’état de la formation.';

      default:
        return 'Une erreur est survenue. Réessayez.';
    }
  }

   
  openAssignments(formation: FormationResponse): void {
    if (this.busy() || !this.isAdmin()) {
      return;
    }

    this.clearMessages();
    this.resetPanels();

    this.assignmentsFormation.set(formation);
  }

  closeAssignments(): void {
    this.assignmentsFormation.set(null);
  }

  openRequirements(formation: FormationResponse): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.resetPanels();
    this.requirementsFormation.set(formation);
  }

  closeRequirements(): void {
    this.requirementsFormation.set(null);
  }

  onRequirementsSaved(
    response: FormationRequirementsResponse,
  ): void {
    this.requirementsFormation.set(null);

    // Recharger pour récupérer aussi updatedAt et les autres
    // informations renvoyées par FormationResponse.
    this.loadFormations();
  }
}