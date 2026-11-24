import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  CreateUserRequest,
  UpdateUserRequest,
  UserResponse
} from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class UserService {
  private readonly http = inject(HttpClient);

  private readonly apiUrl = '/api/admin/users';

  getUsers(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(this.apiUrl);
  }

  getUserById(id: string): Observable<UserResponse> {
    return this.http.get<UserResponse>(
      `${this.apiUrl}/${encodeURIComponent(id)}`
    );
  }

  createUser(
    request: CreateUserRequest
  ): Observable<UserResponse> {
    return this.http.post<UserResponse>(
      this.apiUrl,
      request
    );
  }

  updateUser(
    id: string,
    request: UpdateUserRequest
  ): Observable<UserResponse> {
    return this.http.put<UserResponse>(
      `${this.apiUrl}/${encodeURIComponent(id)}`,
      request
    );
  }

  disableUser(id: string): Observable<UserResponse> {
    return this.http.patch<UserResponse>(
      `${this.apiUrl}/${encodeURIComponent(id)}/disable`,
      {}
    );
  }
}