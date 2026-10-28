import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { API_ENDPOINTS } from '@/core/config/api-endpoints';
import { Transaction, TransferPayload } from '@/core/models/transaction.model';
import { TransferService } from './transfer.service';

const TRANSACTION: Transaction = {
  id: 21,
  reference: 'transfer-21',
  type: 'WITHDRAWAL',
  status: 'SUCCESS',
  amount: 4_000,
  balanceAfter: 6_000,
  walletId: 8,
  walletNumber: 'wallet-8',
  ownerName: 'Mariam Diallo',
  counterparty: {
    userId: 9,
    firstName: 'Koffi',
    lastName: 'Traore',
    phoneNumber: '+2250102030405',
  },
  createdAt: '2026-10-28T10:00:00Z',
};

describe('TransferService', () => {
  let service: TransferService;
  let httpController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(TransferService);
    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpController.verify());

  it('sends the transfer payload and returns the sender transaction', () => {
    const payload: TransferPayload = { recipientPhoneNumber: '+2250102030405', amount: 4_000 };
    let result: Transaction | undefined;

    service.send(payload).subscribe((transaction) => (result = transaction));

    const request = httpController.expectOne(API_ENDPOINTS.transfers.collection);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush(TRANSACTION);
    expect(result).toEqual(TRANSACTION);
  });
});
