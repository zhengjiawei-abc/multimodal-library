package com.library.dto.auth;

import lombok.Data;

@Data
public class TokenResponse {
    private String accessToken;
    private Long userId;
    private String username;
    private String role;
}
