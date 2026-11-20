import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  CreateUserRequest,
  UserResponse
} from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/admin/users';

  private authorization: string | null = null;

  setCredentials(email: string, password: string): void {
    const bytes = new TextEncoder().encode(
      `${email.trim()}:${password}`
    );

    const binary = Array.from(
      bytes,
      byte => String.fromCharCode(byte)
    ).join('');

    this.authorization = `Basic ${btoa(binary)}`;
  }

  clearCredentials(): void {
    this.authorization = null;
  }

  getUsers(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(this.apiUrl, {
      headers: this.getHeaders()
    });
  }

  createUser(request: CreateUserRequest): Observable<UserResponse> {
    return this.http.post<UserResponse>(this.apiUrl, request, {
      headers: this.getHeaders()
    });
  }

  private getHeaders(): HttpHeaders {
    if (!this.authorization) {
      throw new Error('Identifiants administrateur manquants.');
    }

    return new HttpHeaders({
      Authorization: this.authorization
    });
  }
}