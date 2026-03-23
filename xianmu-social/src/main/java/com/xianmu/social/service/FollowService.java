package com.xianmu.social.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xianmu.social.entity.Follow;
import com.xianmu.social.mapper.FollowMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class FollowService {
    private final FollowMapper followMapper;

    public void follow(Long userId, Long targetUserId) {
        Follow existing = followMapper.selectOne(new LambdaQueryWrapper<Follow>()
            .eq(Follow::getUserId, userId).eq(Follow::getFollowUserId, targetUserId));
        if (existing != null) return;
        Follow f = new Follow(); f.setUserId(userId); f.setFollowUserId(targetUserId);
        followMapper.insert(f);
    }

    public void unfollow(Long userId, Long targetUserId) {
        followMapper.delete(new LambdaQueryWrapper<Follow>()
            .eq(Follow::getUserId, userId).eq(Follow::getFollowUserId, targetUserId));
    }

    public List<Long> getFollowingIds(Long userId) {
        return followMapper.selectList(new LambdaQueryWrapper<Follow>().eq(Follow::getUserId, userId))
            .stream().map(Follow::getFollowUserId).collect(Collectors.toList());
    }

    public List<Long> getFansIds(Long userId) {
        return followMapper.selectList(new LambdaQueryWrapper<Follow>().eq(Follow::getFollowUserId, userId))
            .stream().map(Follow::getUserId).collect(Collectors.toList());
    }
}
