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
import { CurrencyPipe, DatePipe } from '@angular/common';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, forkJoin } from 'rxjs';

import {
  CommercialOfferRequest,
  CommercialOfferResponse,
  OfferFormationOption,
} from '../../../core/models/commercial-offer.model';
import { CommercialOfferService } from '../../../core/services/commercial-offer.service';

type ModalMode = 'form' | 'details' | null;

function notBlank(control: AbstractControl): ValidationErrors | null {
  return typeof control.value === 'string' &&
    control.value.trim().length > 0
    ? null
    : { notBlank: true };
}

function integer(control: AbstractControl): ValidationErrors | null {
  if (control.value === null || control.value === '') {
    return null;
  }

  return Number.isInteger(control.value)
    ? null
    : { integer: true };
}

@Component({
  selector: 'app-offers',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    CurrencyPipe,
    DatePipe,
  ],
  templateUrl: './offers.html',
  styleUrl: './offers.scss',
})
export class Offers implements OnInit, OnDestroy {
  private readonly fb = inject(FormBuilder);
  private readonly service = inject(CommercialOfferService);
  private readonly destroyRef = inject(DestroyRef);

  @ViewChild('offerDialog', { static: true })
  private offerDialog!: ElementRef<HTMLDialogElement>;

  readonly offers = signal<CommercialOfferResponse[]>([]);
  readonly formationOptions = signal<OfferFormationOption[]>([]);
  readonly selectedFormationIds = signal<string[]>([]);

  readonly loading = signal(false);
  readonly working = signal(false);
  readonly busy = computed(() => this.loading() || this.working());

  readonly loadFailed = signal(false);

  readonly success = signal('');
  readonly error = signal('');
  readonly serverErrors = signal<Record<string, string>>({});

  readonly modalMode = signal<ModalMode>(null);
  readonly modalOpen = computed(() => this.modalMode() !== null);

  readonly editingId = signal<string | null>(null);
  readonly selectedOffer = signal<CommercialOfferResponse | null>(null);

  readonly formationChoice = this.fb.nonNullable.control('');

  readonly formationRows = this.fb.array<
    ReturnType<Offers['createFormationRow']>
  >([], Validators.required);

  readonly form = this.fb.group({
    name: this.fb.nonNullable.control('', [
      Validators.required,
      notBlank,
      Validators.maxLength(200),
    ]),
    description: this.fb.nonNullable.control('', [
      Validators.maxLength(10000),
    ]),
    price: this.fb.control<number | null>(null, [
      Validators.required,
      Validators.min(0),
      Validators.max(9999999999.99),
      Validators.pattern(/^\d{1,10}(\.\d{1,2})?$/),
    ]),
    coachingIncluded: this.fb.nonNullable.control(false),
    coachingSessions: this.fb.nonNullable.control(0),
    coachingDescription: this.fb.nonNullable.control(''),
    formations: this.formationRows,
  });

  readonly availableFormations = computed(() => {
    const selected = new Set(this.selectedFormationIds());

    return this.formationOptions().filter(
      (option) =>
        option.status !== 'ARCHIVED' &&
        !selected.has(option.id),
    );
  });

  ngOnInit(): void {
    this.applyCoachingValidators();
    this.loadOffers();
  }

  ngOnDestroy(): void {
    if (this.offerDialog.nativeElement.open) {
      this.offerDialog.nativeElement.close();
    }
  }

  loadOffers(): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.loading.set(true);
    this.loadFailed.set(false);

