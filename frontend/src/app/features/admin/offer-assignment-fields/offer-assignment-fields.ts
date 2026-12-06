import {
  Component,
  DestroyRef,
  EventEmitter,
  inject,
  Input,
  OnInit,
  Output,
  signal,
} from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  catchError,
  finalize,
  of,
  switchMap,
  tap,
} from 'rxjs';

import {
  CommercialOfferResponse,
} from '../../../core/models/commercial-offer.model';
import {
  OfferAssignmentSelection,
} from '../../../core/models/offer-assignment.model';
import { CommercialOfferService } from '../../../core/services/commercial-offer.service';

function integer(control: AbstractControl): ValidationErrors | null {
  if (control.value === null || control.value === '') {
    return null;
  }

  return Number.isInteger(control.value)
    ? null
    : { integer: true };
}

@Component({
  selector: 'app-offer-assignment-fields',
  standalone: true,
  imports: [ReactiveFormsModule, CurrencyPipe],
  templateUrl: './offer-assignment-fields.html',
  styleUrl: './offer-assignment-fields.scss',
})
export class OfferAssignmentFields implements OnInit {
  @Input()
  required = false;

  @Input()
  disabled = false;

  @Output()
  selectionChange = new EventEmitter<OfferAssignmentSelection>();

  private readonly fb = inject(FormBuilder);
  private readonly service = inject(CommercialOfferService);
  private readonly destroyRef = inject(DestroyRef);

  readonly offers = signal<CommercialOfferResponse[]>([]);
  readonly selectedOffer = signal<CommercialOfferResponse | null>(null);

  readonly loadingOffers = signal(false);
  readonly loadingDetails = signal(false);
  readonly error = signal('');

  readonly offerIdControl = this.fb.nonNullable.control('');

  readonly commonDuration = this.fb.nonNullable.control(6, [
    Validators.required,
    Validators.min(1),
    Validators.max(120),
    integer,
  ]);

  readonly rows = this.fb.array<
    ReturnType<OfferAssignmentFields['createRow']>
  >([]);

  readonly durationsForm = this.fb.group({
    formations: this.rows,
  });

  ngOnInit(): void {
    this.rows.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.emitSelection());

    this.offerIdControl.valueChanges
      .pipe(
        tap(() => {
          this.error.set('');
          this.selectedOffer.set(null);
          this.rows.clear({ emitEvent: false });
          this.loadingDetails.set(true);
          this.emitSelection();
        }),
        switchMap((offerId) => {
          if (!offerId) {
            this.loadingDetails.set(false);
            return of(null);
          }

          return this.service.getById(offerId).pipe(
            catchError((error: HttpErrorResponse) => {
              this.error.set(this.errorMessage(error));
              return of(null);
            }),
            finalize(() => {
              this.loadingDetails.set(false);
              this.emitSelection();
            }),
          );
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((offer) => {
        if (!offer) {
          this.emitSelection();
          return;
        }

        const eligible =
          offer.formations.length > 0 &&
          offer.formations.every(
            (formation) => formation.status === 'PUBLISHED',
          );

        if (!eligible) {
          this.error.set(
            'Cette offre contient une formation non publiée. ' +
            'Choisissez une autre offre.',
          );

          this.emitSelection();
          return;
        }

        this.selectedOffer.set(offer);

        for (const formation of offer.formations) {
          this.rows.push(
            this.createRow(
              formation.formationId,
              formation.title,
              formation.accessDurationMonths,
            ),
            { emitEvent: false },
          );
        }

        this.emitSelection();
      });

    this.loadOffers();
  }

  loadOffers(): void {
    if (
      this.disabled ||
      this.loadingOffers() ||
      this.loadingDetails()
    ) {
      return;
    }

    this.error.set('');
    this.loadingOffers.set(true);
    this.emitSelection();

    this.service
      .getOffers()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.loadingOffers.set(false);
          this.emitSelection();
        }),
      )
      .subscribe({
        next: (offers) => {
          // Le backend accepte uniquement les formations publiées
          // au moment de l'attribution.
          this.offers.set(
            offers.filter(
              (offer) =>
                offer.formations.length > 0 &&
                offer.formations.every(
                  (formation) => formation.status === 'PUBLISHED',
                ),
            ),
          );
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        },
      });
  }

  applyDurationToAll(): void {
    if (
      this.disabled ||
      this.loadingDetails() ||
      this.commonDuration.invalid
    ) {
      this.commonDuration.markAsTouched();
      return;
    }

    for (const row of this.rows.controls) {
      row.controls.accessDurationMonths.setValue(
        this.commonDuration.value,
        { emitEvent: false },
      );
    }

    this.rows.updateValueAndValidity({ emitEvent: false });
    this.emitSelection();
  }

  durationError(index: number): string {
    const control = this.rows.at(index).controls.accessDurationMonths;

    if (!control.touched) {
      return '';
    }

    if (control.hasError('required')) {
      return 'La durée est obligatoire.';
    }

    if (control.hasError('integer')) {
      return 'La durée doit être un nombre entier.';
    }

    if (control.hasError('min') || control.hasError('max')) {
      return 'La durée doit être comprise entre 1 et 120 mois.';
    }

    return '';
  }

  private createRow(
    formationId: string,
    title: string,
    duration: number,
  ) {
    return this.fb.nonNullable.group({
      formationId: [formationId, Validators.required],
      title: [title],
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

  private emitSelection(): void {
    const loading = this.loadingOffers() || this.loadingDetails();

    if (!this.offerIdControl.value) {
      this.selectionChange.emit({
        request: null,
        valid: !this.required && !loading && !this.error(),
        loading,
      });

      return;
    }

    const offer = this.selectedOffer();

    const valid =
      !loading &&
      !this.error() &&
      offer !== null &&
      this.rows.length > 0 &&
      this.rows.valid;

    this.selectionChange.emit({
      request: valid && offer
        ? {
            offerId: offer.id,
            formations: this.rows.getRawValue().map((row) => ({
              formationId: row.formationId,
              accessDurationMonths: row.accessDurationMonths,
            })),
          }
        : null,
      valid,
      loading,
    });
  }

  private errorMessage(error: HttpErrorResponse): string {
    switch (error.status) {
      case 0:
        return 'Impossible de contacter le serveur.';

      case 401:
        return 'Votre session a expiré.';

      case 403:
        return 'La sélection des offres est réservée aux administrateurs.';

      case 404:
        return 'Offre introuvable. Rechargez les données.';

      default:
        return 'Impossible de charger les offres.';
    }
  }
}