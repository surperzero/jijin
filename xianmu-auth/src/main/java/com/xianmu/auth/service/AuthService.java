package com.xianmu.auth.service;

import com.xianmu.auth.dto.LoginRequest;
import com.xianmu.auth.dto.RegisterRequest;
import com.xianmu.auth.feign.UserFeignClient;
import com.xianmu.common.constant.RedisConstant;
import com.xianmu.common.dto.UserDTO;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import com.xianmu.common.util.JwtUtil;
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

    private final UserFeignClient userFeignClient;
    private final RedisTemplate<String, Object> redisTemplate;
    private final PasswordEncoder passwordEncoder;

    public R<?> register(RegisterRequest request) {
        // 加密密码
        request.setPassword(passwordEncoder.encode(request.getPassword()));
        // 调用用户服务创建用户
        R<UserDTO> result = userFeignClient.createUser(request);
        if (result.getCode() != 200) {
            return R.fail(result.getMsg());
        }
        return R.ok("注册成功");
    }

    public R<Map<String, String>> login(LoginRequest request) {
        // 检查登录失败次数
        String failKey = RedisConstant.AUTH_LOGIN_FAIL + request.getUsername();
        Integer failCount = (Integer) redisTemplate.opsForValue().get(failKey);
        if (failCount != null && failCount >= 5) {
            throw new BusinessException("登录失败次数过多，请30分钟后重试");
        }

        // 调用用户服务查询用户
        R<UserDTO> result = userFeignClient.getUserByUsername(request.getUsername());
        if (result.getCode() != 200 || result.getData() == null) {
            incrementFailCount(failKey);
            throw new BusinessException("用户名或密码错误");
        }

        UserDTO user = result.getData();
        // 这里需要验证密码 - 通过feign获取密码hash来验证
        R<String> pwdResult = userFeignClient.getPasswordHash(user.getId());
        if (pwdResult.getCode() != 200 || !passwordEncoder.matches(request.getPassword(), pwdResult.getData())) {
            incrementFailCount(failKey);
            throw new BusinessException("用户名或密码错误");
        }

        if (user.getStatus() != 1) {
            throw new BusinessException("账号已被禁用");
        }

        // 生成Token
        String accessToken = JwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        String refreshToken = JwtUtil.generateRefreshToken(user.getId());

        // 存入Redis
        redisTemplate.opsForValue().set(RedisConstant.AUTH_TOKEN + user.getId(), accessToken, 24, TimeUnit.HOURS);
        redisTemplate.opsForValue().set(RedisConstant.AUTH_REFRESH + user.getId(), refreshToken, 7, TimeUnit.DAYS);

        // 清除失败次数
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
        if (JwtUtil.isExpired(refreshToken)) {
            throw new BusinessException(401, "Refresh Token已过期，请重新登录");
        }
        Long userId = JwtUtil.getUserId(refreshToken);

        // 验证Redis中的refreshToken
        String storedToken = (String) redisTemplate.opsForValue().get(RedisConstant.AUTH_REFRESH + userId);
        if (storedToken == null || !storedToken.equals(refreshToken)) {
            throw new BusinessException(401, "无效的Refresh Token");
        }

        // 获取用户信息
        R<UserDTO> result = userFeignClient.getUserById(userId);
        if (result.getCode() != 200 || result.getData() == null) {
            throw new BusinessException("用户不存在");
        }

        UserDTO user = result.getData();
        String newAccessToken = JwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        String newRefreshToken = JwtUtil.generateRefreshToken(user.getId());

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
        return R.ok("注销成功");
    }

    public R<?> sendSmsCode(String phone) {
        // 生成6位验证码
        String code = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
        redisTemplate.opsForValue().set(RedisConstant.AUTH_CODE + phone, code, 5, TimeUnit.MINUTES);
        log.info("验证码已发送到 {}: {}", phone, code);
        // TODO: 接入真实短信服务
        return R.ok("验证码已发送");
    }

    private void incrementFailCount(String failKey) {
        redisTemplate.opsForValue().increment(failKey);
        redisTemplate.expire(failKey, 30, TimeUnit.MINUTES);
    }
}
