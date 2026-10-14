package ci.architectjuniors.kobapay.user.dto;

import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Profil public renvoyé par les routes utilisateur, sans données de persistance interne. */
@Getter
@AllArgsConstructor
public class UserResponse {

    private final UUID id;
    private final String firstName;
    private final String lastName;
    private final String phoneNumber;
    private final String email;
    private final Instant registrationDate;
}
