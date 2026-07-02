package com.library.service;

import com.library.dto.auth.TokenResponse;
import com.library.dto.auth.UserProfile;
import com.library.model.User;
import com.library.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

/**
 * 认证服务
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Value("${jwt.secret:change-me-in-production-please-use-a-long-secret-key}")
    private String jwtSecret;

    @Value("${jwt.expiration:28800000}") // 8 hours in milliseconds
    private Long jwtExpiration;

    /**
     * 生成JWT Token
     */
    private String generateToken(User user) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));

        return Jwts.builder()
                .setSubject(String.valueOf(user.getId()))
                .claim("username", user.getUsername())
                .claim("role", user.getRole())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 从Token获取用户信息
     */
    public UserProfile getUserFromToken(String token) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));

        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        UserProfile profile = new UserProfile();
        profile.setId(Long.parseLong(claims.getSubject()));
        profile.setUsername(claims.get("username", String.class));
        profile.setRole(claims.get("role", String.class));

        return profile;
    }

    /**
     * 用户登录
     */
    public TokenResponse login(String username, String password) {
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) {
            return null;
        }

        User user = userOpt.get();
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            return null;
        }

        String token = generateToken(user);

        TokenResponse response = new TokenResponse();
        response.setAccessToken(token);
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setRole(user.getRole());

        return response;
    }

    /**
     * 用户注册
     */
    @Transactional
    public TokenResponse register(String username, String password, String role) {
        // 检查用户名是否已存在
        if (userRepository.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username already exists");
        }

        // 验证角色
        if (role == null || (!role.equals("reader") && !role.equals("admin"))) {
            role = "reader";
        }

        // 创建新用户
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);

        user = userRepository.save(user);

        String token = generateToken(user);

        TokenResponse response = new TokenResponse();
        response.setAccessToken(token);
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setRole(user.getRole());

        return response;
    }

    /**
     * 获取所有用户（管理端）
     */
    public java.util.List<UserProfile> getAllUsers() {
        return userRepository.findAll().stream()
                .map(u -> {
                    UserProfile p = new UserProfile();
                    p.setId(u.getId());
                    p.setUsername(u.getUsername());
                    p.setRole(u.getRole());
                    return p;
                })
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 重置密码
     */
    @Transactional
    public void resetPassword(String username, String newPassword) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}
