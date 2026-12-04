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
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, forkJoin } from 'rxjs';

import { FormationResponse } from '../../../core/models/formation.model';
import { FormationModuleResponse } from '../../../core/models/formation-module.model';
import { FormationService } from '../../../core/services/formation.service';
import { FormationModuleService } from '../../../core/services/formation-module.service';
import { Router } from '@angular/router';

type ModuleField = 'title' | 'description';
type ModalMode = 'form' | 'delete' | null;

function notBlank(control: AbstractControl): ValidationErrors | null {
  const value = control.value;

  return typeof value === 'string' && value.trim().length > 0
    ? null
    : { notBlank: true };
}

@Component({
  selector: 'app-formation-modules',
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './formation-modules.html',
  styleUrl: './formation-modules.scss',
})
export class FormationModules implements OnInit, OnDestroy {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly formationService = inject(FormationService);
  private readonly moduleService = inject(FormationModuleService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly router = inject(Router);

  @ViewChild('moduleDialog', { static: true })
  private moduleDialog!: ElementRef<HTMLDialogElement>;

  readonly formation = signal<FormationResponse | null>(null);
  readonly modules = signal<FormationModuleResponse[]>([]);

  readonly loading = signal(false);
  readonly working = signal(false);
  readonly busy = computed(() => this.loading() || this.working());

  readonly loadFailed = signal(false);
  readonly success = signal('');
  readonly error = signal('');

  readonly modalMode = signal<ModalMode>(null);
  readonly modalOpen = computed(() => this.modalMode() !== null);

  readonly editingId = signal<string | null>(null);
  readonly pendingDeletion = signal<FormationModuleResponse | null>(null);

  readonly serverErrors = signal<Record<string, string>>({});

  readonly archived = computed(
    () => this.formation()?.status === 'ARCHIVED',
  );

  readonly form = this.fb.nonNullable.group({
    title: [
      '',
      [
        Validators.required,
        notBlank,
        Validators.maxLength(200),
      ],
    ],
    description: ['', Validators.maxLength(10000)],
  });

  private formationId = '';

  ngOnInit(): void {
    this.formationId =
      this.route.snapshot.paramMap.get('formationId') ?? '';

    if (!this.formationId) {
      this.loadFailed.set(true);
      this.error.set('Identifiant de formation manquant.');
      return;
    }

    this.loadModules();
  }

  ngOnDestroy(): void {
    if (this.moduleDialog.nativeElement.open) {
      this.moduleDialog.nativeElement.close();
    }
  }

  openVideos(module: FormationModuleResponse): void {
    if (this.busy()) {
      return;
    }

    const formation = this.formation();

    if (!formation) {
      return;
    }

    void this.router.navigate([
      '/management/formations',
      formation.id,
      'modules',
      module.id,
      'videos',
    ]);
  }

  loadModules(): void {
    if (this.busy() || !this.formationId) {
      return;
    }

    this.clearMessages();
    this.loading.set(true);
    this.loadFailed.set(false);

    forkJoin({
      formation: this.formationService.getById(this.formationId),
      modules: this.moduleService.getModules(this.formationId),
    })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (result) => {
          this.formation.set(result.formation);
          this.modules.set(this.sortModules(result.modules));
        },
        error: (error: HttpErrorResponse) => {
          this.loadFailed.set(true);
          this.error.set(this.errorMessage(error));
        },
      });
  }

  openCreate(): void {
    if (!this.canModify()) {
      return;
    }

    this.clearMessages();
    this.editingId.set(null);
    this.pendingDeletion.set(null);

    this.form.reset({
      title: '',
      description: '',
    });

    this.openDialog('form');
  }

  openEdit(module: FormationModuleResponse): void {
    if (!this.canModify()) {
      return;
    }

    this.clearMessages();
    this.editingId.set(module.id);
    this.pendingDeletion.set(null);

    this.form.reset({
      title: module.title,
      description: module.description ?? '',
    });

    this.openDialog('form');
  }

  saveModule(): void {
    if (!this.canModify()) {
      return;
    }

    this.clearMessages();
    this.form.markAllAsTouched();

    if (this.form.invalid) {
      return;
    }

    const values = this.form.getRawValue();

    const request = {
      title: values.title.trim(),
      description: values.description.trim(),
    };

    const moduleId = this.editingId();

    const operation = moduleId
      ? this.moduleService.update(
          this.formationId,
          moduleId,
          request,
        )
      : this.moduleService.create(this.formationId, request);

    this.working.set(true);

    operation
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (savedModule) => {
          this.modules.update((current) =>
            this.sortModules([
              ...current.filter((module) => module.id !== savedModule.id),
              savedModule,
            ]),
          );

          this.resetDialog();

          this.success.set(
            moduleId
              ? 'Module modifié avec succès.'
              : 'Module créé avec succès.',
          );
        },
        error: (error: HttpErrorResponse) => {
          this.serverErrors.set(error.error?.fieldErrors ?? {});
          this.error.set(this.errorMessage(error));
        },
      });
  }

  askDelete(module: FormationModuleResponse): void {
    if (!this.canModify()) {
      return;
    }

    this.clearMessages();
    this.editingId.set(null);
    this.pendingDeletion.set(module);

    this.openDialog('delete');
  }

  confirmDelete(): void {
    if (!this.canModify()) {
      return;
    }

    const module = this.pendingDeletion();

    if (!module) {
      return;
    }

    this.clearMessages();
    this.working.set(true);

    this.moduleService
      .delete(this.formationId, module.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: () => {
          this.modules.update((current) =>
            current
              .filter((item) => item.id !== module.id)
              .map((item, index) => ({
                ...item,
                position: index + 1,
              })),
          );

          this.resetDialog();
          this.success.set('Module supprimé avec succès.');
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        },
      });
  }

  moveUp(module: FormationModuleResponse): void {
    this.move(module, -1);
  }

  moveDown(module: FormationModuleResponse): void {
    this.move(module, 1);
  }

  closeModal(): void {
    if (this.busy()) {
      return;
    }

    this.resetDialog();
    this.error.set('');
  }

  onDialogCancel(event: Event): void {
    event.preventDefault();
    this.closeModal();
  }

  fieldError(field: ModuleField): string {
    const serverError = this.serverErrors()[field];

    if (serverError) {
      return serverError;
    }

    const control = this.form.controls[field];

    if (!control.touched) {
      return '';
    }

    if (control.hasError('required') || control.hasError('notBlank')) {
      return 'Le titre est obligatoire.';
    }

    if (control.hasError('maxlength')) {
      return field === 'title'
        ? 'Le titre ne doit pas dépasser 200 caractères.'
        : 'La description ne doit pas dépasser 10000 caractères.';
    }

    return '';
  }

  private move(
    module: FormationModuleResponse,
    direction: -1 | 1,
  ): void {
    if (!this.canModify()) {
      return;
    }

    const current = this.modules();

    const index = current.findIndex((item) => item.id === module.id);
    const targetIndex = index + direction;

    if (
      index < 0 ||
      targetIndex < 0 ||
      targetIndex >= current.length
    ) {
      return;
    }

    const reordered = [...current];

    [reordered[index], reordered[targetIndex]] = [
      reordered[targetIndex],
      reordered[index],
    ];

    this.clearMessages();
    this.working.set(true);

    this.moduleService
      .reorder(
        this.formationId,
        reordered.map((item) => item.id),
      )
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (result) => {
          this.modules.set(this.sortModules(result));
          this.success.set('Ordre des modules enregistré.');
        },
        error: (error: HttpErrorResponse) => {
          // L'ordre affiché reste inchangé si l'API échoue.
          this.error.set(this.errorMessage(error));
        },
      });
  }

  private canModify(): boolean {
    return (
      !this.busy() &&
      !this.loadFailed() &&
      this.formation() !== null &&
      !this.archived()
    );
  }

  private openDialog(mode: Exclude<ModalMode, null>): void {
    this.modalMode.set(mode);

    if (!this.moduleDialog.nativeElement.open) {
      this.moduleDialog.nativeElement.showModal();
    }
  }

  private resetDialog(): void {
    if (this.moduleDialog.nativeElement.open) {
      this.moduleDialog.nativeElement.close();
    }

    this.modalMode.set(null);
    this.editingId.set(null);
    this.pendingDeletion.set(null);
    this.serverErrors.set({});

    this.form.reset({
      title: '',
      description: '',
    });
  }

  private clearMessages(): void {
    this.success.set('');
    this.error.set('');
    this.serverErrors.set({});
  }

  private sortModules(
    modules: FormationModuleResponse[],
  ): FormationModuleResponse[] {
    return [...modules].sort((a, b) => a.position - b.position);
  }

  private errorMessage(error: HttpErrorResponse): string {
    switch (error.status) {
      case 0:
        return 'Impossible de contacter le serveur.';

      case 400:
        return 'Vérifiez les informations saisies.';

      case 401:
        return 'Votre session a expiré. Reconnectez-vous.';

      case 403:
        return "Vous n'avez pas accès à cette formation. Votre affectation a peut-être été retirée.";

      case 404:
        return 'Formation ou module introuvable. Actualisez la liste.';

      case 409:
        return (
          error.error?.message ??
          "L'opération est impossible. Actualisez la liste puis réessayez."
        );

      default:
        return 'Une erreur est survenue. Réessayez.';
    }
  }
}