import { Injectable, signal } from '@angular/core';
import { AuthenticatedUser } from '../models/auth.model';

@Injectable({
  providedIn: 'root'
})
export class AuthStateService {
  private readonly currentUser = signal<AuthenticatedUser | null>(null);

  readonly user = this.currentUser.asReadonly();

  setUser(user: AuthenticatedUser): void {
    this.currentUser.set(user);
  }

  clear(): void {
    this.currentUser.set(null);
  }
}