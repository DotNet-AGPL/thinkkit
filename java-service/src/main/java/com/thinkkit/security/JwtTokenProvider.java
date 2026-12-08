package com.thinkkit.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT Token 提供者
 *
 * <p>负责 JWT Token 的生成、解析和验证。</p>
 *
 * <p>Token Claims：</p>
 * <ul>
 *   <li>userId - 用户ID</li>
 *   <li>username - 用户名</li>
 *   <li>tokenId - Token标识（用于黑名单，可选）</li>
 * </ul>
 **/
@Slf4j
@Component
public class JwtTokenProvider {

    private static final String CLAIM_USER_ID = "userId";
    private static final String CLAIM_USERNAME = "username";
    private static final String CLAIM_TOKEN_ID = "tokenId";

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    private SecretKey signingKey;
    private JwtParser jwtParser;

    @PostConstruct
    public void init() {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.jwtParser = Jwts.parser().verifyWith(signingKey).build();
    }

    /**
     * 生成 JWT Token
     *
     * @param username 用户名
     * @param userId   用户ID
     * @return JWT Token
     */
    public String generateToken(String username, Long userId) {
        return generateToken(username, userId, null);
    }

    /**
     * 生成 JWT Token（包含 tokenId）
     *
     * @param username 用户名
     * @param userId   用户ID
     * @param tokenId  Token标识（用于黑名单，可为 null）
     * @return JWT Token
     */
    public String generateToken(String username, Long userId, String tokenId) {
        var now = new Date();
        var expiryDate = new Date(now.getTime() + expiration);

        var builder = Jwts.builder()
                .claim(CLAIM_USER_ID, userId)
                .claim(CLAIM_USERNAME, username)
                .subject(username)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(signingKey);

        if (tokenId != null && !tokenId.isEmpty()) {
            builder.claim(CLAIM_TOKEN_ID, tokenId);
        }

        return builder.compact();
    }

    /**
     * 从 Token 获取用户名
     */
    public String getUsernameFromToken(String token) {
        return parseClaims(token).getSubject();
    }

    /**
     * 从 Token 获取用户ID
     */
    public Long getUserIdFromToken(String token) {
        return parseClaims(token).get(CLAIM_USER_ID, Long.class);
    }

    /**
     * 从 Token 获取 tokenId
     *
     * @return tokenId，Token 中无此 claim 时返回 null
     */
    public String getTokenIdFromToken(String token) {
        return parseClaims(token).get(CLAIM_TOKEN_ID, String.class);
    }

    /**
     * 验证 Token 有效性
     */
    public boolean validateToken(String token) {
        try {
            jwtParser.parseSignedClaims(token);
            return true;
        } catch (JwtException e) {
            log.warn("JWT 验证失败: {} - {}", e.getClass().getSimpleName(), e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("JWT 参数非法: {}", e.getMessage());
        }
        return false;
    }

    /**
     * 解析 Token 获取 Claims
     */
    private Claims parseClaims(String token) {
        return jwtParser.parseSignedClaims(token).getPayload();
    }
}
