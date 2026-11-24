import { Location } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { InvitationService } from '../../../core/services/invitation.service';

const passwordPolicyValidator: ValidatorFn = (
  control: AbstractControl
): ValidationErrors | null => {
  const value = control.value as string;

  if (!value) {
    return null;
  }

  if (value.trim().length === 0) {
    return { blank: true };
  }

  if (new TextEncoder().encode(value).length > 72) {
    return { maxBytes: true };
  }

  return null;
};

const matchingPasswordsValidator: ValidatorFn = (
  control: AbstractControl
): ValidationErrors | null => {
  const password = control.get('password')?.value;
  const confirmation = control.get('confirmPassword')?.value;

  if (!password || !confirmation) {
    return null;
  }

  return password === confirmation
    ? null
    : { passwordMismatch: true };
};

interface InvitationApiError {
  message?: string;
  fieldErrors?: Record<string, string>;
}

@Component({
  selector: 'app-accept-invitation',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './accept-invitation.html',
  styleUrl: './accept-invitation.scss'
})
export class AcceptInvitation {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly location = inject(Location);
  private readonly invitationService = inject(InvitationService);

  private token = '';

  readonly submitting = signal(false);
  readonly completed = signal(false);
  readonly invalidInvitation = signal(false);

  readonly errorMessage = signal('');
  readonly successMessage = signal('');

  readonly serverErrors = signal<Record<string, string>>({});

  readonly form = this.fb.nonNullable.group(
    {
      password: ['', [
        Validators.required,
        Validators.minLength(12),
        Validators.maxLength(72),
        passwordPolicyValidator
      ]],

      confirmPassword: ['', [
        Validators.required,
        Validators.maxLength(72)
      ]]
    },
    {
      validators: matchingPasswordsValidator
    }
  );

  constructor() {
    const token = this.route.snapshot.queryParamMap.get('token');

    if (!token || !/^[A-Za-z0-9_-]{43}$/.test(token)) {
      this.invalidInvitation.set(true);
      this.errorMessage.set(
        "Le lien d'invitation est invalide."
      );
      return;
    }

    this.token = token;
  }

  submit(): void {
    if (
      this.submitting()
      || this.completed()
      || this.invalidInvitation()
    ) {
      return;
    }

    this.errorMessage.set('');
    this.serverErrors.set({});

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { password, confirmPassword } = this.form.getRawValue();

    this.submitting.set(true);

    this.invitationService.acceptInvitation({
      token: this.token,
      password,
      confirmPassword
    })
      .pipe(
        finalize(() => this.submitting.set(false))
      )
      .subscribe({
        next: response => {
          this.successMessage.set(response.message);
          this.completed.set(true);

          this.form.reset();
          this.token = '';

          // Retire le jeton de l'URL sans recharger la page.
          this.location.replaceState(
            this.location.path().split('?')[0]
          );
        },

        error: (error: HttpErrorResponse) => {
          this.handleError(error);
        }
      });
  }

  passwordError(): string {
    const control = this.form.controls.password;

    if (this.serverErrors()['password']) {
      return this.serverErrors()['password'];
    }

    if (!control.touched) {
      return '';
    }

    if (control.hasError('required') || control.hasError('blank')) {
      return 'Le mot de passe est obligatoire.';
    }

    if (control.hasError('minlength')) {
      return 'Le mot de passe doit contenir au moins 12 caractères.';
    }

    if (
      control.hasError('maxlength')
      || control.hasError('maxBytes')
    ) {
      return 'Le mot de passe ne doit pas dépasser 72 octets UTF-8.';
    }

    return '';
  }

  confirmationError(): string {
    const control = this.form.controls.confirmPassword;

    if (this.serverErrors()['confirmPassword']) {
      return this.serverErrors()['confirmPassword'];
    }

    if (!control.touched) {
      return '';
    }

    if (control.hasError('required')) {
      return 'La confirmation est obligatoire.';
    }

    if (control.hasError('maxlength')) {
      return 'La confirmation ne doit pas dépasser 72 caractères.';
    }

    if (this.form.hasError('passwordMismatch')) {
      return 'Les mots de passe ne correspondent pas.';
    }

    return '';
  }

  private handleError(error: HttpErrorResponse): void {
    const body = (
      error.error && typeof error.error === 'object'
        ? error.error
        : {}
    ) as InvitationApiError;

    if (error.status === 400) {
      const fieldErrors = body.fieldErrors ?? {};

      if (Object.keys(fieldErrors).length > 0) {
        if (fieldErrors['token']) {
          this.rejectInvitation(
            body.message ?? "Le lien d'invitation est invalide."
          );
          return;
        }

        this.serverErrors.set(fieldErrors);
        this.errorMessage.set(
          body.message ?? 'Vérifiez les données du formulaire.'
        );
        return;
      }

      // Avec le backend actuel, une invitation invalide
      // renvoie 400 avec fieldErrors vide.
      this.rejectInvitation(
        body.message
          ?? 'Invitation invalide, expirée ou déjà utilisée.'
      );
      return;
    }

    if (error.status === 0) {
      this.errorMessage.set(
        'Impossible de contacter le serveur. Réessayez.'
      );
      return;
    }

    if (error.status === 401 || error.status === 403) {
      this.errorMessage.set(
        "L'activation est refusée par le serveur. Contactez l'administrateur."
      );
      return;
    }

    this.errorMessage.set(
      'Une erreur est survenue. Réessayez dans quelques instants.'
    );
  }

  private rejectInvitation(message: string): void {
    this.invalidInvitation.set(true);
    this.errorMessage.set(message);

    this.form.reset();
    this.token = '';

    this.location.replaceState(
      this.location.path().split('?')[0]
    );
  }
}