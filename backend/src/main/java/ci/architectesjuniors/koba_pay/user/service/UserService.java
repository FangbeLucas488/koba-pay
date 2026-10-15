package ci.architectesjuniors.koba_pay.user.service;

import ci.architectesjuniors.koba_pay.user.dto.UserUpdateRequest;
import ci.architectesjuniors.koba_pay.user.entity.Role;
import org.springframework.data.domain.Pageable;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.user.dto.UserRequest;
import ci.architectesjuniors.koba_pay.user.dto.UserResponse;

/** Logique métier des utilisateurs. */
public interface UserService {

    /**
     * Crée un utilisateur ET son portefeuille (solde 0, devise XOF) dans la même transaction.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.DuplicateResourceException téléphone ou email déjà utilisé
     */
    UserResponse create(UserRequest request);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException utilisateur inconnu */
    UserResponse getById(Long id);

    PageResponse<UserResponse> findAll(String search, Role role, Pageable pageable);

    /**
     * Remplace les informations d'un utilisateur.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException  utilisateur inconnu
     * @throws ci.architectesjuniors.koba_pay.common.exception.DuplicateResourceException téléphone ou email pris par un autre utilisateur
     */
    UserResponse update(Long id, UserUpdateRequest request, Long actingUserId);

    /**
     * Supprime un utilisateur et son portefeuille, uniquement si le solde est nul
     * et qu'aucune transaction n'existe.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException utilisateur inconnu
     * @throws ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException     solde non nul ou historique existant
     */
    void delete(Long id, Long actingUserId);

}
