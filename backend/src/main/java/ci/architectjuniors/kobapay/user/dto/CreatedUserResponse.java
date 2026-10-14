package ci.architectjuniors.kobapay.user.dto;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Identifiants renvoyés après la création atomique du profil et de son portefeuille. */
@Getter
@AllArgsConstructor
public class CreatedUserResponse {

    private final UUID userId;
    private final UUID walletId;
}
