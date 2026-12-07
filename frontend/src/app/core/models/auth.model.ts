import { Role } from './user.model';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthenticatedUser {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
}

export interface CsrfResponse {
  headerName: string;
  token: string;
}

export function homeForRole(role: Role): string {
  switch (role) {
    case 'ADMIN':
      return '/admin/users';

    case 'CONTENT_MANAGER':
      return '/content-manager';

    case 'USER':
      return '/client/subscriptions';
  }
}