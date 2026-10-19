import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal, WritableSignal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { AuthService } from '@/core/auth/auth.service';
import { API_ENDPOINTS } from '@/core/config/api-endpoints';
import { groupThousands } from '@/core/utils/number-format';
import {
  TRANSACTION_TYPE_LABELS,
  TRANSACTION_TYPE_TONES,
} from '@/shared/display/transaction-display';
import { AdminDashboard } from './admin-dashboard';

// ---------------------------------------------------------------------------
// Test data
// ---------------------------------------------------------------------------

/** "Today" for every test: Monday 19 October 2026 (month index 9 = October). */
const TODAY = new Date(2026, 9, 19, 12, 0, 0);

const USERS_URL = API_ENDPOINTS.users.collection;
const WALLETS_URL = API_ENDPOINTS.wallets.collection;
const TRANSACTIONS_URL = API_ENDPOINTS.transactions.collection;

/** Same values as the constants in `admin-dashboard.ts`. */
const EXPECTED_RECENT_USERS_SIZE = 5;
const EXPECTED_WALLETS_FETCH_SIZE = 200;
const EXPECTED_TRANSACTIONS_SAMPLE_SIZE = 100;
const EXPECTED_RECENT_TRANSACTIONS_COUNT = 5;
const EXPECTED_MAX_BAR_HEIGHT = 180;

type RequestedResource = 'users' | 'wallets' | 'transactions';

interface FakeAdmin {
  firstName: string;
  lastName: string;
}

let idCounter = 0;

/** Builds a backend-like user. */
function buildUser(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  idCounter += 1;
  return { id: idCounter, firstName: 'Awa', lastName: 'Koné', role: 'USER', ...overrides };
}

/** Builds a backend-like wallet. */
function buildWallet(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  idCounter += 1;
  return { id: idCounter, userId: idCounter, balance: 1_000, ...overrides };
}

/** Builds a backend-like transaction. By default: a successful deposit of 1,000 FCFA made today. */
function buildTransaction(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  idCounter += 1;
  return {
    id: idCounter,
    reference: `reference-${idCounter}`,
    type: 'DEPOSIT',
    status: 'SUCCESS',
    amount: 1_000,
    createdAt: daysAgo(0),
    ...overrides,
  };
}

/** ISO date of a given number of days before "today" (0 = today, 1 = yesterday...), at 10:00 local time. */
function daysAgo(numberOfDays: number): string {
  return new Date(2026, 9, 19 - numberOfDays, 10, 0, 0).toISOString();
}

/** Wraps items in the paginated envelope returned by the backend. */
function buildPage(content: unknown[], totalElements = content.length): Record<string, unknown> {
  return { content, totalElements, totalPages: 1 };
}

// ---------------------------------------------------------------------------
// Tests
// ---------------------------------------------------------------------------

