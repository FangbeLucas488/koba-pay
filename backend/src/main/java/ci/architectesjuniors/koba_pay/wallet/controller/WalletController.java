package ci.architectesjuniors.koba_pay.wallet.controller;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.common.exception.ApiError;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletBalanceResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletOperationRequest;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletResponse;
import ci.architectesjuniors.koba_pay.wallet.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
@Tag(name = "Wallets", description = "Wallets, balances, deposits, and withdrawals")
public class WalletController {

        private final WalletService walletService;

        @Operation(summary = "List wallets", description = "Paginated list of wallets.")
        @ApiResponse(responseCode = "200", description = "Page of wallets")
        @PreAuthorize("hasRole('ADMIN')")
        @GetMapping
        public PageResponse<WalletResponse> findAll(
                @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
                return walletService.findAll(pageable);
        }

        @Operation(summary = "Retrieve a wallet")
        @ApiResponses({
                @ApiResponse(responseCode = "200", description = "Wallet found", content = @Content(schema = @Schema(implementation = WalletResponse.class))),
                @ApiResponse(responseCode = "404", description = "Wallet not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
        })
        @PreAuthorize("hasRole('ADMIN') or @walletSecurity.isOwner(#id, authentication)")
        @GetMapping("/{id}")
        public WalletResponse getById(@PathVariable Long id) {
                return walletService.getById(id);
        }

        @Operation(summary = "Retrieve a user's wallet")
        @ApiResponses({
                @ApiResponse(responseCode = "200", description = "Wallet found", content = @Content(schema = @Schema(implementation = WalletResponse.class))),
                @ApiResponse(responseCode = "404", description = "No wallet found for this user", content = @Content(schema = @Schema(implementation = ApiError.class)))
        })
        @PreAuthorize("hasRole('ADMIN') or #userId == principal.id()")
        @GetMapping("/by-user/{userId}")
        public WalletResponse getByUserId(@PathVariable Long userId) {
                return walletService.getByUserId(userId);
        }

        @Operation(summary = "Retrieve a wallet's balance")
        @ApiResponses({
                @ApiResponse(responseCode = "200", description = "Current balance", content = @Content(schema = @Schema(implementation = WalletBalanceResponse.class))),
                @ApiResponse(responseCode = "404", description = "Wallet not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
        })
        @PreAuthorize("hasRole('ADMIN') or @walletSecurity.isOwner(#id, authentication)")
        @GetMapping("/{id}/balance")
        public WalletBalanceResponse getBalance(@PathVariable Long id) {
                return walletService.getBalance(id);
        }

        @Operation(summary = "Wallet transaction history", description = "Paginated list, from most recent to oldest.")
        @ApiResponses({
                @ApiResponse(responseCode = "200", description = "Page of transactions"),
                @ApiResponse(responseCode = "404", description = "Wallet not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
        })
        @PreAuthorize("hasRole('ADMIN') or @walletSecurity.isOwner(#id, authentication)")
        @GetMapping("/{id}/transactions")
        public PageResponse<TransactionResponse> getTransactions(@PathVariable Long id,
                                                                 @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
                return walletService.getTransactions(id, pageable);
        }

        @Operation(summary = "Deposit money (credit)")
        @ApiResponses({
                @ApiResponse(responseCode = "201", description = "Deposit recorded", content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
                @ApiResponse(responseCode = "400", description = "Invalid amount", content = @Content(schema = @Schema(implementation = ApiError.class))),
                @ApiResponse(responseCode = "404", description = "Wallet not found", content = @Content(schema = @Schema(implementation = ApiError.class))),
                @ApiResponse(responseCode = "409", description = "Concurrent balance modification", content = @Content(schema = @Schema(implementation = ApiError.class)))
        })
        @PreAuthorize("@walletSecurity.isOwner(#id, authentication)")
        @PostMapping("/{id}/deposit")
        public ResponseEntity<TransactionResponse> deposit(@PathVariable Long id,
                                                           @Valid @RequestBody WalletOperationRequest request) {
                return ResponseEntity.status(HttpStatus.CREATED).body(walletService.deposit(id, request));
        }

        @Operation(summary = "Withdraw money (debit)")
        @ApiResponses({
                @ApiResponse(responseCode = "201", description = "Withdrawal recorded", content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
                @ApiResponse(responseCode = "400", description = "Invalid amount", content = @Content(schema = @Schema(implementation = ApiError.class))),
                @ApiResponse(responseCode = "404", description = "Wallet not found", content = @Content(schema = @Schema(implementation = ApiError.class))),
                @ApiResponse(responseCode = "409", description = "Concurrent balance modification", content = @Content(schema = @Schema(implementation = ApiError.class))),
                @ApiResponse(responseCode = "422", description = "Insufficient balance", content = @Content(schema = @Schema(implementation = ApiError.class)))
        })
        @PreAuthorize("@walletSecurity.isOwner(#id, authentication)")
        @PostMapping("/{id}/withdraw")
        public ResponseEntity<TransactionResponse> withdraw(@PathVariable Long id,
                                                            @Valid @RequestBody WalletOperationRequest request) {
                return ResponseEntity.status(HttpStatus.CREATED).body(walletService.withdraw(id, request));
        }
}