import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
  TestRequest,
} from '@angular/common/http/testing';
import { signal, WritableSignal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { AuthService } from '@/core/auth/auth.service';
import { API_ENDPOINTS } from '@/core/config/api-endpoints';
import {
  CLIENT_TRANSACTION_LABELS,
  TRANSACTION_TYPE_TONES,
} from '@/shared/display/transaction-display';
import { MyTransactions } from './my-transactions';

// ---------------------------------------------------------------------------
// Test data
// ---------------------------------------------------------------------------

const USER_ID = 7;
const WALLET_ID = 42;

/** Same value as the constant in `my-transactions.ts`. */
const EXPECTED_PAGE_SIZE = 10;

const WALLET_URL = API_ENDPOINTS.wallets.byOwner(USER_ID);
const TRANSACTIONS_URL = API_ENDPOINTS.wallets.transactions(WALLET_ID);

interface FakeUser {
  id: number;
}

let transactionIdCounter = 0;

/** Builds a backend-like transaction. By default: a successful deposit of 1,000 FCFA. */
function buildTransaction(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  transactionIdCounter += 1;
  return {
    id: transactionIdCounter,
    reference: `reference-${transactionIdCounter}`,
    type: 'DEPOSIT',
    status: 'SUCCESS',
    amount: 1_000,
    createdAt: new Date(2026, 9, 19, 10, 0, 0).toISOString(),
    ...overrides,
  };
}

/** Wraps transactions in the paginated envelope returned by the backend. */
function buildPage(
  transactions: Record<string, unknown>[],
  pageNumber = 0,
  totalElements = transactions.length,
): Record<string, unknown> {
  return {
    content: transactions,
    number: pageNumber,
    size: EXPECTED_PAGE_SIZE,
    totalElements,
    totalPages: Math.max(1, Math.ceil(totalElements / EXPECTED_PAGE_SIZE)),
  };
}

// ---------------------------------------------------------------------------
// Tests
// ---------------------------------------------------------------------------

describe('MyTransactions (client transaction history page)', () => {
  let fixture: ComponentFixture<MyTransactions>;
  let component: MyTransactions;
  let httpController: HttpTestingController;

  // Fake of the logged-in user, controllable from each test.
  let currentUser: WritableSignal<FakeUser | null>;

  /** Creates the page. Call it AFTER preparing `currentUser` in the test. */
  function openPage(): void {
    fixture = TestBed.createComponent(MyTransactions);
    component = fixture.componentInstance;
    settle();
  }

  /** Runs change detection so signals, effects and `httpResource` requests are processed. */
  function settle(): void {
    fixture.detectChanges();
    TestBed.tick();
  }

  /** Answers the pending "find wallet by owner" request. */
  async function respondWithWallet(): Promise<TestRequest> {
    const pendingRequest = httpController.expectOne((request) => request.url === WALLET_URL);
    pendingRequest.flush({ id: WALLET_ID, balance: 50_000 });
    // `httpResource` publishes the response asynchronously: wait until the wallet is available,
    // so the transactions request (which depends on it) is issued.
    // Do NOT use `whenStable()` here: it would also wait for that transactions request,
    // which the test has not answered yet, and the test would time out.
    await vi.waitFor(() => {
      settle();
      expect(component['walletResource'].hasValue()).toBe(true);
    });
    settle();
    return pendingRequest;
  }

  /** Expects the pending "list transactions" request and returns it so the test can inspect it. */
  function expectTransactionsRequest(): TestRequest {
    return httpController.expectOne((request) => request.url === TRANSACTIONS_URL);
  }

  /** Answers the pending "list transactions" request with one page of data. */
  async function respondWithTransactionsPage(
    transactions: Record<string, unknown>[],
    pageNumber = 0,
    totalElements = transactions.length,
  ): Promise<void> {
    expectTransactionsRequest().flush(buildPage(transactions, pageNumber, totalElements));
    await fixture.whenStable();
    settle();
  }

  beforeEach(() => {
    currentUser = signal<FakeUser | null>({ id: USER_ID });

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { currentUser } },
      ],
    });

    // The view is not under test here: we test the component logic only (requests, paging).
    TestBed.overrideComponent(MyTransactions, { set: { template: '', imports: [] } });

    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    // Fails the test if an unexpected HTTP request was left unanswered.
    httpController.verify();
  });

  // -------------------------------------------------------------------------
  describe('when nobody is logged in', () => {
    it('sends no request at all', async () => {
      // Arrange: there is no current user.
      currentUser.set(null);

      // Act
      openPage();

      // Assert: neither the wallet nor the transactions are requested.
      httpController.expectNone(() => true);
    });
  });

  // -------------------------------------------------------------------------
  describe('loading the wallet of the logged-in user', () => {
    it('requests the wallet that belongs to the current user', async () => {
      // Act
      openPage();

      // Assert
      const walletRequest = httpController.expectOne((request) => request.url === WALLET_URL);
      expect(walletRequest.request.method).toBe('GET');
      walletRequest.flush({ id: WALLET_ID, balance: 50_000 });
    });

    it('does not request transactions until the wallet is known', async () => {
      // Act: the wallet request is still pending.
      openPage();

      // Assert: only the wallet request exists, the transactions request does not.
      httpController.expectNone((request) => request.url === TRANSACTIONS_URL);

      // Cleanup: answer the wallet request, then the transactions request that follows.
      await respondWithWallet();
      await respondWithTransactionsPage([]);
    });
  });

  // -------------------------------------------------------------------------
  describe('loading transactions', () => {
    it('requests the first page (page 0, 10 per page) once the wallet is loaded', async () => {
      // Arrange
      openPage();

      // Act
      await respondWithWallet();

      // Assert
      const transactionsRequest = expectTransactionsRequest();
      expect(transactionsRequest.request.method).toBe('GET');
      expect(transactionsRequest.request.params.get('page')).toBe('0');
      expect(transactionsRequest.request.params.get('size')).toBe(String(EXPECTED_PAGE_SIZE));
      transactionsRequest.flush(buildPage([]));
    });

    it('exposes the received page of transactions', async () => {
      // Arrange
      openPage();
      await respondWithWallet();
      const receivedTransactions = [
        buildTransaction({ reference: 'ref-1', amount: 5_000 }),
        buildTransaction({ reference: 'ref-2', type: 'WITHDRAWAL', amount: 2_000 }),
      ];

      // Act
      await respondWithTransactionsPage(receivedTransactions);

      // Assert
      const displayedPage = component['transactionsPage']();
      expect(displayedPage?.content).toHaveLength(2);
      expect(displayedPage?.content.map((transaction) => transaction.reference)).toEqual([
        'ref-1',
        'ref-2',
      ]);
    });

    it('exposes an empty page when the user has no transaction yet', async () => {
      openPage();
      await respondWithWallet();

      await respondWithTransactionsPage([]);

      expect(component['transactionsPage']()?.content).toEqual([]);
    });

    it('has no page to display before the backend has answered', async () => {
      openPage();
      await respondWithWallet();

      // Assert: the transactions request is sent but not answered yet.
      expect(component['transactionsPage']()).toBeUndefined();

      // Cleanup
      await respondWithTransactionsPage([]);
    });
  });

  // -------------------------------------------------------------------------
  describe('pagination', () => {
    it('starts on the first page (index 0)', async () => {
      openPage();
      await respondWithWallet();

      expect(component['pageIndex']()).toBe(0);

      await respondWithTransactionsPage([]);
    });

    it('requests the next page from the backend when the page index changes', async () => {
      // Arrange: first page loaded, 25 transactions exist in total.
      openPage();
      await respondWithWallet();
      await respondWithTransactionsPage([buildTransaction()], 0, 25);

      // Act: the user clicks "next page".
      component['pageIndex'].set(1);
      settle();

      // Assert: the backend is asked for page 1 (the second page).
      const secondPageRequest = expectTransactionsRequest();
      expect(secondPageRequest.request.params.get('page')).toBe('1');
      expect(secondPageRequest.request.params.get('size')).toBe(String(EXPECTED_PAGE_SIZE));
      secondPageRequest.flush(
        buildPage([buildTransaction({ reference: 'second-page-ref' })], 1, 25),
      );
      await fixture.whenStable();
      settle();

      expect(component['transactionsPage']()?.content[0].reference).toBe('second-page-ref');
    });

    it('does not request the wallet again when the user changes page', async () => {
      // Arrange
      openPage();
      await respondWithWallet();
      await respondWithTransactionsPage([buildTransaction()], 0, 25);

      // Act
      component['pageIndex'].set(2);
      settle();

      // Assert: only the transactions request is sent (verify() would fail on a second wallet call).
      httpController.expectNone((request) => request.url === WALLET_URL);
      await respondWithTransactionsPage([], 2, 25);
    });
  });

  // -------------------------------------------------------------------------
  describe('display helpers', () => {
    it('uses the shared client labels for transaction types', async () => {
      openPage();
      await respondWithWallet();

      expect(component['typeLabels']).toBe(CLIENT_TRANSACTION_LABELS);

      await respondWithTransactionsPage([]);
    });

    it('uses the shared tones (badge colours) for transaction types', async () => {
      openPage();
      await respondWithWallet();

      expect(component['typeTones']).toBe(TRANSACTION_TYPE_TONES);

      await respondWithTransactionsPage([]);
    });
  });
});