describe('AdminDashboard (admin home page)', () => {
  let fixture: ComponentFixture<AdminDashboard>;
  let component: AdminDashboard;
  let httpController: HttpTestingController;

  // Fake of the logged-in admin, controllable from each test.
  let currentUser: WritableSignal<FakeAdmin | null>;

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

  /** Finds the pending request of one of the three resources of the dashboard. */
  function expectRequestTo(resource: RequestedResource) {
    const urls: Record<RequestedResource, string> = {
      users: USERS_URL,
      wallets: WALLETS_URL,
      transactions: TRANSACTIONS_URL,
    };
    return httpController.expectOne((request) => request.url === urls[resource]);
  }

  /** Reads the loading status of one of the three resources of the dashboard. */
  function statusOf(resource: RequestedResource): string {
    const resources = {
      users: component['usersResource'],
      wallets: component['walletsResource'],
      transactions: component['transactionsResource'],
    };
    return resources[resource].status();
  }

  /** Answers one resource request, then waits until the dashboard has taken the answer into account. */
  async function answer(resource: RequestedResource, body: Record<string, unknown>): Promise<void> {
    expectRequestTo(resource).flush(body);
    await waitUntil(() => statusOf(resource) === 'resolved');
  }

  /** Answers the 3 requests of the dashboard with the given data. */
  async function answerAll(
    data: {
      users?: unknown[];
      totalUsers?: number;
      wallets?: unknown[];
      totalWallets?: number;
      transactions?: unknown[];
      totalTransactions?: number;
    } = {},
  ): Promise<void> {
    const { users = [], wallets = [], transactions = [] } = data;
    await answer('users', buildPage(users, data.totalUsers ?? users.length));
    await answer('wallets', buildPage(wallets, data.totalWallets ?? wallets.length));
    await answer(
      'transactions',
      buildPage(transactions, data.totalTransactions ?? transactions.length),
    );
  }

  /** Creates the dashboard, which immediately requests users, wallets and transactions. */
  function openDashboard(): void {
    fixture = TestBed.createComponent(AdminDashboard);
    component = fixture.componentInstance;
    settle();
  }

  beforeEach(() => {
    // Freeze ONLY the clock (not timers) so "today" and the 7-day chart are deterministic.
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(TODAY);

    currentUser = signal<FakeAdmin | null>({ firstName: 'Yoann', lastName: 'Emmanuel' });

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { currentUser } },
      ],
    });

    // The view is not under test here: we test the component logic only (requests, KPIs, chart).
    // Must run BEFORE any `TestBed.inject(...)`, otherwise the test module is already instantiated.
    TestBed.overrideComponent(AdminDashboard, { set: { template: '', imports: [] } });

    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    // Fails the test if an unexpected HTTP request was left unanswered.
    httpController.verify();
    vi.useRealTimers();
  });

  // -------------------------------------------------------------------------
  describe('initial loading', () => {
    it('requests the 5 newest users', async () => {
      openDashboard();

      const usersRequest = expectRequestTo('users');
      expect(usersRequest.request.method).toBe('GET');
      expect(usersRequest.request.params.get('page')).toBe('0');
      expect(usersRequest.request.params.get('size')).toBe(String(EXPECTED_RECENT_USERS_SIZE));
      expect(usersRequest.request.params.get('sort')).toBe('createdAt,desc');

      // Cleanup: answer the 3 requests (the users one is already taken from the pending list).
      usersRequest.flush(buildPage([]));
      await answer('wallets', buildPage([]));
      await answer('transactions', buildPage([]));
    });

    it('requests up to 200 wallets', async () => {
      openDashboard();

      const walletsRequest = expectRequestTo('wallets');
      expect(walletsRequest.request.params.get('page')).toBe('0');
      expect(walletsRequest.request.params.get('size')).toBe(String(EXPECTED_WALLETS_FETCH_SIZE));
      expect(walletsRequest.request.params.get('sort')).toBe('id');

      // Cleanup
      walletsRequest.flush(buildPage([]));
      await answer('users', buildPage([]));
      await answer('transactions', buildPage([]));
    });

    it('requests a sample of the 100 newest transactions', async () => {
      openDashboard();

      const transactionsRequest = expectRequestTo('transactions');
      expect(transactionsRequest.request.params.get('page')).toBe('0');
      expect(transactionsRequest.request.params.get('size')).toBe(
        String(EXPECTED_TRANSACTIONS_SAMPLE_SIZE),
      );
      expect(transactionsRequest.request.params.get('sort')).toBe('createdAt,desc');

      // Cleanup
      transactionsRequest.flush(buildPage([]));
      await answer('users', buildPage([]));
      await answer('wallets', buildPage([]));
    });

    it('has no overview, no KPI card and no error before the backend has answered', async () => {
      openDashboard();

      expect(component['overview']()).toBeUndefined();
      expect(component['kpiCards']()).toEqual([]);
      expect(component['hasError']()).toBe(false);

      // Cleanup
      await answerAll();
    });

    it('has no overview as long as ONE of the three answers is missing', async () => {
      openDashboard();

      // Act: users and wallets answered, transactions still pending.
      await answer('users', buildPage([buildUser()]));
      await answer('wallets', buildPage([buildWallet()]));

      // Assert
      expect(component['overview']()).toBeUndefined();
      expect(component['kpiCards']()).toEqual([]);

      // Cleanup
      await answer('transactions', buildPage([]));
    });
  });

  // -------------------------------------------------------------------------
  describe('overview', () => {
    it('counts users, wallets and transactions from the backend totals (not from the page sizes)', async () => {
      openDashboard();

      await answerAll({
        users: [buildUser()],
        totalUsers: 1_250,
        wallets: [buildWallet()],
        totalWallets: 1_100,
        transactions: [buildTransaction()],
        totalTransactions: 4_321,
      });

      const overview = component['overview']();
      expect(overview?.totalUsers).toBe(1_250);
      expect(overview?.totalWallets).toBe(1_100);
      expect(overview?.totalTransactions).toBe(4_321);
    });

    it('adds up the balance of all the received wallets', async () => {
      openDashboard();

      await answerAll({
        wallets: [
          buildWallet({ balance: 2_500_000 }),
          buildWallet({ balance: 1_000_000 }),
          buildWallet({ balance: 0 }),
        ],
      });

      expect(component['overview']()?.totalBalance).toBe(3_500_000);
    });

    it('lists the received users as the recent users', async () => {
      openDashboard();
      const receivedUsers = [buildUser({ lastName: 'Koné' }), buildUser({ lastName: 'Traoré' })];

      await answerAll({ users: receivedUsers });

      const recentUsers = component['overview']()?.recentUsers;
      expect(recentUsers?.map((user) => user.lastName)).toEqual(['Koné', 'Traoré']);
    });

    it('keeps only the 5 newest transactions as the recent transactions', async () => {
      // Arrange: the backend returns 8 transactions (already sorted newest first).
      openDashboard();
      const eightTransactions = Array.from({ length: 8 }, (_, index) =>
        buildTransaction({ reference: `ref-${index + 1}` }),
      );

      // Act
      await answerAll({ transactions: eightTransactions });

      // Assert: the first 5 are kept, but the whole sample stays available for the chart.
      const overview = component['overview']();
      expect(overview?.recentTransactions).toHaveLength(EXPECTED_RECENT_TRANSACTIONS_COUNT);
      expect(overview?.recentTransactions.map((transaction) => transaction.reference)).toEqual([
        'ref-1',
        'ref-2',
        'ref-3',
        'ref-4',
        'ref-5',
      ]);
      expect(overview?.sample).toHaveLength(8);
    });
  });

  // -------------------------------------------------------------------------
  describe('KPI cards', () => {
    it('shows 4 cards: users, wallets, cumulated balance and transactions, in this order', async () => {
      openDashboard();

      await answerAll();

      const cardLabels = component['kpiCards']().map((card) => card.label);
      expect(cardLabels).toEqual(['Utilisateurs', 'Portefeuilles', 'Solde cumulé', 'Transactions']);
    });

    it('shows the counts with grouped thousands', async () => {
      openDashboard();

      await answerAll({ totalUsers: 1_250, totalWallets: 1_100, totalTransactions: 4_321 });

      const [usersCard, walletsCard, , transactionsCard] = component['kpiCards']();
      expect(usersCard.value).toBe(groupThousands(1_250));
      expect(walletsCard.value).toBe(groupThousands(1_100));
      expect(transactionsCard.value).toBe(groupThousands(4_321));
    });

    it('shows the cumulated balance in millions of FCFA with one decimal', async () => {
      // Arrange: 2,500,000 + 1,000,000 = 3.5 million.
      openDashboard();

      await answerAll({
        wallets: [buildWallet({ balance: 2_500_000 }), buildWallet({ balance: 1_000_000 })],
      });

      const balanceCard = component['kpiCards']()[2];
      expect(balanceCard.value).toBe('3,5');
      expect(balanceCard.unit).toBe('M FCFA');
    });

    it('shows a cumulated balance of 0,0 M FCFA when there is no wallet', async () => {
      openDashboard();

      await answerAll();

      expect(component['kpiCards']()[2].value).toBe('0,0');
    });

    it('links each card to its admin page', async () => {
      openDashboard();

      await answerAll();

      const cardRoutes = component['kpiCards']().map((card) => card.route);
      expect(cardRoutes).toEqual([
        '/admin/users',
        '/admin/wallets',
        '/admin/wallets',
        '/admin/transactions',
      ]);
    });
  });

  // -------------------------------------------------------------------------
  describe('error handling and reload', () => {
    it('reports an error when ONE of the three requests fails', async () => {
      openDashboard();

      // Act: wallets fail, the two others succeed.
      expectRequestTo('wallets').flush(
        { message: 'Server error' },
        { status: 500, statusText: 'Internal Server Error' },
      );
      await answer('users', buildPage([]));
      await answer('transactions', buildPage([]));
      await waitUntil(() => statusOf('wallets') === 'error');

      // Assert
      expect(component['hasError']()).toBe(true);
    });

    it('reports no error when the three requests succeed', async () => {
      openDashboard();

      await answerAll();

      expect(component['hasError']()).toBe(false);
    });

    it('requests the three resources again on reload', async () => {
      // Arrange: dashboard already loaded once.
      openDashboard();
      await answerAll();

      // Act: the admin clicks the "reload" button.
      component['reload']();
      settle();

      // Assert: users, wallets and transactions are all requested again.
      await answerAll({ totalUsers: 2_000 });
      expect(component['overview']()?.totalUsers).toBe(2_000);
    });
  });

  // -------------------------------------------------------------------------
  describe('admin name', () => {
    it('shows the full name "<first name> <last name>" of the logged-in admin', async () => {
      openDashboard();

      expect(component['adminFullName']()).toBe('Yoann Emmanuel');

      // Cleanup
      await answerAll();
    });

    it('falls back to "Admin" when nobody is logged in', async () => {
      currentUser.set(null);
      openDashboard();

      expect(component['adminFullName']()).toBe('Admin');

      // Cleanup
      await answerAll();
    });
  });

  // -------------------------------------------------------------------------
  describe('7-day chart', () => {
    it('shows 7 days ending today, labelled with French weekday abbreviations', async () => {
      // Arrange: today is a Monday, so the 7 days are Tuesday ... Monday.
      openDashboard();

      // Act
      await answerAll();

      // Assert
      const dayLabels = component['chartDays']().map((day) => day.label);
      expect(dayLabels).toEqual(['Mar', 'Mer', 'Jeu', 'Ven', 'Sam', 'Dim', 'Lun']);
    });

    it('draws flat bars (height 0) when there is no transaction', async () => {
      openDashboard();

      await answerAll();

      for (const day of component['chartDays']()) {
        expect(day.depositHeight).toBe(0);
        expect(day.withdrawalHeight).toBe(0);
      }
    });

    it('draws the biggest amount at the maximum height and scales the others proportionally', async () => {
      // Arrange: today 10,000 deposited and 5,000 withdrawn; yesterday 2,500 deposited.
      openDashboard();

      // Act
      await answerAll({
        transactions: [
          buildTransaction({ type: 'DEPOSIT', amount: 10_000, createdAt: daysAgo(0) }),
          buildTransaction({ type: 'WITHDRAWAL', amount: 5_000, createdAt: daysAgo(0) }),
          buildTransaction({ type: 'DEPOSIT', amount: 2_500, createdAt: daysAgo(1) }),
        ],
      });

      // Assert: 10,000 -> 180 px, 5,000 -> 90 px, 2,500 -> 45 px.
      const chartDays = component['chartDays']();
      const today = chartDays[6];
      const yesterday = chartDays[5];
      expect(today.depositHeight).toBe(EXPECTED_MAX_BAR_HEIGHT);
      expect(today.withdrawalHeight).toBe(EXPECTED_MAX_BAR_HEIGHT / 2);
      expect(yesterday.depositHeight).toBe(45);
      expect(yesterday.withdrawalHeight).toBe(0);
    });

    it('adds up several transactions of the same day and same type', async () => {
      // Arrange: today 3,000 + 3,000 deposited and 6,000 withdrawn = the same amount (bars of equal height).
      openDashboard();

      await answerAll({
        transactions: [
          buildTransaction({ type: 'DEPOSIT', amount: 3_000 }),
          buildTransaction({ type: 'DEPOSIT', amount: 3_000 }),
          buildTransaction({ type: 'WITHDRAWAL', amount: 6_000 }),
        ],
      });

      const today = component['chartDays']()[6];
      expect(today.depositHeight).toBe(EXPECTED_MAX_BAR_HEIGHT);
      expect(today.withdrawalHeight).toBe(EXPECTED_MAX_BAR_HEIGHT);
    });

    it('includes a transaction made 6 days ago (the first day of the chart)', async () => {
      // Arrange: 4,000 deposited 6 days ago, 8,000 deposited today.
      openDashboard();

      await answerAll({
        transactions: [
          buildTransaction({ amount: 4_000, createdAt: daysAgo(6) }),
          buildTransaction({ amount: 8_000, createdAt: daysAgo(0) }),
        ],
      });

      const chartDays = component['chartDays']();
      expect(chartDays[0].depositHeight).toBe(EXPECTED_MAX_BAR_HEIGHT / 2);
      expect(chartDays[6].depositHeight).toBe(EXPECTED_MAX_BAR_HEIGHT);
    });

    it('ignores transactions older than 7 days, even for the scale of the bars', async () => {
      // Arrange: a huge deposit made 7 days ago must not shrink today's bar.
      openDashboard();

      await answerAll({
        transactions: [
          buildTransaction({ amount: 999_999, createdAt: daysAgo(7) }),
          buildTransaction({ amount: 1_000, createdAt: daysAgo(0) }),
        ],
      });

      const chartDays = component['chartDays']();
      expect(chartDays[6].depositHeight).toBe(EXPECTED_MAX_BAR_HEIGHT);
      expect(chartDays.slice(0, 6).every((day) => day.depositHeight === 0)).toBe(true);
    });
  });

  // -------------------------------------------------------------------------
  describe('display helpers', () => {
    it('uses the shared admin labels and tones for transaction types', async () => {
      openDashboard();

      expect(component['typeLabels']).toBe(TRANSACTION_TYPE_LABELS);
      expect(component['typeTones']).toBe(TRANSACTION_TYPE_TONES);

      // Cleanup
      await answerAll();
    });
  });
});
