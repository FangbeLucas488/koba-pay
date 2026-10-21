/**
 * Single source of truth for every backend route used by the front-end.
 * All paths are relative to `APP_URL` (see `.env`).
 * If a route differs on the Spring Boot side, adjust it here only.
 */
export const API_ENDPOINTS = {
  auth: {
    login: '/auth/login',
    register: '/auth/register',
    refresh: '/auth/refresh',
    logout: '/auth/logout',
  },
  users: {
    collection: '/users',
    byId: (userId: number) => `/users/${userId}`,
  },
  wallets: {
    collection: '/wallets',
    byId: (walletId: number) => `/wallets/${walletId}`,
    byOwner: (userId: number) => `/wallets/by-user/${userId}`,
    balance: (walletId: number) => `/wallets/${walletId}/balance`,
    transactions: (walletId: number) => `/wallets/${walletId}/transactions`,
    deposit: (walletId: number) => `/wallets/${walletId}/deposit`,
    withdraw: (walletId: number) => `/wallets/${walletId}/withdraw`,
  },
  transactions: {
    collection: '/transactions',
    byId: (transactionId: number) => `/transactions/${transactionId}`,
    byReference: (reference: string) => `/transactions/reference/${reference}`,
  },
  transfers: {
    collection: '/transfers',
    reversal: (transferReference: string) => `/transfers/${transferReference}/reversal`,
  },
  admin: {
    dashboard: '/admin/dashboard',
  },
} as const;
