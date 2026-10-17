export type TransactionType = 'DEPOSIT' | 'WITHDRAWAL';
export type TransactionStatus = 'PENDING' | 'SUCCESS' | 'FAILED';

export interface Transaction {
  id: number;
  /** Business reference (UUID or "TX-xxxxx"). */
  reference: string;
  type: TransactionType;
  status: TransactionStatus;
  amount: number;
  /** Wallet balance right after the transaction was applied. */
  balanceAfter: number;
  walletId: number;
  walletNumber: string;
  ownerName: string;
  /** ISO-8601 date string. */
  createdAt: string;
}

/** Payload of a client deposit or withdrawal. */
export interface OperationPayload {
  amount: number;
  operatorCode: string;
  phone: string;
}

/** Payload of a back-office transaction. */
export interface AdminTransactionPayload {
  walletId: number;
  type: TransactionType;
  amount: number;
}
