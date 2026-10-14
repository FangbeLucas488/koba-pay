package ci.architectjuniors.kobapay.user.controller;

import ci.architectjuniors.kobapay.user.dto.CreatedUserResponse;
import ci.architectjuniors.kobapay.user.dto.CreateUserRequest;
import ci.architectjuniors.kobapay.user.dto.UserResponse;
import ci.architectjuniors.kobapay.user.service.UserService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Adaptateur HTTP des routes d’inscription et de consultation des profils utilisateur. */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Profils", description = "Création et consultation des profils utilisateur.")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    /** Valide la requête, crée le profil avec son portefeuille et renvoie l’adresse de la ressource. */
    @PostMapping
    @Operation(summary = "Créer un profil", description = "Crée le profil et son portefeuille XOF à solde nul dans une transaction atomique.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Profil et portefeuille créés."),
            @ApiResponse(responseCode = "400", description = "Les coordonnées sont absentes ou invalides.", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Un profil existe déjà avec ce numéro.", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<CreatedUserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        CreatedUserResponse created = userService.create(request);
        URI location = URI.create("/api/v1/users/" + created.getUserId());
        return ResponseEntity.created(location).body(created);
    }

    /** Renvoie le profil public associé à l’identifiant placé dans l’URL. */
    @GetMapping("/{userId}")
    @Operation(summary = "Consulter un profil", description = "Renvoie les champs publics du profil associé à cet identifiant.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profil trouvé."),
            @ApiResponse(responseCode = "404", description = "Aucun profil ne correspond à cet identifiant.", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public UserResponse get(@Parameter(description = "Identifiant UUID du profil.") @PathVariable UUID userId) {
        return userService.get(userId);
    }
}