    this.service
      .getOffers()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (offers) => this.offers.set(offers),
        error: (error: HttpErrorResponse) => {
          this.loadFailed.set(true);
          this.error.set(this.errorMessage(error));
        },
      });
  }

  openCreate(): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.working.set(true);

    this.service
      .getFormationOptions()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (options) => {
          this.resetForm();
          this.editingId.set(null);
          this.formationOptions.set(options);
          this.openDialog('form');
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        },
      });
  }

  openEdit(offer: CommercialOfferResponse): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.working.set(true);

    forkJoin({
      offer: this.service.getById(offer.id),
      options: this.service.getFormationOptions(),
    })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (result) => {
          this.resetForm();

          const current = result.offer;
          this.editingId.set(current.id);

          // Ajouter les anciennes formations archivées pour
          // pouvoir les afficher et éventuellement les retirer.
          const options = new Map(
            result.options.map((option) => [option.id, option]),
          );

          for (const formation of current.formations) {
            if (!options.has(formation.formationId)) {
              options.set(formation.formationId, {
                id: formation.formationId,
                title: formation.title,
                level: formation.level,
                status: formation.status,
              });
            }

            this.formationRows.push(
              this.createFormationRow(
                formation.formationId,
                formation.accessDurationMonths,
              ),
            );
          }

          this.formationOptions.set([...options.values()]);
          this.syncSelectedIds();

          this.form.patchValue({
            name: current.name,
            description: current.description,
            price: current.price,
            coachingIncluded: current.coachingIncluded,
            coachingSessions: current.coachingSessions,
            coachingDescription: current.coachingDescription,
          });

          this.applyCoachingValidators();
          this.openDialog('form');
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        },
      });
  }

  viewOffer(offer: CommercialOfferResponse): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.working.set(true);

    this.service
      .getById(offer.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (result) => {
          this.selectedOffer.set(result);
          this.openDialog('details');
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        },
      });
  }

  addFormation(): void {
    if (this.busy()) {
      return;
    }

    const id = this.formationChoice.value;

    const option = this.availableFormations().find(
      (formation) => formation.id === id,
    );

    if (!option) {
      return;
    }

    this.formationRows.push(
      this.createFormationRow(option.id, 1),
    );

    this.formationRows.markAsTouched();
    this.formationChoice.reset();
    this.syncSelectedIds();
    this.serverErrors.set({});
  }

  removeFormation(index: number): void {
    if (this.busy()) {
      return;
    }

    this.formationRows.removeAt(index);
    this.formationRows.markAsTouched();
    this.syncSelectedIds();
    this.serverErrors.set({});
  }

  onCoachingChange(): void {
    if (this.busy()) {
      return;
    }

    const included = this.form.controls.coachingIncluded.value;

    if (!included) {
      this.form.controls.coachingSessions.setValue(0);
      this.form.controls.coachingDescription.setValue('');
    } else if (this.form.controls.coachingSessions.value < 1) {
      this.form.controls.coachingSessions.setValue(1);
    }

    this.applyCoachingValidators();
    this.serverErrors.set({});
  }

  saveOffer(): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.form.markAllAsTouched();

    if (this.form.invalid) {
      this.error.set('Vérifiez les informations du formulaire.');
      return;
    }

    const values = this.form.getRawValue();

    if (values.price === null) {
      return;
    }

    const request: CommercialOfferRequest = {
      name: values.name.trim(),
      description: values.description.trim(),
      price: values.price,
      coachingIncluded: values.coachingIncluded,
      coachingSessions: values.coachingIncluded
        ? values.coachingSessions
        : 0,
      coachingDescription: values.coachingIncluded
        ? values.coachingDescription.trim()
        : '',
      formations: values.formations.map((item) => ({
        formationId: item.formationId,
        accessDurationMonths: item.accessDurationMonths,
      })),
    };

    const id = this.editingId();

    const operation = id
      ? this.service.update(id, request)
      : this.service.create(request);

    this.working.set(true);

    operation
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (savedOffer) => {
          this.offers.update((current) =>
            [
              ...current.filter((item) => item.id !== savedOffer.id),
              savedOffer,
            ].sort(
              (a, b) =>
                b.createdAt.localeCompare(a.createdAt) ||
                b.id.localeCompare(a.id),
            ),
          );

          this.closeDialog();

          this.success.set(
            id
              ? 'Offre modifiée avec succès.'
              : 'Offre créée avec succès.',
          );
        },
        error: (error: HttpErrorResponse) => {
          this.serverErrors.set(error.error?.fieldErrors ?? {});
          this.error.set(this.errorMessage(error));
        },
      });
  }

  closeModal(): void {
    if (this.busy()) {
      return;
    }

    this.closeDialog();
    this.error.set('');
  }

  onDialogCancel(event: Event): void {
    event.preventDefault();
    this.closeModal();
  }

  formationOption(id: string): OfferFormationOption | undefined {
    return this.formationOptions().find((option) => option.id === id);
  }

  fieldError(
    control: AbstractControl,
    path: string,
  ): string {
    const serverError = this.serverErrors()[path];

    if (serverError) {
      return serverError;
    }

    if (!control.touched) {
      return '';
    }

    if (control.hasError('required') || control.hasError('notBlank')) {
      return 'Ce champ est obligatoire.';
    }

    if (control.hasError('integer')) {
      return 'Saisissez un nombre entier.';
    }

    if (control.hasError('min')) {
      return `La valeur minimale est ${control.getError('min').min}.`;
    }

    if (control.hasError('max')) {
      return `La valeur maximale est ${control.getError('max').max}.`;
    }

    if (control.hasError('maxlength')) {
      return (
        'Maximum ' +
        control.getError('maxlength').requiredLength +
        ' caractères.'
      );
    }

    if (control.hasError('pattern')) {
      return 'Saisissez un prix valide avec au maximum 2 décimales.';
    }

    return '';
  }

  formationsError(): string {
    const serverError = this.serverErrors()['formations'];

    if (serverError) {
      return serverError;
    }

    return this.formationRows.touched && this.formationRows.length === 0
      ? 'Ajoutez au moins une formation.'
      : '';
  }

  durationError(index: number): string {
    return this.fieldError(
      this.formationRows.at(index).controls.accessDurationMonths,
      `formations[${index}].accessDurationMonths`,
    );
  }

  private createFormationRow(
    formationId: string,
    duration: number,
  ) {
    return this.fb.nonNullable.group({
      formationId: [formationId, Validators.required],
      accessDurationMonths: [
        duration,
        [
          Validators.required,
          Validators.min(1),
          Validators.max(120),
          integer,
        ],
      ],
    });
  }

  private applyCoachingValidators(): void {
    const included = this.form.controls.coachingIncluded.value;

    const sessions = this.form.controls.coachingSessions;
    const description = this.form.controls.coachingDescription;

    sessions.setValidators([
      Validators.required,
      Validators.min(included ? 1 : 0),
      Validators.max(included ? 1000 : 0),
      integer,
    ]);

    description.setValidators(
      included
        ? [
            Validators.required,
            notBlank,
            Validators.maxLength(10000),
          ]
        : [Validators.maxLength(10000)],
    );

    sessions.updateValueAndValidity({ emitEvent: false });
    description.updateValueAndValidity({ emitEvent: false });
  }

  private syncSelectedIds(): void {
    this.selectedFormationIds.set(
      this.formationRows.controls.map(
        (row) => row.controls.formationId.value,
      ),
    );
  }

  private resetForm(): void {
    this.formationRows.clear();
    this.selectedFormationIds.set([]);
    this.formationChoice.reset();

    this.form.reset({
      name: '',
      description: '',
      price: null,
      coachingIncluded: false,
      coachingSessions: 0,
      coachingDescription: '',
    });

    this.applyCoachingValidators();
  }

  private openDialog(mode: Exclude<ModalMode, null>): void {
    this.modalMode.set(mode);

    if (!this.offerDialog.nativeElement.open) {
      this.offerDialog.nativeElement.showModal();
    }
  }

  private closeDialog(): void {
    if (this.offerDialog.nativeElement.open) {
      this.offerDialog.nativeElement.close();
    }

    this.modalMode.set(null);
    this.selectedOffer.set(null);
    this.editingId.set(null);
    this.serverErrors.set({});
    this.resetForm();
  }

  private clearMessages(): void {
    this.success.set('');
    this.error.set('');
    this.serverErrors.set({});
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
        return 'La gestion des offres est réservée aux administrateurs.';

      case 404:
        return 'Offre introuvable. Actualisez la liste.';

      case 409:
        return (
          error.error?.message ??
          "L'offre ne peut pas être enregistrée. Actualisez les données."
        );

      default:
        return 'Une erreur est survenue. Réessayez.';
    }
  }
}