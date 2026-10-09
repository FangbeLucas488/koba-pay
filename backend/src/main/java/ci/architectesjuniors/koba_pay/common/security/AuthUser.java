package ci.architectesjuniors.koba_pay.common.security;

import ci.architectesjuniors.koba_pay.user.entity.Role;

public record AuthUser(Long id, Role role) {
}