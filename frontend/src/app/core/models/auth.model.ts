import { User } from '@/core/models/user.model';

export interface LoginPayload {
  /** Phone number or e-mail address. */
  identifier: string;
  password: string;
}

export interface RegisterPayload {
  lastName: string;
  firstName: string;
  phone: string;
  email: string;
  password: string;
}

export interface AuthResponse {
  token: string;
  user: User;
}
