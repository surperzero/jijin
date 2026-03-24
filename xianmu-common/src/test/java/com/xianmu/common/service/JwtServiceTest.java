package com.xianmu.common.service;

import com.xianmu.common.config.JwtProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService createService(long accessExpireMs, long refreshExpireMs) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("unit-test-secret-key-that-is-long-enough-123456");
        properties.setAccessExpireMs(accessExpireMs);
        properties.setRefreshExpireMs(refreshExpireMs);
        return new JwtService(properties);
    }

    @Test
    void shouldGenerateAndParseAccessToken() {
        JwtService jwtService = createService(60_000L, 120_000L);

        String token = jwtService.generateAccessToken(42L, "alice", 1);
        Claims claims = jwtService.parseToken(token);

        assertEquals("42", claims.getSubject());
        assertEquals("alice", claims.get("username", String.class));
        assertEquals(1, claims.get("role", Integer.class));
        assertFalse(jwtService.isExpired(token));
        assertEquals(42L, jwtService.getUserId(token));
    }

    @Test
    void shouldDefaultMissingRoleToZero() {
        JwtService jwtService = createService(60_000L, 120_000L);

        String token = jwtService.generateAccessToken(7L, "bob", null);

        assertEquals(0, jwtService.parseToken(token).get("role", Integer.class));
    }

    @Test
    void shouldGenerateRefreshTokenWithoutCustomClaims() {
        JwtService jwtService = createService(60_000L, 120_000L);

        String token = jwtService.generateRefreshToken(99L);
        Claims claims = jwtService.parseToken(token);

        assertEquals("99", claims.getSubject());
        assertNull(claims.get("username"));
        assertNull(claims.get("role"));
    }

    @Test
    void shouldTreatInvalidTokenAsExpired() {
        JwtService jwtService = createService(60_000L, 120_000L);

        assertTrue(jwtService.isExpired("invalid-token"));
        assertThrows(Exception.class, () -> jwtService.parseToken("invalid-token"));
    }
}
