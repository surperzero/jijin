package com.xianmu.user.service;

import com.xianmu.user.entity.User;
import com.xianmu.user.entity.UserSettings;
import com.xianmu.user.mapper.UserMapper;
import com.xianmu.user.mapper.UserSettingsMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private UserSettingsMapper userSettingsMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @InjectMocks
    private UserService userService;

    @Test
    void shouldEncodePlaintextPasswordOnUserCreation() {
        when(userMapper.selectCount(any())).thenReturn(0L);

        userService.createUser("alice", "plain-password", "Alice", null, null);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(userCaptor.capture());
        verify(userSettingsMapper).insert(any(UserSettings.class));

        User savedUser = userCaptor.getValue();
        assertNotEquals("plain-password", savedUser.getPassword());
        assertTrue(savedUser.getPassword().startsWith("$2"));
    }
}
