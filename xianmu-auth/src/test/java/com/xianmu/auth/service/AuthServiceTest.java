package com.xianmu.auth.service;

import com.xianmu.auth.dto.LoginRequest;
import com.xianmu.auth.feign.UserFeignClient;
import com.xianmu.common.constant.RedisConstant;
import com.xianmu.common.dto.UserDTO;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import com.xianmu.common.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserFeignClient userFeignClient;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        authService = new AuthService(userFeignClient, redisTemplate, passwordEncoder, jwtService);
    }

    @Test
    void shouldLoginAndPersistAccessAndRefreshTokens() {
        LoginRequest request = new LoginRequest();
        request.setUsername("alice");
        request.setPassword("plain-password");

        UserDTO user = new UserDTO();
        user.setId(1L);
        user.setUsername("alice");
        user.setNickname("Alice");
        user.setRole(1);
        user.setStatus(1);

        when(valueOperations.get(RedisConstant.AUTH_LOGIN_FAIL + "alice")).thenReturn(null);
        when(userFeignClient.getUserByUsername("alice")).thenReturn(R.ok(user));
        when(userFeignClient.getPasswordHash(1L)).thenReturn(R.ok("encoded-password"));
        when(passwordEncoder.matches("plain-password", "encoded-password")).thenReturn(true);
        when(jwtService.generateAccessToken(1L, "alice", 1)).thenReturn("access-token");
        when(jwtService.generateRefreshToken(1L)).thenReturn("refresh-token");

        R<Map<String, String>> result = authService.login(request);

        assertEquals(200, result.getCode());
        assertEquals("access-token", result.getData().get("accessToken"));
        assertEquals("refresh-token", result.getData().get("refreshToken"));
        assertEquals("1", result.getData().get("userId"));
        verify(valueOperations).set(RedisConstant.AUTH_TOKEN + 1L, "access-token", 24, TimeUnit.HOURS);
        verify(valueOperations).set(RedisConstant.AUTH_REFRESH + 1L, "refresh-token", 7, TimeUnit.DAYS);
        verify(redisTemplate).delete(RedisConstant.AUTH_LOGIN_FAIL + "alice");
    }

    @Test
    void shouldIncrementFailCountWhenUserDoesNotExist() {
        LoginRequest request = new LoginRequest();
        request.setUsername("missing");
        request.setPassword("plain-password");

        when(valueOperations.get(RedisConstant.AUTH_LOGIN_FAIL + "missing")).thenReturn(null);
        when(userFeignClient.getUserByUsername("missing")).thenReturn(R.fail("not found"));

        assertThrows(BusinessException.class, () -> authService.login(request));

        verify(valueOperations).increment(RedisConstant.AUTH_LOGIN_FAIL + "missing");
        verify(redisTemplate).expire(RedisConstant.AUTH_LOGIN_FAIL + "missing", 30, TimeUnit.MINUTES);
    }

    @Test
    void shouldRejectRefreshTokenWhenRedisValueDoesNotMatch() {
        when(jwtService.isExpired("refresh-token")).thenReturn(false);
        when(jwtService.getUserId("refresh-token")).thenReturn(7L);
        when(valueOperations.get(RedisConstant.AUTH_REFRESH + 7L)).thenReturn("another-token");

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.refresh("refresh-token")
        );

        assertEquals(401, exception.getCode());
        verify(userFeignClient, never()).getUserById(any());
    }

    @Test
    void shouldRotateTokensOnRefresh() {
        UserDTO user = new UserDTO();
        user.setId(9L);
        user.setUsername("bob");
        user.setRole(0);

        when(jwtService.isExpired("refresh-token")).thenReturn(false);
        when(jwtService.getUserId("refresh-token")).thenReturn(9L);
        when(valueOperations.get(RedisConstant.AUTH_REFRESH + 9L)).thenReturn("refresh-token");
        when(userFeignClient.getUserById(9L)).thenReturn(R.ok(user));
        when(jwtService.generateAccessToken(9L, "bob", 0)).thenReturn("new-access");
        when(jwtService.generateRefreshToken(9L)).thenReturn("new-refresh");

        R<Map<String, String>> result = authService.refresh("refresh-token");

        assertEquals(200, result.getCode());
        assertEquals("new-access", result.getData().get("accessToken"));
        assertEquals("new-refresh", result.getData().get("refreshToken"));
        verify(valueOperations).set(RedisConstant.AUTH_TOKEN + 9L, "new-access", 24, TimeUnit.HOURS);
        verify(valueOperations).set(RedisConstant.AUTH_REFRESH + 9L, "new-refresh", 7, TimeUnit.DAYS);
        assertTrue(result.getData().containsKey("accessToken"));
    }
}
