package com.library.dto.auth;

import lombok.Data;

@Data
public class UserProfile {
    private Long id;
    private String username;
    private String role;
}
