import { PageResponse } from '@/core/models/page.model';

export interface Wallet {
  id: number;
  /** Public wallet number, e.g. "WL-0001". */
  number: string;
  balance: number;
  currency: string;
  ownerId: number;
  ownerName: string;
  ownerPhone?: string;
  transactionCount: number;
  /** ISO-8601 date string. */
  createdAt: string;
}

/** Back-office wallet page, enriched with the cumulative balance of all wallets. */
export interface WalletPage extends PageResponse<Wallet> {
  totalBalance: number;
}
