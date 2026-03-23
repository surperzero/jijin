package com.xianmu.auth.feign;

import com.xianmu.auth.dto.RegisterRequest;
import com.xianmu.common.dto.UserDTO;
import com.xianmu.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "xianmu-user", path = "/feign/user")
public interface UserFeignClient {

    @GetMapping("/{id}")
    R<UserDTO> getUserById(@PathVariable("id") Long id);

    @GetMapping("/username/{username}")
    R<UserDTO> getUserByUsername(@PathVariable("username") String username);

    @PostMapping("/create")
    R<UserDTO> createUser(@RequestBody RegisterRequest request);

    @GetMapping("/{id}/password")
    R<String> getPasswordHash(@PathVariable("id") Long id);
}
