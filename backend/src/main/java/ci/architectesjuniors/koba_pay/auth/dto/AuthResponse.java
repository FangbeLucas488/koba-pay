package ci.architectesjuniors.koba_pay.auth.dto;

import ci.architectesjuniors.koba_pay.user.dto.UserResponse;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {
}