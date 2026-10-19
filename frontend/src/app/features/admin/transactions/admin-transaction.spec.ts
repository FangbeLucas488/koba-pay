import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
  TestRequest,
} from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { API_ENDPOINTS } from '@/core/config/api-endpoints';
import { Transaction } from '@/core/models/transaction.model';
import { TransactionService } from '@/core/services/transaction.service';
import {
  TRANSACTION_TYPE_LABELS,
  TRANSACTION_TYPE_TONES,
} from '@/shared/display/transaction-display';
import { AdminTransactions } from './admin-transactions';

// ---------------------------------------------------------------------------
// Test data
// ---------------------------------------------------------------------------

const TRANSACTIONS_URL = API_ENDPOINTS.transactions.collection;

/** Same values as the constants in `admin-transactions.ts`. */
const EXPECTED_PAGE_SIZE = 8;
const SEARCH_DEBOUNCE_MS = 300;

let transactionIdCounter = 0;
let takenRequest: TestRequest | null = null;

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

/** Lets a plain backend-like object be passed where the component expects a `Transaction`. */
function asTransaction(transaction: Record<string, unknown>): Transaction {
  return transaction as unknown as Transaction;
}

/** Wraps transactions in the paginated envelope returned by the backend. */
function buildPage(content: unknown[], totalElements = content.length): Record<string, unknown> {
  return {
    content,
    totalElements,
    totalPages: Math.max(1, Math.ceil(totalElements / EXPECTED_PAGE_SIZE)),
  };
}

// ---------------------------------------------------------------------------
// Tests
// ---------------------------------------------------------------------------

