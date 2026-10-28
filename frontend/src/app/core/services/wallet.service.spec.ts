import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { API_ENDPOINTS } from '@/core/config/api-endpoints';
import { OperationPayload, Transaction } from '@/core/models/transaction.model';
import { WalletService } from './wallet.service';

const TRANSACTION: Transaction = {
  id: 32,
  reference: 'transaction-32',
  type: 'DEPOSIT',
  status: 'SUCCESS',
  amount: 1_500,
  balanceAfter: 5_500,
  walletId: 7,
  walletNumber: 'wallet-7',
  ownerName: 'Awa Kone',
  createdAt: '2026-10-28T10:00:00Z',
};

describe('WalletService', () => {
  let service: WalletService;
  let httpController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(WalletService);
    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpController.verify());

  it('deletes the wallet with the given ID', () => {
    service.delete(7).subscribe();

    const request = httpController.expectOne(API_ENDPOINTS.wallets.byId(7));
    expect(request.request.method).toBe('DELETE');
    request.flush(null);
  });

  it('posts a deposit to the wallet deposit endpoint', () => {
    const payload: OperationPayload = { amount: 1_500, description: 'Cash deposit' };
    let result: Transaction | undefined;

    service.operate(7, 'DEPOSIT', payload).subscribe((transaction) => (result = transaction));

    const request = httpController.expectOne(API_ENDPOINTS.wallets.deposit(7));
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush(TRANSACTION);
    expect(result).toEqual(TRANSACTION);
  });

  it('posts a withdrawal to the wallet withdrawal endpoint', () => {
    const payload: OperationPayload = { amount: 1_500 };
    const withdrawal: Transaction = { ...TRANSACTION, type: 'WITHDRAWAL' };
    let result: Transaction | undefined;

    service.operate(7, 'WITHDRAWAL', payload).subscribe((transaction) => (result = transaction));

    const request = httpController.expectOne(API_ENDPOINTS.wallets.withdraw(7));
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush(withdrawal);
    expect(result).toEqual(withdrawal);
  });
});
