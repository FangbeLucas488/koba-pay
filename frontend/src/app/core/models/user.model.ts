export type UserRole = 'CLIENT' | 'ADMIN';

export interface User {
  id: number;
  lastName: string;
  firstName: string;
  email: string;
  phone: string;
  role: UserRole;
  /** ISO-8601 date string. */
  createdAt: string;
}

/** User row of the back-office list, enriched with the wallet balance. */
export interface UserListItem extends User {
  walletBalance: number;
}

/** Payload used to create or update a user from the back-office. */
export interface UserPayload {
  lastName: string;
  firstName: string;
  email: string;
  phone: string;
  role: UserRole;
  /** Only sent on creation, or when the admin chooses to reset the password. */
  password?: string;
}
