package ci.architectesjuniors.koba_pay.user.dto;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Profil d'un utilisateur")
public record UserResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Kouassi") String lastName,
        @Schema(example = "Yoann") String firstName,
        @Schema(example = "+2250712345678") String phoneNumber,
        @Schema(example = "yoann@mail.ci") String email,
        @Schema(example = "USER")String role,
        @Schema(description = "Date d'inscription") Instant createdAt,
        @Schema(description = "Identifiant du portefeuille associé", example = "1") Long walletId) {
}
