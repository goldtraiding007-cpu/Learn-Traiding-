import type { AssignOfferRequest } from './offer-assignment.model';

export type Role = 'ADMIN' | 'CONTENT_MANAGER' | 'USER';

export type AccountStatus = 'INVITED' | 'ACTIVE' | 'DISABLED';

export interface CreateUserRequest {
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
  offerAssignment?: AssignOfferRequest | null;
}

export interface UpdateUserRequest {
  firstName: string;
  lastName: string;
  role: Role;
}

export interface UserResponse {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
  status: AccountStatus;
  firstLoginAt: string | null;
  createdAt: string;
}

export interface ApiError {
  timestamp: string;
  status: number;
  message: string;
  path: string;
  fieldErrors: Record<string, string>;
}