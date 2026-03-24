package com.xianmu.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.constant.RedisConstant;
import com.xianmu.common.dto.UserDTO;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import com.xianmu.user.entity.User;
import com.xianmu.user.entity.UserSettings;
import com.xianmu.user.mapper.UserMapper;
import com.xianmu.user.mapper.UserSettingsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String USERNAME_ALREADY_EXISTS = "Username already exists";
    private static final String PHONE_ALREADY_REGISTERED = "Phone number is already registered";
    private static final String USER_NOT_FOUND = "User not found";
    private static final String SETTINGS_NOT_FOUND = "User settings not found";

    private final UserMapper userMapper;
    private final UserSettingsMapper userSettingsMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserDTO getUserById(Long id) {
        String cacheKey = RedisConstant.USER_INFO + id;
        UserDTO cached = (UserDTO) redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return cached;
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            return null;
        }
        UserDTO dto = toDTO(user);
        redisTemplate.opsForValue().set(cacheKey, dto, 1, TimeUnit.HOURS);
        return dto;
    }

    public UserDTO getUserByUsername(String username) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        return user == null ? null : toDTO(user);
    }

    @Transactional
    public UserDTO createUser(String username, String password, String nickname, String phone, String email) {
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (count > 0) {
            throw new BusinessException(USERNAME_ALREADY_EXISTS);
        }
        if (phone != null && !phone.isEmpty()) {
            Long phoneCount = userMapper.selectCount(
                    new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
            if (phoneCount > 0) {
                throw new BusinessException(PHONE_ALREADY_REGISTERED);
            }
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(encodePasswordIfNeeded(password));
        user.setNickname(nickname != null ? nickname : username);
        user.setPhone(phone);
        user.setEmail(email);
        user.setGender(0);
        user.setRiskLevel(0);
        user.setStatus(1);
        user.setRole(0);
        userMapper.insert(user);

        UserSettings settings = new UserSettings();
        settings.setUserId(user.getId());
        settings.setPushEnabled(1);
        settings.setPriceAlertEnabled(1);
        settings.setCopyTradeVisible(1);
        settings.setTheme("light");
        settings.setLanguage("zh-CN");
        userSettingsMapper.insert(settings);

        return toDTO(user);
    }

    public R<?> updateProfile(Long userId, UserDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }
        if (dto.getNickname() != null) {
            user.setNickname(dto.getNickname());
        }
        if (dto.getEmail() != null) {
            user.setEmail(dto.getEmail());
        }
        if (dto.getGender() != null) {
            user.setGender(dto.getGender());
        }
        if (dto.getAvatar() != null) {
            user.setAvatar(dto.getAvatar());
        }
        userMapper.updateById(user);

        redisTemplate.delete(RedisConstant.USER_INFO + userId);
        return R.ok();
    }

    public String getPasswordHash(Long userId) {
        User user = userMapper.selectById(userId);
        return user == null ? null : user.getPassword();
    }

    public UserSettings getSettings(Long userId) {
        return userSettingsMapper.selectOne(
                new LambdaQueryWrapper<UserSettings>().eq(UserSettings::getUserId, userId));
    }

    public R<?> updateSettings(Long userId, UserSettings settings) {
        UserSettings existing = userSettingsMapper.selectOne(
                new LambdaQueryWrapper<UserSettings>().eq(UserSettings::getUserId, userId));
        if (existing == null) {
            throw new BusinessException(SETTINGS_NOT_FOUND);
        }
        settings.setId(existing.getId());
        settings.setUserId(userId);
        userSettingsMapper.updateById(settings);
        return R.ok();
    }

    private UserDTO toDTO(User user) {
        UserDTO dto = new UserDTO();
        BeanUtils.copyProperties(user, dto);
        if (dto.getRole() == null) {
            dto.setRole(0);
        }
        return dto;
    }

    public IPage<UserDTO> listUsers(int page, int size, String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(query -> query.like(User::getUsername, keyword)
                    .or().like(User::getNickname, keyword)
                    .or().like(User::getPhone, keyword));
        }
        wrapper.orderByDesc(User::getCreatedAt);
        Page<User> pageResult = userMapper.selectPage(new Page<>(page, size), wrapper);
        return pageResult.convert(this::toDTO);
    }

    public void updateUserStatus(Long userId, Integer status) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }
        user.setStatus(status);
        userMapper.updateById(user);
        redisTemplate.delete(RedisConstant.USER_INFO + userId);
    }

    public void updateUserRole(Long userId, Integer role) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }
        user.setRole(role);
        userMapper.updateById(user);
        redisTemplate.delete(RedisConstant.USER_INFO + userId);
    }

    private String encodePasswordIfNeeded(String password) {
        if (password == null || password.startsWith("$2a$") || password.startsWith("$2b$") || password.startsWith("$2y$")) {
            return password;
        }
        return passwordEncoder.encode(password);
    }
}
