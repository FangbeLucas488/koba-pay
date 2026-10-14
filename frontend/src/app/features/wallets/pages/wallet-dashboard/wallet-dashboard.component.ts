import { AsyncPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { EMPTY, Observable, catchError, finalize, map, switchMap } from 'rxjs';
import { WalletApiService } from '../../../../core/api/wallet-api.service';
import {
  UserProfile,
  Wallet,
  WalletTransaction,
} from '../../../../core/models/wallet.models';
import { WalletDashboardViewModel } from '../../models/wallet-dashboard.view-model';

/** Charge le profil, le solde et l’historique puis pilote les opérations du portefeuille. */
@Component({
  selector: 'kp-wallet-dashboard',
  standalone: true,
  imports: [AsyncPipe, DatePipe, DecimalPipe, ReactiveFormsModule, RouterLink],
  templateUrl: './wallet-dashboard.component.html',
})
export class WalletDashboardComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly builder = inject(FormBuilder);
  private readonly api = inject(WalletApiService);

  vm$?: Observable<WalletDashboardViewModel>;
  private userId = '';
  busy = false;
  loading = true;
  balanceVisible = true;
  error = '';
  readonly depositForm = this.operationForm();
  readonly withdrawForm = this.operationForm();

  /** Lit l’identifiant de route et lance le chargement de l’espace utilisateur. */
  ngOnInit(): void {
    this.userId = this.route.snapshot.paramMap.get('userId') || '';
    if (!this.userId) {
      this.error = 'Le profil utilisateur demandé est introuvable.';
      this.loading = false;
      return;
    }
    this.loadDashboard();
  }

  /** Construit un formulaire de mouvement limité aux montants XOF entiers positifs. */
  private operationForm() {
    return this.builder.nonNullable.group({
      amount: [0, [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]],
      description: ['', [Validators.maxLength(240)]],
    });
  }

  /** Assemble les ressources du tableau de bord dans un modèle destiné à la page. */
  private loadDashboard(): void {
    this.loading = true;
    this.vm$ = this.api.getUser(this.userId).pipe(
      switchMap((user: UserProfile) =>
        this.api.getWallet(this.userId).pipe(
          switchMap((wallet: Wallet) =>
            this.api.getTransactions(wallet.id).pipe(
              map((transactions: WalletTransaction[]) => ({ user, wallet, transactions })),
            ),
          ),
        ),
      ),
      catchError((failure) => {
        this.error =
          failure.error?.detail || 'Le tableau de bord du portefeuille n’a pas pu être chargé.';
        return EMPTY;
      }),
      finalize(() => (this.loading = false)),
    );
  }

  /** Masque ou révèle le solde affiché à l’écran. */
  toggleBalanceVisibility(): void {
    this.balanceVisible = !this.balanceVisible;
  }

  /** Exécute un dépôt ou un retrait puis actualise le solde et l’historique. */
  submit(kind: 'deposit' | 'withdraw'): void {
    if (this.busy || !this.userId) {
      return;
    }

    const form = kind === 'deposit' ? this.depositForm : this.withdrawForm;
    if (form.invalid) {
      return;
    }

    this.busy = true;
    this.error = '';
    const request = form.getRawValue();
    const operation = this.api.getWallet(this.userId).pipe(
      switchMap((wallet) =>
        kind === 'deposit'
          ? this.api.deposit(wallet.id, request)
          : this.api.withdraw(wallet.id, request),
      ),
    );

    operation.subscribe({
      next: () => {
        form.reset({ amount: 0, description: '' });
        this.busy = false;
        this.loadDashboard();
      },
      error: (failure) => {
        this.error = failure.error?.detail || 'L’opération n’a pas pu être effectuée.';
        this.busy = false;
      },
    });
  }
}
