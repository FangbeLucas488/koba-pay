import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { API_ENDPOINTS } from '@/core/config/api-endpoints';
import { Wallet } from '@/core/models/wallet.model';
import { UserService } from '@/core/services/user.service';
import { AdminWallets } from './admin-wallets';

// ---------------------------------------------------------------------------
// Test data
// ---------------------------------------------------------------------------

const WALLETS_URL = API_ENDPOINTS.wallets.collection;

/** Same value as the constant in `admin-wallets.ts`. */
const EXPECTED_PAGE_SIZE = 8;

let walletIdCounter = 0;

/** Builds a backend-like wallet. */
function buildWallet(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  walletIdCounter += 1;
  return {
    id: walletIdCounter,
    userId: walletIdCounter,
    balance: 1_000,
    createdAt: new Date(2026, 9, 1, 10, 0, 0).toISOString(),
    ...overrides,
  };
}

/** Lets a plain backend-like object be passed where the component expects a `Wallet`. */
function asWallet(wallet: Record<string, unknown>): Wallet {
  return wallet as unknown as Wallet;
}

/** Wraps wallets in the paginated envelope returned by the backend. */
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

describe('AdminWallets (admin wallets list page)', () => {
  let fixture: ComponentFixture<AdminWallets>;
  let component: AdminWallets;
  let httpController: HttpTestingController;

  // Fake of the user service, controllable from each test.
  let getUserById: ReturnType<typeof vi.fn>;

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

  /** Answers the pending wallets request, then waits until the component has taken the answer into account. */
  async function answer(wallets: unknown[], totalElements = wallets.length): Promise<void> {
    httpController
      .expectOne((request) => request.url === WALLETS_URL)
      .flush(buildPage(wallets, totalElements));
    await waitUntil(() => component['walletsResource'].status() === 'resolved');
  }

  /** Creates the page, which immediately requests the first page of wallets. */
  function openPage(): void {
    fixture = TestBed.createComponent(AdminWallets);
    component = fixture.componentInstance;
    settle();
  }

  /** Creates the page and answers the initial request. */
  async function openPageAndLoad(wallets: unknown[] = [], totalElements?: number): Promise<void> {
    openPage();
    await answer(wallets, totalElements);
  }

  /** Waits until the owner names of the given user ids have been loaded. */
  async function waitForOwners(...userIds: number[]): Promise<void> {
    await waitUntil(() => userIds.every((id) => id in component['ownerNames']()));
  }

  beforeEach(() => {
    // By default every user exists: user <id> is named "Awa Koné<id>".
    getUserById = vi.fn((id: number) => of({ id, firstName: 'Awa', lastName: `Koné${id}` }));

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: UserService, useValue: { getById: getUserById } },
      ],
    });

    // The view is not under test here: we test the component logic only (requests, owners, labels).
    // Must run BEFORE any `TestBed.inject(...)`, otherwise the test module is already instantiated.
    TestBed.overrideComponent(AdminWallets, { set: { template: '', imports: [] } });

    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    // Fails the test if an unexpected HTTP request was left unanswered.
    httpController.verify();
  });

  // -------------------------------------------------------------------------
  describe('initial loading', () => {
    it('requests the first page of wallets (8 per page, newest first)', async () => {
      // Act
      openPage();

      // Assert
      const walletsRequest = httpController.expectOne((request) => request.url === WALLETS_URL);
      expect(walletsRequest.request.method).toBe('GET');
      expect(walletsRequest.request.params.get('page')).toBe('0');
      expect(walletsRequest.request.params.get('size')).toBe(String(EXPECTED_PAGE_SIZE));
      expect(walletsRequest.request.params.get('sort')).toBe('createdAt,desc');

      // Cleanup
      walletsRequest.flush(buildPage([]));
      await waitUntil(() => component['walletsResource'].status() === 'resolved');
    });

    it('starts on the first page', async () => {
      await openPageAndLoad();

      expect(component['pageIndex']()).toBe(0);
    });

    it('has no page to display before the backend has answered', async () => {
      openPage();

      expect(component['walletsPage']()).toBeUndefined();

      // Cleanup
      await answer([]);
    });

    it('exposes the received page of wallets', async () => {
      await openPageAndLoad([buildWallet({ id: 501 }), buildWallet({ id: 502 })]);

      const displayedPage = component['walletsPage']();
      expect(displayedPage?.content.map((wallet) => wallet.id)).toEqual([501, 502]);
    });
  });

  // -------------------------------------------------------------------------
  describe('pagination', () => {
    it('requests the matching page from the backend when the page index changes', async () => {
      await openPageAndLoad([buildWallet()], 40);

      component['pageIndex'].set(2);
      settle();

      const thirdPageRequest = httpController.expectOne((request) => request.url === WALLETS_URL);
      expect(thirdPageRequest.request.params.get('page')).toBe('2');
      expect(thirdPageRequest.request.params.get('size')).toBe(String(EXPECTED_PAGE_SIZE));
      thirdPageRequest.flush(buildPage([buildWallet()], 40));
      await waitUntil(() => component['walletsResource'].status() === 'resolved');
    });
  });

  // -------------------------------------------------------------------------
  describe('subtitle', () => {
    it('is empty before the backend has answered', async () => {
      openPage();

      expect(component['subtitle']()).toBe('');

      // Cleanup
      await answer([]);
    });

    it('shows the total number of wallets, formatted in French', async () => {
      await openPageAndLoad([buildWallet()], 1_250);

      expect(component['subtitle']()).toBe(`${(1_250).toLocaleString('fr-FR')} portefeuilles.`);
    });

    it('shows 0 when there is no wallet', async () => {
      await openPageAndLoad([], 0);

      expect(component['subtitle']()).toBe(`${(0).toLocaleString('fr-FR')} portefeuilles.`);
    });
  });

  // -------------------------------------------------------------------------
  describe('wallet number', () => {
    it('pads the wallet id to 4 digits', async () => {
      await openPageAndLoad();

      expect(component['walletNumber'](asWallet({ id: 7 }))).toBe('WL-0007');
      expect(component['walletNumber'](asWallet({ id: 128 }))).toBe('WL-0128');
    });

    it('keeps ids longer than 4 digits as they are', async () => {
      await openPageAndLoad();

      expect(component['walletNumber'](asWallet({ id: 12_345 }))).toBe('WL-12345');
    });
  });

  // -------------------------------------------------------------------------
  describe('owner names', () => {
    it('does not load any owner when the page contains no wallet', async () => {
      await openPageAndLoad([]);

      expect(getUserById).not.toHaveBeenCalled();
      expect(component['ownerNames']()).toEqual({});
    });

    it('loads the owner of each wallet of the page', async () => {
      await openPageAndLoad([buildWallet({ userId: 1 }), buildWallet({ userId: 2 })]);
      await waitForOwners(1, 2);

      expect(getUserById).toHaveBeenCalledTimes(2);
      expect(getUserById).toHaveBeenCalledWith(1);
      expect(getUserById).toHaveBeenCalledWith(2);
      expect(component['ownerNames']()).toEqual({ 1: 'Awa Koné1', 2: 'Awa Koné2' });
    });

    it('loads an owner only once when he owns several wallets of the page', async () => {
      await openPageAndLoad([buildWallet({ userId: 5 }), buildWallet({ userId: 5 })]);
      await waitForOwners(5);

      expect(getUserById).toHaveBeenCalledTimes(1);
      expect(getUserById).toHaveBeenCalledWith(5);
    });

    it('does not load again the owners already known when another page is displayed', async () => {
      // Arrange: first page, owners 1 and 2.
      await openPageAndLoad([buildWallet({ userId: 1 }), buildWallet({ userId: 2 })], 16);
      await waitForOwners(1, 2);

      // Act: second page, owners 2 (already known) and 3 (new).
      component['pageIndex'].set(1);
      settle();
      await answer([buildWallet({ userId: 2 }), buildWallet({ userId: 3 })], 16);
      await waitForOwners(3);

      // Assert: 3 calls in total, never twice for the same owner.
      expect(getUserById.mock.calls.map(([id]) => id).sort()).toEqual([1, 2, 3]);
    });

    it('returns the full name of the owner of a wallet', async () => {
      const wallet = buildWallet({ userId: 9 });
      await openPageAndLoad([wallet]);
      await waitForOwners(9);

      expect(component['ownerName'](asWallet(wallet))).toBe('Awa Koné9');
    });

    it('removes the extra space when the owner has no last name', async () => {
      getUserById.mockReturnValue(of({ id: 9, firstName: 'Awa', lastName: '' }));
      const wallet = buildWallet({ userId: 9 });
      await openPageAndLoad([wallet]);
      await waitForOwners(9);

      expect(component['ownerName'](asWallet(wallet))).toBe('Awa');
    });

    it('falls back to "Utilisateur #id" while the owner is not loaded yet', async () => {
      await openPageAndLoad();

      expect(component['ownerName'](asWallet({ id: 1, userId: 42 }))).toBe('Utilisateur #42');
    });

    it('keeps the fallback for an owner that cannot be loaded, without affecting the others', async () => {
      // Arrange: user 2 does not exist anymore.
      getUserById.mockImplementation((id: number) =>
        id === 2
          ? throwError(() => new Error('Not found'))
          : of({ id, firstName: 'Awa', lastName: `Koné${id}` }),
      );
      const healthyWallet = buildWallet({ userId: 1 });
      const brokenWallet = buildWallet({ userId: 2 });

      // Act
      await openPageAndLoad([healthyWallet, brokenWallet]);
      await waitForOwners(1);

      // Assert
      expect(component['ownerName'](asWallet(healthyWallet))).toBe('Awa Koné1');
      expect(component['ownerName'](asWallet(brokenWallet))).toBe('Utilisateur #2');
      expect(2 in component['ownerNames']()).toBe(false);
    });
  });
});
