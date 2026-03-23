package com.xianmu.user.controller;

import com.xianmu.common.dto.UserDTO;
import com.xianmu.common.result.R;
import com.xianmu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/feign/user")
@RequiredArgsConstructor
public class UserFeignController {

    private final UserService userService;

    @GetMapping("/{id}")
    public R<UserDTO> getUserById(@PathVariable Long id) {
        UserDTO user = userService.getUserById(id);
        return user != null ? R.ok(user) : R.fail("用户不存在");
    }

    @GetMapping("/username/{username}")
    public R<UserDTO> getUserByUsername(@PathVariable String username) {
        UserDTO user = userService.getUserByUsername(username);
        return user != null ? R.ok(user) : R.fail("用户不存在");
    }

    @PostMapping("/create")
    public R<UserDTO> createUser(@RequestBody Map<String, String> request) {
        UserDTO user = userService.createUser(
                request.get("username"),
                request.get("password"),
                request.get("nickname"),
                request.get("phone"),
                request.get("email")
        );
        return R.ok(user);
    }

    @GetMapping("/{id}/password")
    public R<String> getPasswordHash(@PathVariable Long id) {
        String hash = userService.getPasswordHash(id);
        return hash != null ? R.ok(hash) : R.fail("用户不存在");
    }

    @PostMapping("/batch")
    public R<List<UserDTO>> batchGetUsers(@RequestBody List<Long> ids) {
        List<UserDTO> users = ids.stream()
                .map(userService::getUserById)
                .filter(u -> u != null)
                .collect(Collectors.toList());
        return R.ok(users);
    }
}
