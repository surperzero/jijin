package com.xianmu.user.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xianmu.common.dto.UserDTO;
import com.xianmu.common.result.R;
import com.xianmu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/user/admin")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @GetMapping("/users")
    public R<IPage<UserDTO>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        return R.ok(userService.listUsers(page, size, keyword));
    }

    @PutMapping("/users/{id}/status")
    public R<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        userService.updateUserStatus(id, body.get("status"));
        return R.ok();
    }

    @PutMapping("/users/{id}/role")
    public R<?> updateRole(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        userService.updateUserRole(id, body.get("role"));
        return R.ok();
    }
}
