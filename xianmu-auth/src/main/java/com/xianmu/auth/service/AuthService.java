package com.xianmu.auth.service;

import com.xianmu.auth.dto.LoginRequest;
import com.xianmu.auth.dto.RegisterRequest;
import com.xianmu.auth.feign.UserFeignClient;
import com.xianmu.common.constant.RedisConstant;
import com.xianmu.common.dto.UserDTO;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import com.xianmu.common.service.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String REGISTER_SUCCESS = "Registration successful";
    private static final String TOO_MANY_LOGIN_FAILURES =
            "Too many failed login attempts. Please try again in 30 minutes.";
    private static final String INVALID_CREDENTIALS = "Invalid username or password";
    private static final String ACCOUNT_DISABLED = "Account is disabled";
    private static final String REFRESH_TOKEN_EXPIRED =
            "Refresh token has expired. Please log in again.";
    private static final String INVALID_REFRESH_TOKEN = "Invalid refresh token";
    private static final String USER_NOT_FOUND = "User not found";
    private static final String LOGOUT_SUCCESS = "Logout successful";
    private static final String SMS_CODE_SENT = "Verification code sent";

    private final UserFeignClient userFeignClient;
    private final RedisTemplate<String, Object> redisTemplate;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public R<?> register(RegisterRequest request) {
        request.setPassword(passwordEncoder.encode(request.getPassword()));

        R<UserDTO> result = userFeignClient.createUser(request);
        if (result.getCode() != 200) {
            return R.fail(result.getMsg());
        }
        return R.ok(REGISTER_SUCCESS);
    }

    public R<Map<String, String>> login(LoginRequest request) {
        String failKey = RedisConstant.AUTH_LOGIN_FAIL + request.getUsername();
        Integer failCount = (Integer) redisTemplate.opsForValue().get(failKey);
        if (failCount != null && failCount >= 5) {
            throw new BusinessException(TOO_MANY_LOGIN_FAILURES);
        }

        R<UserDTO> result = userFeignClient.getUserByUsername(request.getUsername());
        if (result.getCode() != 200 || result.getData() == null) {
            incrementFailCount(failKey);
            throw new BusinessException(INVALID_CREDENTIALS);
        }

        UserDTO user = result.getData();
        R<String> pwdResult = userFeignClient.getPasswordHash(user.getId());
        if (pwdResult.getCode() != 200 || !passwordEncoder.matches(request.getPassword(), pwdResult.getData())) {
            incrementFailCount(failKey);
            throw new BusinessException(INVALID_CREDENTIALS);
        }

        if (user.getStatus() != 1) {
            throw new BusinessException(ACCOUNT_DISABLED);
        }

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String refreshToken = jwtService.generateRefreshToken(user.getId());

        redisTemplate.opsForValue().set(RedisConstant.AUTH_TOKEN + user.getId(), accessToken, 24, TimeUnit.HOURS);
        redisTemplate.opsForValue().set(RedisConstant.AUTH_REFRESH + user.getId(), refreshToken, 7, TimeUnit.DAYS);

        redisTemplate.delete(failKey);

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", accessToken);
        tokens.put("refreshToken", refreshToken);
        tokens.put("userId", String.valueOf(user.getId()));
        tokens.put("username", user.getUsername());
        tokens.put("nickname", user.getNickname());
        tokens.put("role", String.valueOf(user.getRole() != null ? user.getRole() : 0));
        return R.ok(tokens);
    }

    public R<Map<String, String>> refresh(String refreshToken) {
        if (jwtService.isExpired(refreshToken)) {
            throw new BusinessException(401, REFRESH_TOKEN_EXPIRED);
        }
        Long userId = jwtService.getUserId(refreshToken);

        String storedToken = (String) redisTemplate.opsForValue().get(RedisConstant.AUTH_REFRESH + userId);
        if (storedToken == null || !storedToken.equals(refreshToken)) {
            throw new BusinessException(401, INVALID_REFRESH_TOKEN);
        }

        R<UserDTO> result = userFeignClient.getUserById(userId);
        if (result.getCode() != 200 || result.getData() == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }

        UserDTO user = result.getData();
        String newAccessToken = jwtService.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String newRefreshToken = jwtService.generateRefreshToken(user.getId());

        redisTemplate.opsForValue().set(RedisConstant.AUTH_TOKEN + userId, newAccessToken, 24, TimeUnit.HOURS);
        redisTemplate.opsForValue().set(RedisConstant.AUTH_REFRESH + userId, newRefreshToken, 7, TimeUnit.DAYS);

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", newAccessToken);
        tokens.put("refreshToken", newRefreshToken);
        return R.ok(tokens);
    }

    public R<?> logout(Long userId) {
        redisTemplate.delete(RedisConstant.AUTH_TOKEN + userId);
        redisTemplate.delete(RedisConstant.AUTH_REFRESH + userId);
        return R.ok(LOGOUT_SUCCESS);
    }

    public R<?> sendSmsCode(String phone) {
        String code = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
        redisTemplate.opsForValue().set(RedisConstant.AUTH_CODE + phone, code, 5, TimeUnit.MINUTES);
        log.info("Generated SMS verification code for {}: {}", phone, code);
        return R.ok(SMS_CODE_SENT);
    }

    private void incrementFailCount(String failKey) {
        redisTemplate.opsForValue().increment(failKey);
        redisTemplate.expire(failKey, 30, TimeUnit.MINUTES);
    }
}
