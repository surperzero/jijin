package com.xianmu.user.controller;

import com.xianmu.common.dto.UserDTO;
import com.xianmu.common.result.R;
import com.xianmu.user.entity.UserSettings;
import com.xianmu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private static final String USER_NOT_FOUND = "User not found";

    private final UserService userService;

    @GetMapping("/profile")
    public R<UserDTO> getProfile(@RequestHeader("X-User-Id") Long userId) {
        UserDTO user = userService.getUserById(userId);
        return user != null ? R.ok(user) : R.fail(USER_NOT_FOUND);
    }

    @PutMapping("/profile")
    public R<?> updateProfile(@RequestHeader("X-User-Id") Long userId, @RequestBody UserDTO dto) {
        return userService.updateProfile(userId, dto);
    }

    @GetMapping("/settings")
    public R<UserSettings> getSettings(@RequestHeader("X-User-Id") Long userId) {
        return R.ok(userService.getSettings(userId));
    }

    @PutMapping("/settings")
    public R<?> updateSettings(@RequestHeader("X-User-Id") Long userId, @RequestBody UserSettings settings) {
        return userService.updateSettings(userId, settings);
    }
}
