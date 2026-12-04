import {
  AccountStatus,
  Role
} from './user.model';

export interface ContentManagerOption {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
}

export interface ContentAssignment {
  id: string;
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
  status: AccountStatus;
  assignedAt: string;
}