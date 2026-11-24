import { Component, inject, signal } from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { PasswordResetService } from '../../../core/services/password-reset.service';

@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './forgot-password.html',
  styleUrl: './forgot-password.scss'
})
export class ForgotPassword {
  private readonly fb = inject(FormBuilder);
  private readonly service = inject(PasswordResetService);

  readonly sending = signal(false);
  readonly success = signal('');
  readonly error = signal('');

  readonly form = this.fb.nonNullable.group({
    email: ['', [
      Validators.required,
      Validators.email,
      Validators.maxLength(254)
    ]]
  });

  submit(): void {
    if (this.sending()) {
      return;
    }

    this.error.set('');

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.sending.set(true);

    this.service.requestReset(this.form.getRawValue().email)
      .pipe(finalize(() => this.sending.set(false)))
      .subscribe({
        next: response => {
          this.success.set(response.message);
          this.form.reset();
        },

        error: (error: HttpErrorResponse) => {
          this.error.set(
            error.status === 429
              ? 'Trop de demandes. Réessayez plus tard.'
              : error.status === 400
                ? 'Vérifiez votre adresse e-mail.'
                : 'Impossible d’envoyer la demande. Réessayez.'
          );
        }
      });
  }
}