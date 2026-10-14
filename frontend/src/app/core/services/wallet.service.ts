import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_ENDPOINTS } from '@/core/config/api-endpoints';
import { OperationPayload, Transaction, TransactionType } from '@/core/models/transaction.model';

/** Write operations on wallets. Reads are done with `httpResource` in the pages. */
@Injectable({ providedIn: 'root' })
export class WalletService {
  private readonly http = inject(HttpClient);

  delete(walletId: number): Observable<void> {
    return this.http.delete<void>(API_ENDPOINTS.wallets.byId(walletId));
  }

  /** Performs a client deposit or withdrawal on the given wallet. */
  operate(
    walletId: number,
    type: TransactionType,
    payload: OperationPayload,
  ): Observable<Transaction> {
    const endpoint =
      type === 'DEPOSIT'
        ? API_ENDPOINTS.wallets.deposit(walletId)
        : API_ENDPOINTS.wallets.withdraw(walletId);
    return this.http.post<Transaction>(endpoint, payload);
  }
}
