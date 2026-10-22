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
import { UserListItem } from '@/core/models/user.model';
import { UserService } from '@/core/services/user.service';
import { formatInternationalPhone } from '@/core/utils/phone.util';
import { AdminUsers } from './admin-users';

// ---------------------------------------------------------------------------
// Test data
// ---------------------------------------------------------------------------

const USERS_URL = API_ENDPOINTS.users.collection;
const WALLETS_URL = API_ENDPOINTS.wallets.collection;

/** Same values as the constants in `admin-users.ts`. */
const EXPECTED_PAGE_SIZE = 8;
const EXPECTED_WALLETS_FETCH_SIZE = 200;
const SEARCH_DEBOUNCE_MS = 300;

let userIdCounter = 0;

/** Builds a backend-like user. By default: a regular client ("USER"). */
function buildUser(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  userIdCounter += 1;
  return {
    id: userIdCounter,
    firstName: 'Awa',
    lastName: 'Koné',
    email: `user${userIdCounter}@example.com`,
    phoneNumber: '+2250712345678',
    role: 'USER',
    createdAt: new Date(2026, 9, 1, 10, 0, 0).toISOString(),
    ...overrides,
  };
}

/** Lets a plain backend-like object be passed where the component expects a `UserListItem`. */
function asUserListItem(user: Record<string, unknown>): UserListItem {
  return user as unknown as UserListItem;
}

/** Wraps items in the paginated envelope returned by the backend. */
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

