package ci.architectjuniors.kobapay.transaction.entity;

import ci.architectjuniors.kobapay.wallet.entity.Wallet;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Écriture immuable du journal, créée par le service après le calcul du solde. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "wallet_transactions", uniqueConstraints = @UniqueConstraint(name = "uk_wallet_transactions_reference", columnNames = "reference"))
public class WalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false, updatable = false)
    private Wallet wallet;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 16, updatable = false)
    private WalletTransactionType type;

    @Column(name = "amount", nullable = false, precision = 19, scale = 0, updatable = false)
    private BigDecimal amount;

    @Column(name = "balance_before", nullable = false, precision = 19, scale = 0, updatable = false)
    private BigDecimal balanceBefore;

    @Column(name = "balance_after", nullable = false, precision = 19, scale = 0, updatable = false)
    private BigDecimal balanceAfter;

    @Column(name = "description", length = 240, updatable = false)
    private String description;

    @Column(name = "reference", nullable = false, length = 40, updatable = false)
    private String reference;

    @Setter
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Crée une écriture complète avec les soldes avant et après l’opération. */
    public WalletTransaction(Wallet wallet, WalletTransactionType type, BigDecimal amount, BigDecimal balanceBefore, BigDecimal balanceAfter, String description, String reference) {
        this.wallet = wallet;
        this.type = type;
        this.amount = amount;
        this.balanceBefore = balanceBefore;
        this.balanceAfter = balanceAfter;
        this.description = description;
        this.reference = reference;
    }
}
