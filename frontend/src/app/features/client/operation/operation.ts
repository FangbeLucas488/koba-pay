import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { form, FormField, required, submit, validate } from '@angular/forms/signals';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';

import { CLIENT_QUICK_AMOUNTS, TRANSACTION_FEES } from '@/core/constants/transaction-fees';
import { MOBILE_MONEY_OPERATORS } from '@/core/constants/mobile-money-operators';
import { TransactionType } from '@/core/models/transaction.model';
import { ClientWalletStore } from '@/core/services/client-wallet.store';
import { WalletService } from '@/core/services/wallet.service';
import { extractErrorMessage } from '@/core/utils/http-error.util';
import {
  IVORIAN_PHONE_PATTERN,
  toInternationalPhone,
  toLocalPhoneDigits,
} from '@/core/utils/phone.util';
import { FcfaPipe } from '@/shared/pipes/fcfa.pipe';
import { AmountField } from '@/shared/ui/amount-field/amount-field';
import { FieldError } from '@/shared/ui/field-error/field-error';
import { Icon } from '@/shared/ui/icon/icon';
import { PageHeader } from '@/shared/ui/page-header/page-header';
import { QuickAmounts } from '@/shared/ui/quick-amounts/quick-amounts';
import { SegmentedControl, SegmentedOption } from '@/shared/ui/segmented-control/segmented-control';
import { StatusMessage } from '@/shared/ui/status-message/status-message';

interface OperationFormModel {
  amount: string;
  operatorCode: string;
  phone: string;
}

type OperationMode = 'deposit' | 'withdrawal';

/** Texts that change depending on whether the client deposits or withdraws. */
interface OperationCopy {
  title: string;
  subtitle: string;
  operatorLabel: string;
  phoneLabel: string;
  submitLabel: string;
  totalLabel: string;
  note: string;
}

const OPERATION_COPY: Record<OperationMode, OperationCopy> = {
  deposit: {
    title: 'Déposer de l’argent',
    subtitle: 'Alimentez votre portefeuille depuis votre compte Mobile Money.',
    operatorLabel: 'Déposer depuis',
    phoneLabel: 'Numéro à débiter',
    submitLabel: 'Confirmer le dépôt',
    totalLabel: 'Montant crédité',
    note: 'Vous validerez le paiement sur votre téléphone. Le solde est mis à jour dès la confirmation de l’opérateur.',
  },
  withdrawal: {
    title: 'Retirer de l’argent',
    subtitle: 'Envoyez des fonds de votre portefeuille vers votre compte Mobile Money.',
    operatorLabel: 'Retirer vers',
    phoneLabel: 'Numéro à créditer',
    submitLabel: 'Confirmer le retrait',
    totalLabel: 'Total débité',
    note: 'Les retraits sont traités sous quelques minutes. Au-delà d’un certain montant, une validation peut être demandée.',
  },
};

const MODE_OPTIONS: readonly SegmentedOption<OperationMode>[] = [
  { value: 'deposit', label: 'Dépôt' },
  { value: 'withdrawal', label: 'Retrait' },
];

@Component({
  selector: 'app-operation',
  imports: [
    FormField,
    PageHeader,
    SegmentedControl,
    AmountField,
    QuickAmounts,
    FieldError,
    StatusMessage,
    Icon,
    FcfaPipe,
  ],
  templateUrl: './operation.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'flex flex-col gap-8' },
})
export class Operation {
  private readonly router = inject(Router);
  private readonly walletService = inject(WalletService);
  protected readonly walletStore = inject(ClientWalletStore);

  /** Bound from the `?mode=` query parameter (see `withComponentInputBinding`). */
  readonly mode = input<string | undefined>();

  protected readonly operationMode = computed<OperationMode>(() =>
    this.mode() === 'withdrawal' ? 'withdrawal' : 'deposit',
  );
  protected readonly transactionType = computed<TransactionType>(() =>
    this.operationMode() === 'withdrawal' ? 'WITHDRAWAL' : 'DEPOSIT',
  );
  protected readonly copy = computed(() => OPERATION_COPY[this.operationMode()]);

  private readonly operationModel = signal<OperationFormModel>({
    amount: '',
    operatorCode: MOBILE_MONEY_OPERATORS[0].code,
    phone: '',
  });

  protected readonly operationForm = form(this.operationModel, (path) => {
    validate(path.amount, ({ value }) => {
      if (!value()) return { kind: 'required', message: 'Saisissez un montant.' };
      if (Number(value()) <= 0)
        return { kind: 'min', message: 'Le montant doit être supérieur à 0.' };
      const hasInsufficientFunds =
        this.transactionType() === 'WITHDRAWAL' &&
        this.debitedTotal() > (this.walletStore.wallet()?.balance ?? 0);
      return hasInsufficientFunds
        ? { kind: 'insufficientFunds', message: 'Solde insuffisant pour ce retrait.' }
        : null;
    });
    required(path.operatorCode, { message: 'Choisissez un opérateur.' });
    required(path.phone, { message: 'Saisissez un numéro de téléphone.' });
    validate(path.phone, ({ value }) =>
      !value() || IVORIAN_PHONE_PATTERN.test(toLocalPhoneDigits(value()))
        ? null
        : { kind: 'phone', message: 'Numéro invalide : 10 chiffres commençant par 01, 05 ou 07.' },
    );
  });

  protected readonly amountValue = computed(() => Number(this.operationModel().amount) || 0);
  protected readonly feeAmount = computed(() => TRANSACTION_FEES[this.transactionType()]);
  /** Deposit: amount credited. Withdrawal: amount + fees debited. */
  protected readonly debitedTotal = computed(() =>
    this.transactionType() === 'WITHDRAWAL'
      ? this.amountValue() + this.feeAmount()
      : this.amountValue(),
  );
  protected readonly balanceAfterOperation = computed(() => {
    const currentBalance = this.walletStore.wallet()?.balance ?? 0;
    return this.transactionType() === 'WITHDRAWAL'
      ? currentBalance - this.debitedTotal()
      : currentBalance + this.amountValue() - this.feeAmount();
  });

  protected readonly modeOptions = MODE_OPTIONS;
  protected readonly quickAmounts = CLIENT_QUICK_AMOUNTS;
  protected readonly operators = MOBILE_MONEY_OPERATORS;
  protected readonly submissionError = signal<string | null>(null);
  protected readonly isSubmitting = signal(false);

  protected changeMode(newMode: OperationMode): void {
    void this.router.navigate([], {
      queryParams: { mode: newMode },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  protected selectQuickAmount(amount: number): void {
    this.operationForm.amount().value.set(String(amount));
  }

  protected onSubmit(event: Event): void {
    event.preventDefault();
    void submit(this.operationForm, async () => {
      const wallet = this.walletStore.wallet();
      if (!wallet) return;
      this.submissionError.set(null);
      this.isSubmitting.set(true);
      const { amount, operatorCode, phone } = this.operationModel();
      try {
        await firstValueFrom(
          this.walletService.operate(wallet.id, this.transactionType(), {
            amount: Number(amount),
            operatorCode,
            phone: toInternationalPhone(phone),
          }),
        );
        this.walletStore.reload();
        await this.router.navigate(['/wallet']);
      } catch (error) {
        this.submissionError.set(extractErrorMessage(error, "L'opération a échoué. Réessayez."));
      } finally {
        this.isSubmitting.set(false);
      }
    });
  }
}
