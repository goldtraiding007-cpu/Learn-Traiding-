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

import { PasswordResetService } from '../../../core/services/password-reset.service';
import { AuthStateService } from '../../../core/services/auth-state.service';

const passwordPolicy: ValidatorFn = (
  control: AbstractControl
): ValidationErrors | null => {
  const value = control.value as string;

  if (!value) {
    return null;
  }

  if (!value.trim()) {
    return { blank: true };
  }

  return new TextEncoder().encode(value).length > 72
    ? { maxBytes: true }
    : null;
};

const passwordsMatch: ValidatorFn = (
  control: AbstractControl
): ValidationErrors | null => {
  const password = control.get('password')?.value;
  const confirmation = control.get('confirmPassword')?.value;

  return password && confirmation && password !== confirmation
    ? { mismatch: true }
    : null;
};

@Component({
  selector: 'app-reset-password',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './reset-password.html',
  styleUrl: './reset-password.scss'
})
export class ResetPassword {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly location = inject(Location);
  private readonly service = inject(PasswordResetService);
  private readonly authState = inject(AuthStateService);

  private token = '';

  readonly sending = signal(false);
  readonly completed = signal(false);
  readonly invalidLink = signal(false);

  readonly error = signal('');
  readonly success = signal('');

  readonly form = this.fb.nonNullable.group(
    {
      password: ['', [
        Validators.required,
        Validators.minLength(12),
        Validators.maxLength(72),
        passwordPolicy
      ]],

      confirmPassword: ['', [
        Validators.required,
        Validators.maxLength(72)
      ]]
    },
    { validators: passwordsMatch }
  );

  constructor() {
    const token = this.route.snapshot.queryParamMap.get('token');

    if (!token || !/^[A-Za-z0-9_-]{43}$/.test(token)) {
      this.invalidLink.set(true);
      this.error.set('Le lien de réinitialisation est invalide.');
      return;
    }

    this.token = token;
  }

  submit(): void {
    if (
      this.sending()
      || this.completed()
      || this.invalidLink()
    ) {
      return;
    }

    this.error.set('');

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const values = this.form.getRawValue();

    this.sending.set(true);

    this.service.resetPassword({
      token: this.token,
      password: values.password,
      confirmPassword: values.confirmPassword
    })
      .pipe(finalize(() => this.sending.set(false)))
      .subscribe({
        next: response => {
          this.completed.set(true);
          this.success.set(response.message);

          this.authState.clear();
          this.clearSensitiveData();
        },

        error: (error: HttpErrorResponse) => {
          const fields = error.error?.fieldErrors as 
          Record<string, string> | undefined;

          if (error.status === 400) {
            if (
              fields
              && Object.keys(fields).length > 0
              && !fields['token']
            ) {
              this.error.set(
                fields['password']
                ?? fields['confirmPassword']
                ?? 'Vérifiez les mots de passe.'
              );
              return;
            }

            this.invalidLink.set(true);
            this.error.set(
              error.error?.message
              ?? 'Lien invalide, expiré ou déjà utilisé.'
            );
            this.clearSensitiveData();
            return;
          }

          this.error.set(
            error.status === 429
              ? 'Trop de tentatives. Réessayez plus tard.'
              : 'Impossible de réinitialiser le mot de passe. Réessayez.'
          );
        }
      });
  }

  passwordError(): string {
    const control = this.form.controls.password;

    if (!control.touched) {
      return '';
    }

    if (control.hasError('required') || control.hasError('blank')) {
      return 'Le mot de passe est obligatoire.';
    }

    if (control.hasError('minlength')) {
      return 'Au moins 12 caractères sont nécessaires.';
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

    if (!control.touched) {
      return '';
    }

    if (control.hasError('required')) {
      return 'La confirmation est obligatoire.';
    }

    if (control.hasError('maxlength')) {
      return 'La confirmation est trop longue.';
    }

    return this.form.hasError('mismatch')
      ? 'Les mots de passe ne correspondent pas.'
      : '';
  }

  private clearSensitiveData(): void {
    this.form.reset();
    this.token = '';

    this.location.replaceState(
      this.location.path().split('?')[0]
    );
  }
}