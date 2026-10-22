import { TransactionStatus, TransactionType } from '@/core/models/transaction.model';
import { BadgeTone } from '@/shared/ui/badge/badge';

export const TRANSACTION_STATUS_LABELS: Readonly<Record<TransactionStatus, string>> = {
  SUCCESS: 'Réussi',
  PENDING: 'En attente',
  FAILED: 'Échoué',
};

export const TRANSACTION_STATUS_TONES: Readonly<Record<TransactionStatus, BadgeTone>> = {
  SUCCESS: 'success',
  PENDING: 'warning',
  FAILED: 'danger',
};

/** Labels used in the client history, where the Mobile Money context is explicit. */
export const CLIENT_TRANSACTION_LABELS: Readonly<Record<TransactionType, string>> = {
  DEPOSIT: 'Dépôt Mobile Money',
  WITHDRAWAL: 'Retrait vers Mobile Money',
};

export const TRANSACTION_TYPE_LABELS: Readonly<Record<TransactionType, string>> = {
  DEPOSIT: 'Dépôt',
  WITHDRAWAL: 'Retrait',
};

export const TRANSACTION_TYPE_TONES: Readonly<Record<TransactionType, BadgeTone>> = {
  DEPOSIT: 'success',
  WITHDRAWAL: 'warning',
};

export const TRANSFER_LABELS: Readonly<Record<TransactionType, string>> = {
  DEPOSIT: 'Transfert reçu',
  WITHDRAWAL: 'Transfert envoyé',
};
