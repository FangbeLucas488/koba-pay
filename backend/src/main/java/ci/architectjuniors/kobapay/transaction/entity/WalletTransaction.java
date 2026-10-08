// Persists one successful balance mutation with before-and-after audit values.
package ci.architectjuniors.kobapay.transaction.entity;

// Associates every ledger record with its wallet.
import ci.architectjuniors.kobapay.wallet.entity.Wallet;
// Maps immutable transaction columns and database types.
import jakarta.persistence.Column;
// Generates UUID identifiers for ledger records.
import jakarta.persistence.GeneratedValue;
// Selects UUID generation for transaction resources.
import jakarta.persistence.GenerationType;
// Marks this class as a persistent ledger entity.
import jakarta.persistence.Entity;
// Maps the owning wallet relationship.
import jakarta.persistence.FetchType;
// Stores the wallet foreign key on each ledger row.
import jakarta.persistence.JoinColumn;
// Stores one wallet reference for each transaction.
import jakarta.persistence.ManyToOne;
// Assigns transaction creation time before insert.
import jakarta.persistence.PrePersist;
// Stores enum names rather than ordinal values for readability.
import jakarta.persistence.EnumType;
// Maps the transaction type as a string enum.
import jakarta.persistence.Enumerated;
// Marks the transaction identifier as a primary key.
import jakarta.persistence.Id;
// Defines the ledger table and unique reference rule.
import jakarta.persistence.Table;
// Names the reference uniqueness constraint.
import jakarta.persistence.UniqueConstraint;
// Represents money exactly as decimal XOF values.
import java.math.BigDecimal;
// Stores when the successful operation occurred.
import java.time.Instant;
// Identifies wallet transactions with UUIDs.
import java.util.UUID;

/** Represents a successful, auditable deposit or withdrawal. */
@Entity
@Table(name = "wallet_transactions", uniqueConstraints = @UniqueConstraint(name = "uk_wallet_transactions_reference", columnNames = "reference"))
public class WalletTransaction {
    // Identifies this immutable ledger record.
    @Id
    // Lets Hibernate generate the UUID on insert.
    @GeneratedValue(strategy = GenerationType.UUID)
    // Prevents identifier edits after record creation.
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;
    // Links this successful operation to its wallet.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    // Stores a required wallet foreign key in the ledger row.
    @JoinColumn(name = "wallet_id", nullable = false, updatable = false)
    private Wallet wallet;
    // Stores the operation kind as an explicit stable string.
    @Enumerated(EnumType.STRING)
    // Prevents the operation type from changing after insert.
    @Column(name = "type", nullable = false, length = 16, updatable = false)
    private WalletTransactionType type;
    // Stores the positive requested amount without floating-point conversion.
    @Column(name = "amount", nullable = false, precision = 19, scale = 0, updatable = false)
    private BigDecimal amount;
    // Captures the balance immediately before the successful operation.
    @Column(name = "balance_before", nullable = false, precision = 19, scale = 0, updatable = false)
    private BigDecimal balanceBefore;
    // Captures the balance immediately after the successful operation.
    @Column(name = "balance_after", nullable = false, precision = 19, scale = 0, updatable = false)
    private BigDecimal balanceAfter;
    // Records optional caller context without changing ledger semantics.
    @Column(name = "description", length = 240, updatable = false)
    private String description;
    // Stores a public reference generated independently from the row UUID.
    @Column(name = "reference", nullable = false, length = 40, updatable = false)
    private String reference;
    // Stores transaction time in a zone-independent representation.
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Provides the protected no-argument constructor required by JPA. */
    protected WalletTransaction() {
        // Lets Hibernate load immutable ledger records from persistence.
    }

    /** Creates a successful ledger event from the locked balance calculation. */
    public WalletTransaction(Wallet wallet, WalletTransactionType type, BigDecimal amount, BigDecimal balanceBefore, BigDecimal balanceAfter, String description, String reference) {
        // Associates the event with the wallet that was locked and updated.
        this.wallet = wallet;
        // Stores whether the event credited or debited the wallet.
        this.type = type;
        // Stores the validated whole-unit transaction amount.
        this.amount = amount;
        // Stores the locked pre-mutation balance for audit.
        this.balanceBefore = balanceBefore;
        // Stores the computed post-mutation balance for audit.
        this.balanceAfter = balanceAfter;
        // Stores optional caller context without converting blank text to a value.
        this.description = description;
        // Stores the unique generated reference returned to the client.
        this.reference = reference;
    }

    /** Assigns a server timestamp immediately before insert when absent. */
    @PrePersist
    private void assignCreatedAt() {
        // Keeps ledger timestamps server-generated and independent of local timezone.
        if (createdAt == null) {
            // Captures the current absolute time before persistence.
            createdAt = Instant.now();
        }
    }

    /** Returns this record's generated resource identifier. */
    public UUID getId() { return id; }
    /** Returns the related wallet for service-side DTO mapping. */
    public Wallet getWallet() { return wallet; }
    /** Returns the successful operation type. */
    public WalletTransactionType getType() { return type; }
    /** Returns the whole-unit amount applied to the wallet. */
    public BigDecimal getAmount() { return amount; }
    /** Returns the balance recorded before the operation. */
    public BigDecimal getBalanceBefore() { return balanceBefore; }
    /** Returns the balance recorded after the operation. */
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    /** Returns the optional user-supplied description. */
    public String getDescription() { return description; }
    /** Returns the unique external transaction reference. */
    public String getReference() { return reference; }
    /** Returns the server-generated operation timestamp. */
    public Instant getCreatedAt() { return createdAt; }
}
