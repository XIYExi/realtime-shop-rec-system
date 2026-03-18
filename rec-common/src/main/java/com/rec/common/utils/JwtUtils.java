package com.rec.common.utils;

import com.rec.common.exception.ServiceException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类
 */
@Slf4j
public class JwtUtils {

    /** 默认密钥（生产环境请通过配置覆盖） */
    private static final String DEFAULT_SECRET = "rec-system-jwt-secret-key-must-be-at-least-32-bytes";

    /** Token 有效期：24小时（毫秒） */
    private static final long EXPIRATION = 24 * 60 * 60 * 1000L;

    /** Token 前缀 */
    public static final String TOKEN_PREFIX = "Bearer ";

    /** Token 请求头 */
    public static final String HEADER_AUTH = "Authorization";

    /** userId claim key */
    public static final String CLAIM_USER_ID = "userId";

    /** username claim key */
    public static final String CLAIM_USERNAME = "username";

    private JwtUtils() {}

    /**
     * 生成 SecretKey
     */
    private static SecretKey getSecretKey(String secret) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        // 确保长度 >= 32 bytes
        if (keyBytes.length < 32) {
            byte[] paddedKey = new byte[32];
            System.arraycopy(keyBytes, 0, paddedKey, 0, keyBytes.length);
            keyBytes = paddedKey;
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 生成 Token
     *
     * @param userId   用户ID
     * @param username 用户名
     * @return JWT Token（不含 Bearer 前缀）
     */
    public static String generateToken(Long userId, String username) {
        return generateToken(userId, username, DEFAULT_SECRET, EXPIRATION);
    }

    /**
     * 生成 Token（自定义密钥和有效期）
     *
     * @param userId     用户ID
     * @param username   用户名
     * @param secret     密钥
     * @param expiration 有效期（毫秒）
     * @return JWT Token
     */
    public static String generateToken(Long userId, String username, String secret, long expiration) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_USER_ID, userId);
        claims.put(CLAIM_USERNAME, username);

        return Jwts.builder()
                .claims(claims)
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSecretKey(secret))
                .compact();
    }

    /**
     * 解析 Token，返回 Claims
     *
     * @param token  JWT Token（不含 Bearer 前缀）
     * @param secret 密钥
     * @return Claims
     */
    public static Claims parseToken(String token, String secret) {
        try {
            return Jwts.parser()
                    .verifyWith(getSecretKey(secret))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException e) {
            log.warn("JWT 解析失败: {}", e.getMessage());
            throw new ServiceException(401, "Token 无效或已过期");
        }
    }

    /**
     * 解析 Token（使用默认密钥）
     */
    public static Claims parseToken(String token) {
        return parseToken(token, DEFAULT_SECRET);
    }

    /**
     * 从 Token 中获取 userId
     */
    public static Long getUserId(String token) {
        Claims claims = parseToken(token);
        Object userId = claims.get(CLAIM_USER_ID);
        if (userId == null) {
            throw new ServiceException(401, "Token 中不包含 userId");
        }
        return Long.parseLong(userId.toString());
    }

    /**
     * 从 Token 中获取 username
     */
    public static String getUsername(String token) {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }

    /**
     * 验证 Token 是否有效（不抛异常，返回 boolean）
     */
    public static boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 从请求头中提取 Token（去掉 Bearer 前缀）
     */
    public static String extractToken(String authHeader) {
        if (authHeader != null && authHeader.startsWith(TOKEN_PREFIX)) {
            return authHeader.substring(TOKEN_PREFIX.length());
        }
        return authHeader;
    }
}
