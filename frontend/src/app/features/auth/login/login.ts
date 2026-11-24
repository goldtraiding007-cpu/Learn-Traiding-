import { Component, inject, signal } from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import {
  ActivatedRoute,
  Router,
  RouterLink
} from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';

import { AuthService } from '../../../core/services/auth.service';
import { homeForRole } from '../../../core/models/auth.model';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.scss'
})
export class Login {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly submitting = signal(false);
  readonly errorMessage = signal('');
  readonly information = signal('');

  readonly form = this.fb.nonNullable.group({
    email: ['', [
      Validators.required,
      Validators.email,
      Validators.maxLength(254)
    ]],

    password: ['', [
      Validators.required,
      Validators.maxLength(72)
    ]]
  });

  constructor() {
    const params = this.route.snapshot.queryParamMap;

    if (params.has('expired')) {
      this.information.set(
        'Votre session a expiré. Reconnectez-vous.'
      );
    } else if (params.has('unavailable')) {
      this.errorMessage.set(
        'Impossible de vérifier la session. Réessayez.'
      );
    } else if (params.has('loggedOut')) {
      this.information.set(
        'Vous êtes déconnecté.'
      );
    }
  }

  submit(): void {
    if (this.submitting()) {
      return;
    }

    this.errorMessage.set('');
    this.information.set('');

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { email, password } = this.form.getRawValue();

    this.submitting.set(true);

    this.auth.login({
      email: email.trim().toLowerCase(),
      password
    })
      .pipe(
        finalize(() => this.submitting.set(false))
      )
      .subscribe({
        next: user => {
          this.form.controls.password.reset();

          void this.router.navigateByUrl(
            homeForRole(user.role),
            { replaceUrl: true }
          );
        },

        error: (error: HttpErrorResponse) => {
          if (error.status === 401) {
            this.errorMessage.set(
              'E-mail ou mot de passe incorrect.'
            );
          } else if (error.status === 400) {
            this.errorMessage.set(
              'Vérifiez les informations saisies.'
            );
          } else if (error.status === 403) {
            this.errorMessage.set(
              'La connexion a été refusée. Réessayez.'
            );
          } else {
            this.errorMessage.set(
              'Impossible de se connecter au serveur.'
            );
          }
        }
      });
  }
}