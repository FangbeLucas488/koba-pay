package ci.architectesjuniors.koba_pay.user.service;

import ci.architectesjuniors.koba_pay.user.dto.UserUpdateRequest;
import ci.architectesjuniors.koba_pay.user.entity.Role;
import org.springframework.data.domain.Pageable;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.user.dto.UserRequest;
import ci.architectesjuniors.koba_pay.user.dto.UserResponse;

/** User business logic. */
public interface UserService {

    /**
     * Creates a user AND their wallet (balance 0, XOF currency) within the same transaction.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.DuplicateResourceException phone number or email already in use
     */
    UserResponse create(UserRequest request);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown user */
    UserResponse getById(Long id);

    PageResponse<UserResponse> findAll(String search, Role role, Pageable pageable);

    /**
     * Replaces a user's information.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown user
     * @throws ci.architectesjuniors.koba_pay.common.exception.DuplicateResourceException phone number or email used by another user
     */
    UserResponse update(Long id, UserUpdateRequest request, Long actingUserId);

    /**
     * Deletes a user and their wallet only if the balance is zero
     * and no transaction exists.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown user
     * @throws ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException non-zero balance or existing transaction history
     */
    void delete(Long id, Long actingUserId);

}