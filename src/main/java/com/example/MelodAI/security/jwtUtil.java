package com.example.MelodAI.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;

@Component
public class jwtUtil {

    private static final String CLAIM_TYPE = "type";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_REFRESH = "refresh";

    @Value("${accessTokenExpirationMs}")
    private long accessTokenExpirationMs;

    @Value("${refreshTokenExpirationMs}")
    private long refreshTokenExpirationMs;

    @Value("${security_key}")
    private String securityKey;

    private SecretKey signingKey;

    @PostConstruct
    void init() {
        byte[] keyBytes = securityKey.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("security_key must be at least 32 bytes long");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(String username) {
        return buildToken(username, TYPE_ACCESS, accessTokenExpirationMs);
    }

    public String generateRefreshToken(String username) {
        return buildToken(username, TYPE_REFRESH, refreshTokenExpirationMs);
    }

    /** Returns the username only if the token is valid, unexpired, and is an ACCESS token. */
    public Optional<String> usernameFromAccessToken(String token) {
        return usernameIfType(token, TYPE_ACCESS);
    }

    /** Returns the username only if the token is valid, unexpired, and is a REFRESH token. */
    public Optional<String> usernameFromRefreshToken(String token) {
        return usernameIfType(token, TYPE_REFRESH);
    }

    private String buildToken(String username, String type, long ttlMs) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())      // unique per token
                .subject(username)
                .claim(CLAIM_TYPE, type)
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttlMs))
                .signWith(signingKey)
                .compact();
    }

    private Optional<String> usernameIfType(String token, String expectedType) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)          // checks signature and expiry
                    .getPayload();

            if (!expectedType.equals(claims.get(CLAIM_TYPE, String.class))) {
                return Optional.empty();               // wrong kind of token
            }
            return Optional.ofNullable(claims.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();                   // invalid, expired, or malformed
        }
    }
}