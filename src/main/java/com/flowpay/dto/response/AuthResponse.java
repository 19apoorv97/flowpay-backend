package com.flowpay.dto.response;

import com.flowpay.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class AuthResponse {
    private UUID userId;
    private String email;
    private String accessToken;
    private String refreshToken;
    private Role role;
}
