import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  computed,
  DestroyRef,
  HostListener,
  inject,
  OnInit,
  signal,
} from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import {
  Role,
  UserResponse,
} from '../../../core/models/user.model';
import {
  OfferAssignmentSelection,
} from '../../../core/models/offer-assignment.model';

import { UserService } from '../../../core/services/user.service';
import { AuthService } from '../../../core/services/auth.service';
import { AuthStateService } from '../../../core/services/auth-state.service';

import { OfferAssignmentFields } from '../offer-assignment-fields/offer-assignment-fields';
import { ClientOfferAssignments } from '../client-offer-assignments/client-offer-assignments';

type FieldName = 'firstName' | 'lastName' | 'email' | 'role';

const notBlank: ValidatorFn = (
  control: AbstractControl,
): ValidationErrors | null => {
  return typeof control.value === 'string' &&
    control.value.trim().length > 0
    ? null
    : { blank: true };
};

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    DatePipe,
    OfferAssignmentFields,
    ClientOfferAssignments,
  ],
  templateUrl: './users.html',
  styleUrl: './users.scss',
})
export class Users implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly userService = inject(UserService);
  private readonly auth = inject(AuthService);
  private readonly authState = inject(AuthStateService);
  private readonly destroyRef = inject(DestroyRef);

  readonly users = signal<UserResponse[]>([]);

  readonly loading = signal(false);
  readonly working = signal(false);

  readonly busy = computed(
    () => this.loading() || this.working(),
  );

  readonly success = signal('');
  readonly error = signal('');
  readonly listError = signal('');

  readonly serverErrors = signal<Record<string, string>>({});

  readonly formOpen = signal(false);
  readonly editingId = signal<string | null>(null);
  readonly selectedUser = signal<UserResponse | null>(null);
  readonly pendingDisable = signal<UserResponse | null>(null);

  readonly clientOffersUser = signal<UserResponse | null>(null);

  readonly creationOfferSelection = signal<OfferAssignmentSelection>({
    request: null,
    valid: true,
    loading: false,
  });

  readonly creationOfferBlocked = computed(
    () =>
      this.creationOfferSelection().loading ||
      !this.creationOfferSelection().valid,
  );

  readonly modalOpen = computed(
    () =>
      this.formOpen() ||
      this.selectedUser() !== null ||
      this.pendingDisable() !== null ||
      this.clientOffersUser() !== null,
  );

  readonly editingOwnAccount = computed(
    () =>
      this.editingId() !== null &&
      this.editingId() === this.auth.user()?.id,
  );

  readonly roles: Role[] = [
    'ADMIN',
    'CONTENT_MANAGER',
    'USER',
  ];

  readonly userForm = this.fb.nonNullable.group({
    firstName: [
      '',
      [
        Validators.required,
        notBlank,
        Validators.maxLength(100),
      ],
    ],

    lastName: [
      '',
      [
        Validators.required,
        notBlank,
        Validators.maxLength(100),
      ],
    ],

    email: [
      '',
      [
        Validators.required,
        Validators.email,
        Validators.maxLength(254),
      ],
    ],

    role: this.fb.nonNullable.control<Role>(
      'USER',
      Validators.required,
    ),
  });

  ngOnInit(): void {
    this.loadUsers();
  }

  @HostListener('document:keydown.escape')
  closeOnEscape(): void {
    // Le composant enfant gère sa propre touche Échap.
    if (this.clientOffersUser()) {
      return;
    }

    if (this.busy()) {
      return;
    }

    if (this.pendingDisable()) {
      this.cancelDisable();
    } else if (this.selectedUser()) {
      this.closeDetails();
    } else if (this.formOpen()) {
      this.closeForm();
    }
  }

  isOwnAccount(user: UserResponse): boolean {
    return user.id === this.auth.user()?.id;
  }

  loadUsers(): void {
    if (this.busy()) {
      return;
    }

    this.refreshList();
  }

  openCreate(): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.resetEditor();

    this.selectedUser.set(null);
    this.pendingDisable.set(null);
    this.clientOffersUser.set(null);

    // Le composant d'offres doit terminer son initialisation
    // avant d'autoriser l'enregistrement du nouveau USER.
    this.creationOfferSelection.set({
      request: null,
      valid: false,
      loading: true,
    });

    this.formOpen.set(true);
  }

  closeForm(): void {
    if (this.busy()) {
      return;
    }

    this.formOpen.set(false);
    this.resetEditor();
    this.clearMessages();
  }

  cancelEdit(): void {
    this.closeForm();
  }

  openClientOffers(user: UserResponse): void {
    if (this.busy() || user.role !== 'USER') {
      return;
    }

    this.clearMessages();

    this.formOpen.set(false);
    this.selectedUser.set(null);
    this.pendingDisable.set(null);

    this.resetEditor();
    this.clientOffersUser.set(user);
  }

  closeClientOffers(): void {
    this.clientOffersUser.set(null);
  }

  onCreationOfferChange(
    selection: OfferAssignmentSelection,
  ): void {
    // Ignorer un éventuel événement tardif d'un composant détruit.
    if (
      !this.formOpen() ||
      this.editingId() !== null ||
      this.userForm.controls.role.value !== 'USER'
    ) {
      return;
    }

    this.creationOfferSelection.set(selection);
  }

  resetCreationOffer(): void {
    this.creationOfferSelection.set({
      request: null,
      valid: true,
      loading: false,
    });
  }

  onUserRoleChange(): void {
    if (
      this.editingId() === null &&
      this.userForm.controls.role.value === 'USER'
    ) {
      this.creationOfferSelection.set({
        request: null,
        valid: false,
        loading: true,
      });
    } else {
      this.resetCreationOffer();
    }

    this.serverErrors.set({});
  }

  viewUser(id: string): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();

    this.formOpen.set(false);
    this.selectedUser.set(null);
    this.pendingDisable.set(null);
    this.clientOffersUser.set(null);

    this.resetEditor();
    this.working.set(true);

    this.userService
      .getUserById(id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (user) => {
          this.replaceUserInList(user);
          this.selectedUser.set(user);
        },
        error: (error: HttpErrorResponse) => {
          this.handleError(error);
        },
      });
  }

  closeDetails(): void {
    if (this.busy()) {
      return;
    }

    this.selectedUser.set(null);
    this.clearMessages();
  }

  editUser(id: string): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();

    this.formOpen.set(false);
    this.selectedUser.set(null);
    this.pendingDisable.set(null);
    this.clientOffersUser.set(null);

    this.resetEditor();
    this.working.set(true);

    this.userService
      .getUserById(id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (user) => {
          this.replaceUserInList(user);
          this.editingId.set(user.id);

          this.userForm.reset({
            firstName: user.firstName,
            lastName: user.lastName,
            email: user.email,
            role: user.role,
          });

          if (this.isOwnAccount(user)) {
            this.userForm.controls.role.disable({
              emitEvent: false,
            });
          }

          this.formOpen.set(true);
        },
        error: (error: HttpErrorResponse) => {
          this.handleError(error);
        },
      });
  }

  saveUser(): void {
    if (this.busy() || !this.formOpen()) {
      return;
    }

    this.clearMessages();
    this.userForm.markAllAsTouched();

    if (this.userForm.invalid) {
      return;
    }

    // Inclut le rôle même si le contrôle est désactivé.
    const values = this.userForm.getRawValue();
    const id = this.editingId();

    if (
      id === null &&
      values.role === 'USER' &&
      this.creationOfferBlocked()
    ) {
      this.error.set(
        'Terminez la sélection de l’offre et vérifiez les durées.',
      );
      return;
    }

    const operation$ = id
      ? this.userService.updateUser(id, {
          firstName: values.firstName.trim(),
          lastName: values.lastName.trim(),
          role: values.role,
        })
      : this.userService.createUser({
          firstName: values.firstName.trim(),
          lastName: values.lastName.trim(),
          email: values.email.trim().toLowerCase(),
          role: values.role,
          offerAssignment:
            values.role === 'USER'
              ? this.creationOfferSelection().request
              : null,
        });

    this.working.set(true);

    operation$
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (savedUser) => {
          if (this.isOwnAccount(savedUser)) {
            this.authState.setUser({
              id: savedUser.id,
              firstName: savedUser.firstName,
              lastName: savedUser.lastName,
              email: savedUser.email,
              role: savedUser.role,
            });
          }

          this.replaceUserInList(savedUser);

          this.formOpen.set(false);
          this.selectedUser.set(null);
          this.pendingDisable.set(null);

          this.resetEditor();

          this.success.set(
            id
              ? 'Compte modifié avec succès.'
              : 'Compte créé avec succès.',
          );
        },
        error: (error: HttpErrorResponse) => {
          // Conserver le formulaire et les durées en cas d'erreur.
          this.handleError(error);
        },
      });
  }

  askDisable(user: UserResponse): void {
    if (
      this.busy() ||
      this.isOwnAccount(user) ||
      user.status === 'DISABLED'
    ) {
      return;
    }

    this.clearMessages();

    this.formOpen.set(false);
    this.selectedUser.set(null);
    this.clientOffersUser.set(null);

    this.resetEditor();
    this.pendingDisable.set(user);
  }

  cancelDisable(): void {
    if (this.busy()) {
      return;
    }

    this.pendingDisable.set(null);
    this.clearMessages();
  }

  confirmDisable(): void {
    const user = this.pendingDisable();

    if (
      !user ||
      this.busy() ||
      this.isOwnAccount(user) ||
      user.status === 'DISABLED'
    ) {
      return;
    }

    this.clearMessages();
    this.working.set(true);

    this.userService
      .disableUser(user.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false)),
      )
      .subscribe({
        next: (disabledUser) => {
          this.replaceUserInList(disabledUser);
          this.pendingDisable.set(null);

          this.success.set('Compte désactivé avec succès.');
        },
        error: (error: HttpErrorResponse) => {
          this.handleError(error);
        },
      });
  }

  fieldError(name: FieldName): string {
    const backendError = this.serverErrors()[name];

    if (backendError) {
      return backendError;
    }

    const control = this.userForm.controls[name];

    if (!control.touched || !control.errors) {
      return '';
    }

    if (
      control.hasError('required') ||
      control.hasError('blank')
    ) {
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

  private refreshList(): void {
    this.loading.set(true);
    this.listError.set('');

    this.userService
      .getUsers()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (users) => {
          this.users.set(users);
        },
        error: (error: HttpErrorResponse) => {
          this.listError.set(this.errorMessage(error));
        },
      });
  }

  private replaceUserInList(user: UserResponse): void {
    this.users.update((users) => {
      const exists = users.some(
        (current) => current.id === user.id,
      );

      return exists
        ? users.map((current) =>
            current.id === user.id ? user : current,
          )
        : [user, ...users];
    });
  }

  private resetEditor(): void {
    this.editingId.set(null);

    this.userForm.controls.role.enable({
      emitEvent: false,
    });

    this.userForm.reset({
      firstName: '',
      lastName: '',
      email: '',
      role: 'USER',
    });

    this.resetCreationOffer();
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
        error.error?.fieldErrors ?? {},
      );
    }

    this.error.set(this.errorMessage(error));

    // Une erreur 404 pendant une création peut concerner l'offre.
    // Conserver alors le formulaire pour permettre sa correction.
    const creating = this.formOpen() && this.editingId() === null;

    if (error.status === 404 && !creating) {
      this.formOpen.set(false);
      this.selectedUser.set(null);
      this.pendingDisable.set(null);

      this.resetEditor();
      this.refreshList();
    }
  }

  private errorMessage(error: HttpErrorResponse): string {
    switch (error.status) {
      case 0:
        return 'Impossible de contacter le serveur.';

      case 400: {
        const fields = error.error?.fieldErrors as
          Record<string, string> | undefined;

        const offerError = fields
          ? Object.entries(fields).find(([key]) =>
              key.startsWith('offerAssignment'),
            )?.[1]
          : undefined;

        return offerError ?? 'Vérifiez les données envoyées.';
      }

      case 401:
        return 'Votre session a expiré. Reconnectez-vous.';

      case 403:
        return 'Accès refusé ou jeton CSRF invalide.';

      case 404:
        return (
          error.error?.message ??
          "Le compte ou l’offre demandé n’existe plus."
        );

      case 409:
        return (
          error.error?.message ??
          "Cette opération n'est pas autorisée."
        );

      default:
        return 'Une erreur est survenue. Réessayez.';
    }
  }
}