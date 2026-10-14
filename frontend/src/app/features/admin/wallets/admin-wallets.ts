import { httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  signal,
  untracked,
} from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { debounceTime, distinctUntilChanged, firstValueFrom } from 'rxjs';

import { API_ENDPOINTS } from '@/core/config/api-endpoints';
import { Wallet, WalletPage } from '@/core/models/wallet.model';
import { WalletService } from '@/core/services/wallet.service';
import { extractErrorMessage } from '@/core/utils/http-error.util';
import { readResourceValue } from '@/core/utils/resource.util';
import { FcfaPipe } from '@/shared/pipes/fcfa.pipe';
import { Avatar } from '@/shared/ui/avatar/avatar';
import { ConfirmDialog } from '@/shared/ui/confirm-dialog/confirm-dialog';
import { Icon } from '@/shared/ui/icon/icon';
import { PageHeader } from '@/shared/ui/page-header/page-header';
import { Pagination } from '@/shared/ui/pagination/pagination';
import { SearchField } from '@/shared/ui/search-field/search-field';
import { StatusMessage } from '@/shared/ui/status-message/status-message';

const PAGE_SIZE = 8;
const SEARCH_DEBOUNCE_MS = 300;
const ONE_MILLION = 1_000_000;

@Component({
  selector: 'app-admin-wallets',
  imports: [
    DatePipe,
    RouterLink,
    Avatar,
    ConfirmDialog,
    Icon,
    PageHeader,
    Pagination,
    SearchField,
    StatusMessage,
    FcfaPipe,
  ],
  templateUrl: './admin-wallets.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'flex flex-col gap-7' },
})
export class AdminWallets {
  private readonly walletService = inject(WalletService);

  protected readonly searchText = signal('');
  protected readonly pageIndex = signal(0);

  private readonly debouncedSearchText = toSignal(
    toObservable(this.searchText).pipe(debounceTime(SEARCH_DEBOUNCE_MS), distinctUntilChanged()),
    { initialValue: '' },
  );

  protected readonly walletsResource = httpResource<WalletPage>(() => {
    const params: Record<string, string | number> = {
      page: this.pageIndex(),
      size: PAGE_SIZE,
      sort: 'createdAt,desc',
    };
    const searchTerm = this.debouncedSearchText().trim();
    if (searchTerm) params['search'] = searchTerm;
    return { url: API_ENDPOINTS.wallets.collection, params };
  });
  protected readonly walletsPage = computed(() => readResourceValue(this.walletsResource));

  protected readonly subtitle = computed(() => {
    const page = this.walletsPage();
    if (!page) return '';
    const cumulatedBalance = (page.totalBalance / ONE_MILLION).toLocaleString('fr-FR', {
      minimumFractionDigits: 1,
      maximumFractionDigits: 1,
    });
    return `${page.totalElements.toLocaleString('fr-FR')} portefeuilles, ${cumulatedBalance} M FCFA de solde cumulé.`;
  });

  protected readonly walletPendingDeletion = signal<Wallet | null>(null);
  protected readonly deletionTitle = computed(() => {
    const wallet = this.walletPendingDeletion();
    return wallet ? `Supprimer le portefeuille ${wallet.number} ?` : '';
  });
  protected readonly isDeleting = signal(false);
  protected readonly deletionError = signal<string | null>(null);

  constructor() {
    // A new search always restarts from the first page.
    effect(() => {
      this.debouncedSearchText();
      untracked(() => this.pageIndex.set(0));
    });
  }

  protected askDeletion(wallet: Wallet): void {
    this.deletionError.set(null);
    this.walletPendingDeletion.set(wallet);
  }

  protected async confirmDeletion(): Promise<void> {
    const wallet = this.walletPendingDeletion();
    if (!wallet) return;
    this.isDeleting.set(true);
    try {
      await firstValueFrom(this.walletService.delete(wallet.id));
      this.walletsResource.reload();
    } catch (error) {
      this.deletionError.set(
        extractErrorMessage(error, 'La suppression du portefeuille a échoué.'),
      );
    } finally {
      this.isDeleting.set(false);
      this.walletPendingDeletion.set(null);
    }
  }
}