describe('AdminUsers (admin users list page)', () => {
  let fixture: ComponentFixture<AdminUsers>;
  let component: AdminUsers;
  let httpController: HttpTestingController;

  // Fake of the user service, controllable from each test.
  let deleteUser: ReturnType<typeof vi.fn>;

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

  /** Returns every request sent to the users endpoint that has not been answered (or cancelled) yet. */
  function pendingUsersRequests(): TestRequest[] {
    return httpController.match((request) => request.url === USERS_URL).filter((r) => !r.cancelled);
  }

  /** Returns the most recent pending request sent to the users endpoint. */
  function latestUsersRequest(): TestRequest {
    const pendingRequests = pendingUsersRequests();
    expect(pendingRequests.length).toBeGreaterThan(0);
    return pendingRequests[pendingRequests.length - 1];
  }

  /** Answers the pending users request, then waits until the component has taken the answer into account. */
  async function answerUsers(users: unknown[], totalElements = users.length): Promise<void> {
    latestUsersRequest().flush(buildPage(users, totalElements));
    await waitUntil(() => component['usersResource'].status() === 'resolved');
  }

  /** Answers the pending wallets request, then waits until the component has taken the answer into account. */
  async function answerWallets(wallets: unknown[]): Promise<void> {
    httpController.expectOne((request) => request.url === WALLETS_URL).flush(buildPage(wallets));
    await waitUntil(() => component['walletsResource'].status() === 'resolved');
  }

  /** Creates the page, which immediately requests the users and the wallets. */
  function openPage(): void {
    fixture = TestBed.createComponent(AdminUsers);
    component = fixture.componentInstance;
    settle();
  }

  /** Creates the page and answers both initial requests. */
  async function openPageAndLoad(users: unknown[] = [], wallets: unknown[] = []): Promise<void> {
    openPage();
    await answerUsers(users);
    await answerWallets(wallets);
  }

  beforeEach(() => {
    deleteUser = vi.fn().mockReturnValue(of(undefined)); // By default the backend accepts every deletion.

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: UserService, useValue: { delete: deleteUser } },
      ],
    });

    // The view is not under test here: we test the component logic only (requests, filters, deletion).
    // Must run BEFORE any `TestBed.inject(...)`, otherwise the test module is already instantiated.
    TestBed.overrideComponent(AdminUsers, { set: { template: '', imports: [] } });

    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    // Fails the test if an unexpected HTTP request was left unanswered.
    httpController.verify();
  });

  // -------------------------------------------------------------------------
  describe('initial loading', () => {
    it('requests the first page of users (8 per page, newest first) with no filter', async () => {
      // Act
      openPage();

      // Assert
      const usersRequest = latestUsersRequest();
      expect(usersRequest.request.method).toBe('GET');
      expect(usersRequest.request.params.get('page')).toBe('0');
      expect(usersRequest.request.params.get('size')).toBe(String(EXPECTED_PAGE_SIZE));
      expect(usersRequest.request.params.get('sort')).toBe('createdAt,desc');
      expect(usersRequest.request.params.has('search')).toBe(false);
      expect(usersRequest.request.params.has('role')).toBe(false);

      // Cleanup: answer both requests.
      usersRequest.flush(buildPage([]));
      await answerWallets([]);
    });

    it('also requests the wallets (up to 200) to show each user balance', async () => {
      openPage();

      const walletsRequest = httpController.expectOne((request) => request.url === WALLETS_URL);
      expect(walletsRequest.request.method).toBe('GET');
      expect(walletsRequest.request.params.get('page')).toBe('0');
      expect(walletsRequest.request.params.get('size')).toBe(String(EXPECTED_WALLETS_FETCH_SIZE));
      expect(walletsRequest.request.params.get('sort')).toBe('id');

      // Cleanup
      walletsRequest.flush(buildPage([]));
      await answerUsers([]);
    });

    it('exposes the received page of users', async () => {
      const receivedUsers = [buildUser({ lastName: 'Koné' }), buildUser({ lastName: 'Traoré' })];

      await openPageAndLoad(receivedUsers);

      const displayedPage = component['usersPage']();
      expect(displayedPage?.content.map((user) => user.lastName)).toEqual(['Koné', 'Traoré']);
    });

    it('has no page to display before the backend has answered', async () => {
      openPage();

      expect(component['usersPage']()).toBeUndefined();

      // Cleanup
      await answerUsers([]);
      await answerWallets([]);
    });

    it('starts with an empty search, the "ALL" role filter and the first page', async () => {
      await openPageAndLoad();

      expect(component['searchText']()).toBe('');
      expect(component['roleFilter']()).toBe('ALL');
      expect(component['pageIndex']()).toBe(0);
    });
  });

  // -------------------------------------------------------------------------
  describe('balance of a user', () => {
    it('returns the balance of the wallet owned by the user', async () => {
      await openPageAndLoad(
        [],
        [
          { userId: 1, balance: 12_000 },
          { userId: 2, balance: 500 },
        ],
      );

      expect(component['balanceOf'](1)).toBe(12_000);
      expect(component['balanceOf'](2)).toBe(500);
    });

    it('returns 0 (not null) for a wallet whose balance is empty', async () => {
      await openPageAndLoad([], [{ userId: 1, balance: 0 }]);

      expect(component['balanceOf'](1)).toBe(0);
    });

    it('returns null for a user who has no wallet', async () => {
      await openPageAndLoad([], [{ userId: 1, balance: 12_000 }]);

      expect(component['balanceOf'](999)).toBeNull();
    });

    it('returns null while the wallets are not loaded yet', async () => {
      openPage();

      expect(component['balanceOf'](1)).toBeNull();

      // Cleanup
      await answerUsers([]);
      await answerWallets([]);
    });
  });

  // -------------------------------------------------------------------------
  describe('role filter', () => {
    it('offers the filters "Tous", "Clients" and "Administrateurs" (ALL, USER, ADMIN)', async () => {
      await openPageAndLoad();

      const optionValues = component['roleFilterOptions'].map((option) => option.value);
      expect(optionValues).toEqual(['ALL', 'USER', 'ADMIN']);
    });

    it('asks the backend for administrators only when "ADMIN" is selected', async () => {
      await openPageAndLoad();

      component['changeRoleFilter']('ADMIN');
      settle();

      const filteredRequest = latestUsersRequest();
      expect(filteredRequest.request.params.get('role')).toBe('ADMIN');
      filteredRequest.flush(buildPage([]));
      await waitUntil(() => component['usersResource'].status() === 'resolved');
    });

    it('asks the backend for clients only when "USER" is selected', async () => {
      await openPageAndLoad();

      component['changeRoleFilter']('USER');
      settle();

      const filteredRequest = latestUsersRequest();
      expect(filteredRequest.request.params.get('role')).toBe('USER');
      filteredRequest.flush(buildPage([]));
      await waitUntil(() => component['usersResource'].status() === 'resolved');
    });

    it('sends no role parameter when going back to "ALL"', async () => {
      // Arrange: the "ADMIN" filter is applied first.
      await openPageAndLoad();
      component['changeRoleFilter']('ADMIN');
      settle();
      await answerUsers([]);

      // Act
      component['changeRoleFilter']('ALL');
      settle();

      // Assert
      const unfilteredRequest = latestUsersRequest();
      expect(unfilteredRequest.request.params.has('role')).toBe(false);
      unfilteredRequest.flush(buildPage([]));
      await waitUntil(() => component['usersResource'].status() === 'resolved');
    });

    it('goes back to the first page when the role filter changes', async () => {
      // Arrange: the admin is on the third page.
      await openPageAndLoad();
      component['pageIndex'].set(2);
      settle();
      await answerUsers([], 40);

      // Act
      component['changeRoleFilter']('USER');
      settle();

      // Assert
      expect(component['pageIndex']()).toBe(0);
      const filteredRequest = latestUsersRequest();
      expect(filteredRequest.request.params.get('page')).toBe('0');
      filteredRequest.flush(buildPage([]));
      await waitUntil(() => component['usersResource'].status() === 'resolved');
    });
  });

  // -------------------------------------------------------------------------
  describe('pagination', () => {
    it('requests the matching page from the backend when the page index changes', async () => {
      await openPageAndLoad([buildUser()], []);

      component['pageIndex'].set(2);
      settle();

      const thirdPageRequest = latestUsersRequest();
      expect(thirdPageRequest.request.params.get('page')).toBe('2');
      expect(thirdPageRequest.request.params.get('size')).toBe(String(EXPECTED_PAGE_SIZE));
      thirdPageRequest.flush(buildPage([buildUser()], 40));
      await waitUntil(() => component['usersResource'].status() === 'resolved');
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

      component['searchText'].set('koné');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS - 1);
      settle();

      expect(pendingUsersRequests()).toHaveLength(0);
    });

    it('calls the backend with the search term once the admin stops typing for 300 ms', async () => {
      await openPageAndLoad();

      component['searchText'].set('koné');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS);
      settle();

      const searchRequest = latestUsersRequest();
      expect(searchRequest.request.params.get('search')).toBe('koné');
      searchRequest.flush(buildPage([]));
      await waitUntil(() => component['usersResource'].status() === 'resolved');
    });

    it('sends only ONE request for a burst of keystrokes (only the last text counts)', async () => {
      await openPageAndLoad();

      // The admin types "a", "ab", then "abc" quickly (less than 300 ms between keys).
      component['searchText'].set('a');
      settle();
      vi.advanceTimersByTime(100);
      component['searchText'].set('ab');
      settle();
      vi.advanceTimersByTime(100);
      component['searchText'].set('abc');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS);
      settle();

      const sentRequests = pendingUsersRequests();
      expect(sentRequests).toHaveLength(1);
      expect(sentRequests[0].request.params.get('search')).toBe('abc');
      sentRequests[0].flush(buildPage([]));
      await waitUntil(() => component['usersResource'].status() === 'resolved');
    });

    it('removes leading and trailing spaces from the search term', async () => {
      await openPageAndLoad();

      component['searchText'].set('   awa   ');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS);
      settle();

      const searchRequest = latestUsersRequest();
      expect(searchRequest.request.params.get('search')).toBe('awa');
      searchRequest.flush(buildPage([]));
      await waitUntil(() => component['usersResource'].status() === 'resolved');
    });

    it('goes back to the first page when a new search is applied', async () => {
      // Arrange: the admin is on the fourth page.
      await openPageAndLoad();
      component['pageIndex'].set(3);
      settle();
      await answerUsers([], 80);

      // Act: the admin searches for something.
      component['searchText'].set('awa');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS);
      settle();

      // Assert
      expect(component['pageIndex']()).toBe(0);
      const searchRequest = latestUsersRequest();
      expect(searchRequest.request.params.get('page')).toBe('0');
      expect(searchRequest.request.params.get('search')).toBe('awa');
      searchRequest.flush(buildPage([]));
      await waitUntil(() => component['usersResource'].status() === 'resolved');
    });

    it('combines the search term and the role filter in the same request', async () => {
      await openPageAndLoad();

      component['changeRoleFilter']('ADMIN');
      settle();
      await answerUsers([]);
      component['searchText'].set('awa');
      settle();
      vi.advanceTimersByTime(SEARCH_DEBOUNCE_MS);
      settle();

      const combinedRequest = latestUsersRequest();
      expect(combinedRequest.request.params.get('search')).toBe('awa');
      expect(combinedRequest.request.params.get('role')).toBe('ADMIN');
      combinedRequest.flush(buildPage([]));
      await waitUntil(() => component['usersResource'].status() === 'resolved');
    });
  });

  // -------------------------------------------------------------------------
  describe('asking to delete a user', () => {
    it('has no user pending deletion at the start, and an empty dialog title', async () => {
      await openPageAndLoad();

      expect(component['userPendingDeletion']()).toBeNull();
      expect(component['deletionTitle']()).toBe('');
    });

    it('remembers the user to delete and builds the dialog title from their name', async () => {
      await openPageAndLoad();
      const userToDelete = asUserListItem(buildUser({ firstName: 'Awa', lastName: 'Koné' }));

      component['askDeletion'](userToDelete);

      expect(component['userPendingDeletion']()).toBe(userToDelete);
      expect(component['deletionTitle']()).toBe('Supprimer Koné Awa ?');
    });

    it('clears the error of a previous failed deletion', async () => {
      // Arrange: a previous deletion failed.
      await openPageAndLoad();
      component['deletionError'].set('La suppression de l’utilisateur a échoué.');

      // Act
      component['askDeletion'](asUserListItem(buildUser()));

      // Assert
      expect(component['deletionError']()).toBeNull();
    });
  });

  // -------------------------------------------------------------------------
  describe('confirming the deletion of a user', () => {
    it('does nothing when no user is pending deletion', async () => {
      await openPageAndLoad();

      await component['confirmDeletion']();

      expect(deleteUser).not.toHaveBeenCalled();
      expect(pendingUsersRequests()).toHaveLength(0);
    });

    it('deletes the chosen user through the user service', async () => {
      await openPageAndLoad();
      const userToDelete = asUserListItem(buildUser({ id: 77 }));
      component['askDeletion'](userToDelete);

      await component['confirmDeletion']();
      settle();

      expect(deleteUser).toHaveBeenCalledTimes(1);
      expect(deleteUser).toHaveBeenCalledWith(77);

      // Cleanup: the list is reloaded after a deletion.
      await answerUsers([]);
    });

    it('on success: reloads the list, closes the dialog and shows no error', async () => {
      await openPageAndLoad([buildUser({ id: 77 })]);
      component['askDeletion'](asUserListItem(buildUser({ id: 77 })));

      await component['confirmDeletion']();
      settle();

      // The users list is requested again, so the deleted user disappears from the screen.
      await answerUsers([]);
      expect(component['usersPage']()?.content).toEqual([]);
      expect(component['userPendingDeletion']()).toBeNull();
      expect(component['deletionError']()).toBeNull();
      expect(component['isDeleting']()).toBe(false);
    });

    it('is "deleting" while the backend has not answered, then stops', async () => {
      // Arrange: the backend answer is held back until we decide to release it.
      const backendAnswer = new Subject<void>();
      deleteUser.mockReturnValue(backendAnswer.asObservable());
      await openPageAndLoad();
      component['askDeletion'](asUserListItem(buildUser({ id: 77 })));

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
      await answerUsers([]);
    });

    it('on failure: shows an error, closes the dialog and does NOT reload the list', async () => {
      // Arrange: the backend refuses the deletion.
      deleteUser.mockReturnValue(throwError(() => new Error('Backend is down')));
      await openPageAndLoad();
      component['askDeletion'](asUserListItem(buildUser({ id: 77 })));

      // Act
      await component['confirmDeletion']();
      settle();

      // Assert
      expect(component['deletionError']()).toEqual(expect.any(String));
      expect(component['deletionError']()).not.toBe('');
      expect(component['userPendingDeletion']()).toBeNull();
      expect(component['isDeleting']()).toBe(false);
      expect(pendingUsersRequests()).toHaveLength(0);
    });
  });

  // -------------------------------------------------------------------------
  describe('display helpers', () => {
    it('formats phone numbers with the shared international phone formatter', async () => {
      await openPageAndLoad();

      expect(component['formatPhone']).toBe(formatInternationalPhone);
    });
  });
});
