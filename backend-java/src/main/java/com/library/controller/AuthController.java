package com.library.controller;

import com.library.dto.auth.*;
import com.library.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        TokenResponse response = authService.login(request.getUsername(), request.getPassword());
        if (response == null) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(response);
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public ResponseEntity<TokenResponse> register(@Valid @RequestBody RegisterRequest request) {
        try {
            TokenResponse response = authService.register(
                request.getUsername(),
                request.getPassword(),
                request.getRole()
            );
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 忘记密码/重置密码
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        try {
            authService.resetPassword(request.getUsername(), request.getNewPassword());
            return ResponseEntity.ok(new MessageResponse("Password reset successful"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(new MessageResponse(e.getMessage()));
        }
    }

    /**
     * 获取所有用户（管理端）
     */
    @GetMapping("/users")
    public ResponseEntity<java.util.List<UserProfile>> getAllUsers() {
        return ResponseEntity.ok(authService.getAllUsers());
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/me")
    public ResponseEntity<UserProfile> getCurrentUser(@RequestHeader("Authorization") String authorization) {
        if (authorization == null || !authorization.toLowerCase().startsWith("bearer ")) {
            return ResponseEntity.status(401).build();
        }

        String token = authorization.substring(7);
        try {
            UserProfile profile = authService.getUserFromToken(token);
            return ResponseEntity.ok(profile);
        } catch (Exception e) {
            return ResponseEntity.status(401).build();
        }
    }
}
