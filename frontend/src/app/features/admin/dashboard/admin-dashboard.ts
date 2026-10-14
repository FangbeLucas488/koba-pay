import { httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AuthService } from '@/core/auth/auth.service';
import { API_ENDPOINTS } from '@/core/config/api-endpoints';
import { DashboardOverview } from '@/core/models/dashboard.model';
import { groupThousands } from '@/core/utils/number-format';
import { readResourceValue } from '@/core/utils/resource.util';
import {
  TRANSACTION_TYPE_LABELS,
  TRANSACTION_TYPE_TONES,
} from '@/shared/display/transaction-display';
import { SignedAmountPipe } from '@/shared/pipes/signed-amount.pipe';
import { TransactionReferencePipe } from '@/shared/pipes/transaction-reference.pipe';
import { Avatar } from '@/shared/ui/avatar/avatar';
import { Badge } from '@/shared/ui/badge/badge';
import { PageHeader } from '@/shared/ui/page-header/page-header';
import { StatusMessage } from '@/shared/ui/status-message/status-message';

interface KpiCard {
  label: string;
  value: string;
  unit: string;
  route: string;
}

interface ChartDay {
  label: string;
  depositHeight: number;
  withdrawalHeight: number;
}

const WEEKDAY_LABELS = ['Dim', 'Lun', 'Mar', 'Mer', 'Jeu', 'Ven', 'Sam'] as const;
/** Height in pixels of the tallest bar (chart area is 200px high). */
const CHART_MAX_BAR_HEIGHT = 180;
const ONE_MILLION = 1_000_000;

@Component({
  selector: 'app-admin-dashboard',
  imports: [
    DatePipe,
    RouterLink,
    Avatar,
    Badge,
    PageHeader,
    StatusMessage,
    SignedAmountPipe,
    TransactionReferencePipe,
  ],
  templateUrl: './admin-dashboard.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'flex flex-col gap-8' },
})
export class AdminDashboard {
  private readonly authService = inject(AuthService);

  protected readonly overviewResource = httpResource<DashboardOverview>(() => ({
    url: API_ENDPOINTS.admin.dashboard,
  }));
  protected readonly overview = computed(() => readResourceValue(this.overviewResource));

  protected readonly adminFullName = computed(() => {
    const user = this.authService.currentUser();
    return user ? `${user.firstName} ${user.lastName}` : 'Admin';
  });

  protected readonly kpiCards = computed<KpiCard[]>(() => {
    const overview = this.overview();
    if (!overview) return [];
    const balanceInMillions = (overview.totalBalance / ONE_MILLION).toLocaleString('fr-FR', {
      minimumFractionDigits: 1,
      maximumFractionDigits: 1,
    });
    return [
      {
        label: 'Utilisateurs',
        value: groupThousands(overview.totalUsers),
        unit: '',
        route: '/admin/users',
      },
      {
        label: 'Portefeuilles',
        value: groupThousands(overview.totalWallets),
        unit: '',
        route: '/admin/wallets',
      },
      { label: 'Solde cumulé', value: balanceInMillions, unit: 'M FCFA', route: '/admin/wallets' },
      {
        label: 'Transactions',
        value: groupThousands(overview.totalTransactions),
        unit: '',
        route: '/admin/transactions',
      },
    ];
  });

  /** Bars are scaled so that the tallest value reaches `CHART_MAX_BAR_HEIGHT`. */
  protected readonly chartDays = computed<ChartDay[]>(() => {
    const activity = this.overview()?.weeklyActivity ?? [];
    const highestValue = Math.max(
      1,
      ...activity.flatMap((day) => [day.depositTotal, day.withdrawalTotal]),
    );
    const toHeight = (value: number) => Math.round((value / highestValue) * CHART_MAX_BAR_HEIGHT);
    return activity.map((day) => ({
      label: WEEKDAY_LABELS[new Date(day.date).getDay()],
      depositHeight: toHeight(day.depositTotal),
      withdrawalHeight: toHeight(day.withdrawalTotal),
    }));
  });

  protected readonly typeLabels = TRANSACTION_TYPE_LABELS;
  protected readonly typeTones = TRANSACTION_TYPE_TONES;
}
