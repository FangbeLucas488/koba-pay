package ci.architectesjuniors.koba_pay.transaction.controller;

import java.net.URI;
import java.util.UUID;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.common.exception.ApiError;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionUpdateRequest;
import ci.architectesjuniors.koba_pay.transaction.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Historique et gestion des transactions")
public class TransactionController {

    private final TransactionService transactionService;

    @Operation(summary = "Créer une transaction",
            description = "Enregistre un dépôt ou un retrait et met à jour le solde du portefeuille.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Transaction créée",
                    content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Portefeuille introuvable",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Modification concurrente du solde",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "422", description = "Solde insuffisant pour un retrait",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody TransactionCreateRequest request) {
        TransactionResponse created = transactionService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Lister les transactions", description = "Liste paginée de toutes les transactions (plus récentes d'abord).")
    @ApiResponse(responseCode = "200", description = "Page de transactions")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public PageResponse<TransactionResponse> findAll(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return transactionService.findAll(pageable);
    }

    @Operation(summary = "Consulter une transaction par identifiant")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transaction trouvée",
                    content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
            @ApiResponse(responseCode = "404", description = "Transaction introuvable",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PreAuthorize("hasRole('ADMIN') or @transactionSecurity.isOwner(#id, authentication)")
    @GetMapping("/{id}")
    public TransactionResponse getById(@PathVariable Long id) {
        return transactionService.getById(id);
    }

    @Operation(summary = "Consulter une transaction par référence publique (UUID)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transaction trouvée",
                    content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
            @ApiResponse(responseCode = "400", description = "UUID invalide",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Référence introuvable",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PreAuthorize("hasRole('ADMIN') or @transactionSecurity.isOwnerByReference(#reference, authentication)")
    @GetMapping("/reference/{reference}")
    public TransactionResponse getByReference(@PathVariable UUID reference) {
        return transactionService.getByReference(reference);
    }

    @Operation(summary = "Modifier le libellé d'une transaction",
            description = "Seul le libellé est modifiable ; montant, type et solde sont immuables.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Libellé mis à jour",
                    content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Transaction introuvable",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PreAuthorize("hasRole('ADMIN') or @transactionSecurity.isOwner(#id, authentication)")
    @PatchMapping("/{id}")
    public TransactionResponse updateDescription(@PathVariable Long id,
            @Valid @RequestBody TransactionUpdateRequest request) {
        return transactionService.updateDescription(id, request);
    }

    @Operation(summary = "Supprimer une transaction non aboutie",
            description = "Autorisé uniquement pour les statuts PENDING et FAILED.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Transaction supprimée"),
            @ApiResponse(responseCode = "404", description = "Transaction introuvable",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Transaction SUCCESS : suppression interdite",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        transactionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
