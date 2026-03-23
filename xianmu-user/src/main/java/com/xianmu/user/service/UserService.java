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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final UserSettingsMapper userSettingsMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    public UserDTO getUserById(Long id) {
        // 先查缓存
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
        // 检查用户名是否已存在
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }
        // 检查手机号
        if (phone != null && !phone.isEmpty()) {
            Long phoneCount = userMapper.selectCount(
                    new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
            if (phoneCount > 0) {
                throw new BusinessException("手机号已被注册");
            }
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setNickname(nickname != null ? nickname : username);
        user.setPhone(phone);
        user.setEmail(email);
        user.setGender(0);
        user.setRiskLevel(0);
        user.setStatus(1);
        user.setRole(0);
        userMapper.insert(user);

        // 创建默认设置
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
            throw new BusinessException("用户不存在");
        }
        if (dto.getNickname() != null) user.setNickname(dto.getNickname());
        if (dto.getEmail() != null) user.setEmail(dto.getEmail());
        if (dto.getGender() != null) user.setGender(dto.getGender());
        if (dto.getAvatar() != null) user.setAvatar(dto.getAvatar());
        userMapper.updateById(user);

        // 清除缓存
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
            throw new BusinessException("设置不存在");
        }
        settings.setId(existing.getId());
        settings.setUserId(userId);
        userSettingsMapper.updateById(settings);
        return R.ok();
    }

    private UserDTO toDTO(User user) {
        UserDTO dto = new UserDTO();
        BeanUtils.copyProperties(user, dto);
        if (dto.getRole() == null) dto.setRole(0);
        return dto;
    }

    // ========== Admin ==========

    public IPage<UserDTO> listUsers(int page, int size, String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getNickname, keyword)
                    .or().like(User::getPhone, keyword));
        }
        wrapper.orderByDesc(User::getCreatedAt);
        Page<User> pageResult = userMapper.selectPage(new Page<>(page, size), wrapper);
        return pageResult.convert(this::toDTO);
    }

    public void updateUserStatus(Long userId, Integer status) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        user.setStatus(status);
        userMapper.updateById(user);
        redisTemplate.delete(RedisConstant.USER_INFO + userId);
    }

    public void updateUserRole(Long userId, Integer role) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        user.setRole(role);
        userMapper.updateById(user);
        redisTemplate.delete(RedisConstant.USER_INFO + userId);
    }
}
