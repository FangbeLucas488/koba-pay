package ci.architectesjuniors.koba_pay.user.mapper;

import org.springframework.stereotype.Component;

import ci.architectesjuniors.koba_pay.user.dto.UserResponse;
import ci.architectesjuniors.koba_pay.user.entity.UserEntity;

@Component
public class UserMapper {

    public UserResponse toResponse(UserEntity u) {
        Long walletId = u.getWallet() != null ? u.getWallet().getId() : null;
        return new UserResponse(u.getId(), u.getLastName(), u.getFirstName(), u.getPhoneNumber(), u.getEmail(),
                u.getRole().name(),
                u.getCreatedAt(), walletId);
    }
}
