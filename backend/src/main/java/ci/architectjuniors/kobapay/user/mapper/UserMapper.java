package ci.architectjuniors.kobapay.user.mapper;

import ci.architectjuniors.kobapay.user.dto.CreateUserRequest;
import ci.architectjuniors.kobapay.user.dto.UserResponse;
import ci.architectjuniors.kobapay.user.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/** Génère les conversions entre l’entité utilisateur et les contrats HTTP du module. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {

    /** Nettoie les champs textuels et utilise le téléphone déjà normalisé par le service. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "registrationDate", ignore = true)
    @Mapping(target = "firstName", expression = "java(request.getFirstName().trim())")
    @Mapping(target = "lastName", expression = "java(request.getLastName().trim())")
    @Mapping(target = "phoneNumber", source = "canonicalPhoneNumber")
    @Mapping(target = "email", expression = "java(request.getEmail().trim())")
    User toEntity(CreateUserRequest request, String canonicalPhoneNumber);

    /** Produit la représentation publique du profil sans exposer l’entité JPA. */
    UserResponse toResponse(User user);
}
