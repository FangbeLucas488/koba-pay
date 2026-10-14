package ci.architectjuniors.kobapay.wallet.controller;

import ci.architectjuniors.kobapay.wallet.dto.MoneyRequest;
import ci.architectjuniors.kobapay.wallet.dto.WalletBalanceResponse;
import ci.architectjuniors.kobapay.wallet.dto.WalletResponse;
import ci.architectjuniors.kobapay.wallet.service.WalletService;
import ci.architectjuniors.kobapay.transaction.dto.WalletTransactionResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Adaptateur HTTP pour les consultations, dépôts, retraits et historiques de portefeuilles. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Portefeuilles", description = "Consultation du solde, dépôts, retraits et historique XOF.")
@RequiredArgsConstructor
public class WalletController {
    private final WalletService walletService;

    /** Consulte le portefeuille provisionné lors de l’inscription d’un utilisateur. */
    @GetMapping("/users/{userId}/wallet")
    @Operation(summary = "Consulter le portefeuille d’un profil", description = "Renvoie le portefeuille unique créé lors de l’inscription.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Portefeuille trouvé."),
            @ApiResponse(responseCode = "404", description = "Le profil ou son portefeuille est introuvable.", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public WalletResponse getByUser(@Parameter(description = "Identifiant UUID du profil.") @PathVariable UUID userId) {
        return walletService.getByUserId(userId);
    }

    /** Consulte un portefeuille par son identifiant. */
    @GetMapping("/wallets/{walletId}")
    @Operation(summary = "Consulter un portefeuille", description = "Renvoie son propriétaire, sa devise et son solde courant.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Portefeuille trouvé."),
            @ApiResponse(responseCode = "404", description = "Portefeuille introuvable.", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public WalletResponse get(@Parameter(description = "Identifiant UUID du portefeuille.") @PathVariable UUID walletId) {
        return walletService.getById(walletId);
    }

    /** Consulte le solde courant sans charger l’historique des opérations. */
    @GetMapping("/wallets/{walletId}/balance")
    @Operation(summary = "Consulter le solde", description = "Renvoie le solde XOF courant sans charger le journal des opérations.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Solde trouvé."),
            @ApiResponse(responseCode = "404", description = "Portefeuille introuvable.", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public WalletBalanceResponse getBalance(@Parameter(description = "Identifiant UUID du portefeuille.") @PathVariable UUID walletId) {
        return walletService.getBalance(walletId);
    }

    /** Crée un dépôt simulé et renvoie l’écriture comptable produite. */
    @PostMapping("/wallets/{walletId}/deposit")
    @Operation(summary = "Déposer des XOF", description = "Crédite le portefeuille et journalise le mouvement dans la même transaction.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Dépôt enregistré."),
            @ApiResponse(responseCode = "400", description = "Le montant ou le libellé est invalide.", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Portefeuille introuvable.", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Le solde maximal autorisé serait dépassé.", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<WalletTransactionResponse> deposit(@PathVariable UUID walletId, @Valid @RequestBody MoneyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(walletService.deposit(walletId, request));
    }

    /** Crée un retrait simulé après validation du solde disponible. */
    @PostMapping("/wallets/{walletId}/withdraw")
    @Operation(summary = "Retirer des XOF", description = "Vérifie le solde, débite le portefeuille et journalise le mouvement atomiquement.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Retrait enregistré."),
            @ApiResponse(responseCode = "400", description = "Le montant ou le libellé est invalide.", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Portefeuille introuvable.", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Le solde est insuffisant.", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<WalletTransactionResponse> withdraw(@PathVariable UUID walletId, @Valid @RequestBody MoneyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(walletService.withdraw(walletId, request));
    }

    /** Consulte les opérations réussies du portefeuille dans l’ordre décroissant de date. */
    @GetMapping("/wallets/{walletId}/transactions")
    @Operation(summary = "Consulter l’historique", description = "Renvoie les mouvements réussis du plus récent au plus ancien.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historique du portefeuille."),
            @ApiResponse(responseCode = "404", description = "Portefeuille introuvable.", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<WalletTransactionResponse> history(@Parameter(description = "Identifiant UUID du portefeuille.") @PathVariable UUID walletId) {
        return walletService.history(walletId);
    }
}
