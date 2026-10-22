package ci.architectesjuniors.koba_pay.user.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import ci.architectesjuniors.koba_pay.common.mapper.MapStructConfig;
import ci.architectesjuniors.koba_pay.user.dto.UserResponse;
import ci.architectesjuniors.koba_pay.user.entity.UserEntity;

@Mapper(config = MapStructConfig.class)
public interface UserMapper {

    /**
     * The role enum becomes its name; the wallet id is null when the user has no
     * wallet. The password hash is never exposed.
     */
    @Mapping(target = "walletId", source = "wallet.id")
    UserResponse toResponse(UserEntity user);
}
