package com.xianmu.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.ai.entity.AiQuota;
import com.xianmu.ai.mapper.AiQuotaMapper;
import com.xianmu.common.result.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/ai/admin")
@RequiredArgsConstructor
public class AdminAiController {

    private static final String AI_QUOTA_NOT_FOUND = "AI quota record not found for the user";

    private final AiQuotaMapper aiQuotaMapper;

    @GetMapping("/quotas")
    public R<Page<AiQuota>> listQuotas(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<AiQuota> result = aiQuotaMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<AiQuota>().orderByDesc(AiQuota::getId));
        return R.ok(result);
    }

    @PutMapping("/quotas/{userId}")
    public R<?> updateQuota(@PathVariable Long userId, @RequestBody Map<String, Integer> body) {
        AiQuota quota = aiQuotaMapper.selectOne(
                new LambdaQueryWrapper<AiQuota>().eq(AiQuota::getUserId, userId));
        if (quota == null) {
            return R.fail(AI_QUOTA_NOT_FOUND);
        }
        if (body.containsKey("totalQuota")) {
            quota.setTotalQuota(body.get("totalQuota"));
        }
        if (body.containsKey("usedQuota")) {
            quota.setUsedQuota(body.get("usedQuota"));
        }
        aiQuotaMapper.updateById(quota);
        return R.ok();
    }

    @PostMapping("/quotas/{userId}/reset")
    public R<?> resetQuota(@PathVariable Long userId) {
        AiQuota quota = aiQuotaMapper.selectOne(
                new LambdaQueryWrapper<AiQuota>().eq(AiQuota::getUserId, userId));
        if (quota == null) {
            return R.fail(AI_QUOTA_NOT_FOUND);
        }
        quota.setUsedQuota(0);
        aiQuotaMapper.updateById(quota);
        return R.ok();
    }
}
