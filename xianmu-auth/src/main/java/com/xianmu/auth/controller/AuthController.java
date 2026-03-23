package com.xianmu.auth.controller;

import com.xianmu.auth.dto.LoginRequest;
import com.xianmu.auth.dto.RegisterRequest;
import com.xianmu.auth.service.AuthService;
import com.xianmu.common.result.R;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public R<?> register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public R<Map<String, String>> login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public R<Map<String, String>> refresh(@RequestHeader("X-Refresh-Token") String refreshToken) {
        return authService.refresh(refreshToken);
    }

    @PostMapping("/logout")
    public R<?> logout(@RequestHeader("X-User-Id") Long userId) {
        return authService.logout(userId);
    }

    @PostMapping("/sms-code")
    public R<?> sendSmsCode(@RequestParam String phone) {
        return authService.sendSmsCode(phone);
    }
}
