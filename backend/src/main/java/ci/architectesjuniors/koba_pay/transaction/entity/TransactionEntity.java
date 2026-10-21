package ci.architectesjuniors.koba_pay.transaction.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_transactions_wallet_created", columnList = "wallet_id, created_at DESC"),
        @Index(name = "idx_transactions_transfer_reference", columnList = "transfer_reference")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private UUID reference = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private WalletEntity wallet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status = TransactionStatus.SUCCESS;

    @Column(nullable = false, precision = 19, scale = 0)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 19, scale = 0)
    private BigDecimal balanceAfter;

    @Column(length = 255)
    private String description;

    /** Set on both legs of a transfer once it has been reversed. Null otherwise. */
    @Column(name = "reversed_at")
    private Instant reversedAt;

    /** Set only on the legs created by a reversal: reference of the transfer they cancel. */
    @Column(name = "reversal_of_transfer_reference")
    private UUID reversalOfTransferReference;

    /**
     * Wallet on the other side of a transfer. Null for a regular deposit or
     * withdrawal.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counterparty_wallet_id")
    private WalletEntity counterpartyWallet;

    /**
     * Shared by the two legs of a transfer. Null for a regular deposit or
     * withdrawal.
     */
    @Column(name = "transfer_reference")
    private UUID transferReference;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }
}
