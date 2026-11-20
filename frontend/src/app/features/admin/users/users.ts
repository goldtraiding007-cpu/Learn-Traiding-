import { DatePipe } from '@angular/common';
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
import { finalize } from 'rxjs';

import {
  ApiError,
  Role,
  UserResponse
} from '../../../core/models/user.model';
import { UserService } from '../../../core/services/user.service';

const notBlank: ValidatorFn = (
  control: AbstractControl
): ValidationErrors | null => {
  return typeof control.value === 'string'
    && control.value.trim().length > 0
      ? null
      : { blank: true };
};

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './users.html',
  styleUrl: './users.scss'
})
export class Users {
  private readonly fb = inject(FormBuilder);
  private readonly userService = inject(UserService);

  readonly users = signal<UserResponse[]>([]);
  readonly authenticated = signal(false);
  readonly loading = signal(false);
  readonly saving = signal(false);

  readonly authError = signal('');
  readonly listError = signal('');
  readonly createError = signal('');
  readonly success = signal('');

  readonly serverErrors = signal<Record<string, string>>({});

  readonly roles: Role[] = [
    'ADMIN',
    'CONTENT_MANAGER',
    'USER'
  ];

  readonly authForm = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required]
  });

  readonly userForm = this.fb.nonNullable.group({
    firstName: ['', [
      Validators.required,
      notBlank,
      Validators.maxLength(100)
    ]],
    lastName: ['', [
      Validators.required,
      notBlank,
      Validators.maxLength(100)
    ]],
    email: ['', [
      Validators.required,
      Validators.email,
      Validators.maxLength(254)
    ]],
    role: this.fb.nonNullable.control<Role>(
      'USER',
      Validators.required
    )
  });

  connect(): void {
    if (this.loading()) {
      return;
    }

    if (this.authForm.invalid) {
      this.authForm.markAllAsTouched();
      return;
    }

    const { email, password } = this.authForm.getRawValue();

    this.userService.setCredentials(email, password);

    this.authError.set('');
    this.loading.set(true);

    this.userService.getUsers()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: users => {
          this.users.set(users);
          this.authenticated.set(true);
          this.authForm.reset();
        },
        error: (error: HttpErrorResponse) => {
          this.userService.clearCredentials();
          this.authError.set(this.errorMessage(error));
        }
      });
  }

  disconnect(): void {
    if (this.loading() || this.saving()) {
      return;
    }

    this.userService.clearCredentials();
    this.authenticated.set(false);
    this.users.set([]);

    this.authForm.reset();
    this.userForm.reset();

    this.authError.set('');
    this.listError.set('');
    this.createError.set('');
    this.success.set('');
    this.serverErrors.set({});
  }

  loadUsers(): void {
    if (this.loading()) {
      return;
    }

    this.loading.set(true);
    this.listError.set('');

    this.userService.getUsers()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: users => this.users.set(users),
        error: (error: HttpErrorResponse) => {
          this.listError.set(this.errorMessage(error));
        }
      });
  }

  createUser(): void {
    if (this.saving()) {
      return;
    }

    this.success.set('');
    this.createError.set('');
    this.serverErrors.set({});

    if (this.userForm.invalid) {
      this.userForm.markAllAsTouched();
      return;
    }

    const values = this.userForm.getRawValue();

    const request = {
      firstName: values.firstName.trim(),
      lastName: values.lastName.trim(),
      email: values.email.trim().toLowerCase(),
      role: values.role
    };

    this.saving.set(true);

    this.userService.createUser(request)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: () => {
          this.userForm.reset();
          this.success.set('Compte créé avec succès.');
          this.loadUsers();
        },
        error: (error: HttpErrorResponse) => {
          const body = error.error as Partial<ApiError> | null;

          if (error.status === 400 && body?.fieldErrors) {
            this.serverErrors.set(body.fieldErrors);
          }

          this.createError.set(this.errorMessage(error));
        }
      });
  }

  fieldError(
    name: 'firstName' | 'lastName' | 'email' | 'role'
  ): string {
    const serverError = this.serverErrors()[name];

    if (serverError) {
      return serverError;
    }

    const control = this.userForm.controls[name];

    if (!control.touched || !control.errors) {
      return '';
    }

    if (control.hasError('required') || control.hasError('blank')) {
      return 'Ce champ est obligatoire.';
    }

    if (control.hasError('email')) {
      return 'Adresse e-mail invalide.';
    }

    if (control.hasError('maxlength')) {
      return 'La longueur maximale est dépassée.';
    }

    return 'Valeur invalide.';
  }

  private errorMessage(error: HttpErrorResponse): string {
    switch (error.status) {
      case 0:
        return 'Impossible de contacter le serveur.';
      case 400:
        return 'Vérifiez les données du formulaire.';
      case 401:
        return 'Authentification requise ou identifiants invalides.';
      case 403:
        return 'Accès refusé. Vérifiez le rôle ADMIN et la configuration CSRF.';
      case 409:
        return error.error?.message ?? 'Conflit avec un compte existant.';
      default:
        return 'Une erreur est survenue. Réessayez.';
    }
  }
}