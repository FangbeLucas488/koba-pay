// Defines the only successful operation types that can enter the wallet ledger.
package ci.architectjuniors.kobapay.transaction.entity;

/** Distinguishes credits from debits in immutable wallet history. */
public enum WalletTransactionType {
    // Adds the requested positive amount to the wallet balance.
    DEPOSIT,
    // Removes the requested positive amount from the wallet balance.
    WITHDRAWAL
}