describe('AdminTransactions (admin transactions list page)', () => {
  let fixture: ComponentFixture<AdminTransactions>;
  let component: AdminTransactions;
  let httpController: HttpTestingController;

  // Fake of the transaction service, controllable from each test.
  let deleteTransaction: ReturnType<typeof vi.fn>;

  /** Runs change detection twice so chained signals / effects / resource requests are processed. */
  function settle(): void {
    for (let round = 0; round < 2; round++) {
      fixture.detectChanges();
      TestBed.tick();
    }
  }

  /** Waits until a condition becomes true (processing signals while waiting). */
  async function waitUntil(condition: () => boolean): Promise<void> {
    await vi.waitFor(() => {
      settle();
      expect(condition()).toBe(true);
    });
  }

  /** Returns every request sent to the transactions endpoint that has not been answered (or cancelled) yet. */
  function pendingRequests(): TestRequest[] {
    return httpController
      .match((request) => request.url === TRANSACTIONS_URL)
      .filter((request) => !request.cancelled);
  }

  /** Returns the most recent pending request sent to the transactions endpoint. */
  function latestRequest(): TestRequest {
    const requests = pendingRequests();
    if (requests.length > 0) {
      takenRequest = requests[requests.length - 1];
    }
    expect(takenRequest).not.toBeNull();
    return takenRequest as TestRequest;
  }
  /** Answers the pending request, then waits until the component has taken the answer into account. */
  async function answer(
    transactions: unknown[],
    totalElements = transactions.length,
  ): Promise<void> {
    latestRequest().flush(buildPage(transactions, totalElements));
    takenRequest = null; // la requête est consommée, on repart de zéro
    await waitUntil(() => component['transactionsResource'].status() === 'resolved');
  }

  /** Creates the page, which immediately requests the first page of transactions. */
  function openPage(): void {
    fixture = TestBed.createComponent(AdminTransactions);
    component = fixture.componentInstance;
    settle();
  }

  /** Creates the page and answers the initial request. */
  async function openPageAndLoad(transactions: unknown[] = []): Promise<void> {
    openPage();
    await answer(transactions);
  }

  beforeEach(() => {
    deleteTransaction = vi.fn().mockReturnValue(of(undefined)); // By default the backend accepts every deletion.

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: TransactionService, useValue: { delete: deleteTransaction } },
      ],
    });

    // The view is not under test here: we test the component logic only (requests, filters, totals, deletion).
    // Must run BEFORE any `TestBed.inject(...)`, otherwise the test module is already instantiated.
    TestBed.overrideComponent(AdminTransactions, { set: { template: '', imports: [] } });

    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    // Fails the test if an unexpected HTTP request was left unanswered.
    httpController.verify();
  });

  // -------------------------------------------------------------------------
  describe('initial loading', () => {
    it('requests the first page of transactions (8 per page, newest first) with no filter', async () => {
      // Act
      openPage();

      // Assert
      const firstRequest = latestRequest();
      expect(firstRequest.request.method).toBe('GET');
      expect(firstRequest.request.params.get('page')).toBe('0');
      expect(firstRequest.request.params.get('size')).toBe(String(EXPECTED_PAGE_SIZE));
      expect(firstRequest.request.params.get('sort')).toBe('createdAt,desc');
      expect(firstRequest.request.params.has('search')).toBe(false);
      expect(firstRequest.request.params.has('type')).toBe(false);

      // Cleanup
      firstRequest.flush(buildPage([]));
      await waitUntil(() => component['transactionsResource'].status() === 'resolved');
    });

    it('exposes the received page of transactions', async () => {
      const receivedTransactions = [
        buildTransaction({ reference: 'ref-1' }),
        buildTransaction({ reference: 'ref-2' }),
      ];

      await openPageAndLoad(receivedTransactions);

      const displayedPage = component['transactionsPage']();
      expect(displayedPage?.content.map((transaction) => transaction.reference)).toEqual([
        'ref-1',
        'ref-2',
      ]);
    });

    it('has no page to display before the backend has answered', async () => {
      openPage();

      expect(component['transactionsPage']()).toBeUndefined();

      // Cleanup
      await answer([]);
    });

    it('starts with an empty search, the "ALL" type filter and the first page', async () => {
      await openPageAndLoad();

      expect(component['searchText']()).toBe('');
      expect(component['typeFilter']()).toBe('ALL');
      expect(component['pageIndex']()).toBe(0);
    });
  });

  // -------------------------------------------------------------------------
  describe('type filter', () => {
    it('offers the filters "Toutes", "Dépôts" and "Retraits" (ALL, DEPOSIT, WITHDRAWAL)', async () => {
      await openPageAndLoad();

      const optionValues = component['typeFilterOptions'].map((option) => option.value);
      expect(optionValues).toEqual(['ALL', 'DEPOSIT', 'WITHDRAWAL']);
    });

    it('asks the backend for deposits only when "DEPOSIT" is selected', async () => {
      await openPageAndLoad();

      component['changeTypeFilter']('DEPOSIT');
      settle();

      const filteredRequest = latestRequest();
      expect(filteredRequest.request.params.get('type')).toBe('DEPOSIT');
      await answer([]);
    });

    it('asks the backend for withdrawals only when "WITHDRAWAL" is selected', async () => {
      await openPageAndLoad();

      component['changeTypeFilter']('WITHDRAWAL');
      settle();

      const filteredRequest = latestRequest();
      expect(filteredRequest.request.params.get('type')).toBe('WITHDRAWAL');
      await answer([]);
    });

    it('sends no type parameter when going back to "ALL"', async () => {
      // Arrange: the "DEPOSIT" filter is applied first.
      await openPageAndLoad();
      component['changeTypeFilter']('DEPOSIT');
      settle();
      await answer([]);

      // Act
      component['changeTypeFilter']('ALL');
      settle();

      // Assert
      expect(latestRequest().request.params.has('type')).toBe(false);
      await answer([]);
    });

    it('goes back to the first page when the type filter changes', async () => {
      // Arrange: the admin is on the third page.
      await openPageAndLoad();
      component['pageIndex'].set(2);
      settle();
      await answer([], 40);

      // Act
      component['changeTypeFilter']('WITHDRAWAL');
      settle();

      // Assert
      expect(component['pageIndex']()).toBe(0);
      expect(latestRequest().request.params.get('page')).toBe('0');
      await answer([]);
    });
  });

  // -------------------------------------------------------------------------
  describe('pagination', () => {
    it('requests the matching page from the backend when the page index changes', async () => {
      await openPageAndLoad([buildTransaction()]);

      component['pageIndex'].set(2);
      settle();

      const thirdPageRequest = latestRequest();
      expect(thirdPageRequest.request.params.get('page')).toBe('2');
      expect(thirdPageRequest.request.params.get('size')).toBe(String(EXPECTED_PAGE_SIZE));
      await answer([buildTransaction()], 40);
    });
  });

  // -------------------------------------------------------------------------
  describe('search (debounced)', () => {
    // The 300 ms debounce is based on RxJS timers (setInterval): we freeze only those.
    beforeEach(() => {
      vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval', 'Date'] });
    });

    afterEach(() => {
      vi.useRealTimers();
    });

    it('does not call the backend while the admin is still typing (before 300 ms)', async () => {
      await openPageAndLoad();

      component['searchText'].set('ref-12');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS - 1);
      settle();

      expect(pendingRequests()).toHaveLength(0);
    });

    it('calls the backend with the search term once the admin stops typing for 300 ms', async () => {
      await openPageAndLoad();

      component['searchText'].set('ref-12');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS);
      settle();

      expect(latestRequest().request.params.get('search')).toBe('ref-12');
      await answer([]);
    });

    it('sends only ONE request for a burst of keystrokes (only the last text counts)', async () => {
      await openPageAndLoad();

      // The admin types "r", "re", then "ref" quickly (less than 300 ms between keys).
      component['searchText'].set('r');
      settle();
      vi.advanceTimersByTime(100);
      component['searchText'].set('re');
      settle();
      vi.advanceTimersByTime(100);
      component['searchText'].set('ref');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS);
      settle();

      const sentRequests = pendingRequests();
      expect(sentRequests).toHaveLength(1);
      expect(sentRequests[0].request.params.get('search')).toBe('ref');
      sentRequests[0].flush(buildPage([]));
      await waitUntil(() => component['transactionsResource'].status() === 'resolved');
    });

    it('removes leading and trailing spaces from the search term', async () => {
      await openPageAndLoad();

      component['searchText'].set('   ref-12   ');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS);
      settle();

      expect(latestRequest().request.params.get('search')).toBe('ref-12');
      await answer([]);
    });

    it('goes back to the first page when a new search is applied', async () => {
      // Arrange: the admin is on the fourth page.
      await openPageAndLoad();
      component['pageIndex'].set(3);
      settle();
      await answer([], 80);

      // Act: the admin searches for something.
      component['searchText'].set('ref-12');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS);
      settle();

      // Assert
      expect(component['pageIndex']()).toBe(0);
      const searchRequest = latestRequest();
      expect(searchRequest.request.params.get('page')).toBe('0');
      expect(searchRequest.request.params.get('search')).toBe('ref-12');
      await answer([]);
    });

    it('combines the search term and the type filter in the same request', async () => {
      await openPageAndLoad();

      component['changeTypeFilter']('DEPOSIT');
      settle();
      await answer([]);
      component['searchText'].set('ref-12');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS);
      settle();

      const combinedRequest = latestRequest();
      expect(combinedRequest.request.params.get('search')).toBe('ref-12');
      expect(combinedRequest.request.params.get('type')).toBe('DEPOSIT');
      await answer([]);
    });
  });

  // -------------------------------------------------------------------------
  describe('totals of the displayed transactions', () => {
    it('are both 0 before the backend has answered', async () => {
      openPage();

      expect(component['displayedDepositTotal']()).toBe(0);
      expect(component['displayedWithdrawalTotal']()).toBe(0);

      // Cleanup
      await answer([]);
    });

    it('are both 0 when the page contains no transaction', async () => {
      await openPageAndLoad([]);

      expect(component['displayedDepositTotal']()).toBe(0);
      expect(component['displayedWithdrawalTotal']()).toBe(0);
    });

    it('add up the deposits of the displayed page', async () => {
      await openPageAndLoad([
        buildTransaction({ type: 'DEPOSIT', amount: 10_000 }),
        buildTransaction({ type: 'DEPOSIT', amount: 5_000 }),
      ]);

      expect(component['displayedDepositTotal']()).toBe(15_000);
    });

    it('add up the withdrawals of the displayed page', async () => {
      await openPageAndLoad([
        buildTransaction({ type: 'WITHDRAWAL', amount: 2_000 }),
        buildTransaction({ type: 'WITHDRAWAL', amount: 3_500 }),
      ]);

      expect(component['displayedWithdrawalTotal']()).toBe(5_500);
    });

    it('keep deposits and withdrawals separate from each other', async () => {
      await openPageAndLoad([
        buildTransaction({ type: 'DEPOSIT', amount: 20_000 }),
        buildTransaction({ type: 'WITHDRAWAL', amount: 8_000 }),
      ]);

      expect(component['displayedDepositTotal']()).toBe(20_000);
      expect(component['displayedWithdrawalTotal']()).toBe(8_000);
    });

    it('only count the CURRENT page, and change when another page is displayed', async () => {
      // Arrange: first page = 10,000 deposited.
      await openPageAndLoad([buildTransaction({ type: 'DEPOSIT', amount: 10_000 })]);
      expect(component['displayedDepositTotal']()).toBe(10_000);

      // Act: the admin goes to the second page, which holds 3,000 deposited.
      component['pageIndex'].set(1);
      settle();
      await answer([buildTransaction({ type: 'DEPOSIT', amount: 3_000 })], 20);

      // Assert: the total is the one of the new page only.
      expect(component['displayedDepositTotal']()).toBe(3_000);
    });
  });

  // -------------------------------------------------------------------------
  describe('asking to delete a transaction', () => {
    it('has no transaction pending deletion at the start, and an empty dialog title', async () => {
      await openPageAndLoad();

      expect(component['transactionPendingDeletion']()).toBeNull();
      expect(component['deletionTitle']()).toBe('');
    });

    it('remembers the transaction to delete and builds the dialog title from its reference', async () => {
      await openPageAndLoad();
      const transactionToDelete = asTransaction(buildTransaction({ reference: 'ref-abc' }));

      component['askDeletion'](transactionToDelete);

      expect(component['transactionPendingDeletion']()).toBe(transactionToDelete);
      expect(component['deletionTitle']()).toBe('Supprimer la transaction ref-abc ?');
    });

    it('clears the error of a previous failed deletion', async () => {
      // Arrange: a previous deletion failed.
      await openPageAndLoad();
      component['deletionError'].set('La suppression de la transaction a échoué.');

      // Act
      component['askDeletion'](asTransaction(buildTransaction()));

      // Assert
      expect(component['deletionError']()).toBeNull();
    });
  });

  // -------------------------------------------------------------------------
  describe('confirming the deletion of a transaction', () => {
    it('does nothing when no transaction is pending deletion', async () => {
      await openPageAndLoad();

      await component['confirmDeletion']();

      expect(deleteTransaction).not.toHaveBeenCalled();
      expect(pendingRequests()).toHaveLength(0);
    });

    it('deletes the chosen transaction through the transaction service', async () => {
      await openPageAndLoad();
      component['askDeletion'](asTransaction(buildTransaction({ id: 77 })));

      await component['confirmDeletion']();
      settle();

      expect(deleteTransaction).toHaveBeenCalledTimes(1);
      expect(deleteTransaction).toHaveBeenCalledWith(77);

      // Cleanup: the list is reloaded after a deletion.
      await answer([]);
    });

    it('on success: reloads the list, closes the dialog and shows no error', async () => {
      await openPageAndLoad([buildTransaction({ id: 77 })]);
      component['askDeletion'](asTransaction(buildTransaction({ id: 77 })));

      await component['confirmDeletion']();
      settle();

      // The list is requested again, so the deleted transaction disappears from the screen.
      await answer([]);
      expect(component['transactionsPage']()?.content).toEqual([]);
      expect(component['transactionPendingDeletion']()).toBeNull();
      expect(component['deletionError']()).toBeNull();
      expect(component['isDeleting']()).toBe(false);
    });

    it('is "deleting" while the backend has not answered, then stops', async () => {
      // Arrange: the backend answer is held back until we decide to release it.
      const backendAnswer = new Subject<void>();
      deleteTransaction.mockReturnValue(backendAnswer.asObservable());
      await openPageAndLoad();
      component['askDeletion'](asTransaction(buildTransaction({ id: 77 })));

      // Act 1: the admin confirms, the request is "in flight".
      const deletion = component['confirmDeletion']();
      expect(component['isDeleting']()).toBe(true);

      // Act 2: the backend finally answers.
      backendAnswer.next();
      backendAnswer.complete();
      await deletion;
      settle();

      // Assert
      expect(component['isDeleting']()).toBe(false);

      // Cleanup
      await answer([]);
    });

    it('on failure: shows an error, closes the dialog and does NOT reload the list', async () => {
      // Arrange: the backend refuses the deletion.
      deleteTransaction.mockReturnValue(throwError(() => new Error('Backend is down')));
      await openPageAndLoad();
      component['askDeletion'](asTransaction(buildTransaction({ id: 77 })));

      // Act
      await component['confirmDeletion']();
      settle();

      // Assert
      expect(component['deletionError']()).toEqual(expect.any(String));
      expect(component['deletionError']()).not.toBe('');
      expect(component['transactionPendingDeletion']()).toBeNull();
      expect(component['isDeleting']()).toBe(false);
      expect(pendingRequests()).toHaveLength(0);
    });
  });

  // -------------------------------------------------------------------------
  describe('display helpers', () => {
    it('uses the shared admin labels and tones for transaction types', async () => {
      await openPageAndLoad();

      expect(component['typeLabels']).toBe(TRANSACTION_TYPE_LABELS);
      expect(component['typeTones']).toBe(TRANSACTION_TYPE_TONES);
    });
  });
});
