package com.xianmu.goal.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import com.xianmu.goal.entity.InvestGoal;
import com.xianmu.goal.feign.TradeFeignClient;
import com.xianmu.goal.feign.dto.PortfolioDTO;
import com.xianmu.goal.mapper.InvestGoalMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GoalService {

    private final InvestGoalMapper goalMapper;
    private final TradeFeignClient tradeFeignClient;

    public InvestGoal create(Long userId, String name, Integer scene, BigDecimal targetAmount, LocalDate deadline, Integer riskLevel) {
        InvestGoal goal = new InvestGoal();
        goal.setUserId(userId);
        goal.setName(name);
        goal.setScene(scene);
        goal.setTargetAmount(targetAmount);
        goal.setCurrentAmount(BigDecimal.ZERO);
        goal.setDeadline(deadline);
        goal.setRiskLevel(riskLevel);
        goal.setStatus(1);
        goalMapper.insert(goal);
        return goal;
    }

    public List<InvestGoal> listByUser(Long userId) {
        return goalMapper.selectList(
                new LambdaQueryWrapper<InvestGoal>()
                        .eq(InvestGoal::getUserId, userId)
                        .orderByDesc(InvestGoal::getCreatedAt));
    }

    public InvestGoal getById(Long id) {
        return goalMapper.selectById(id);
    }

    public void update(Long userId, Long id, InvestGoal update) {
        InvestGoal goal = goalMapper.selectById(id);
        if (goal == null || !goal.getUserId().equals(userId)) {
            throw new BusinessException("目标不存在");
        }
        if (update.getName() != null) goal.setName(update.getName());
        if (update.getTargetAmount() != null) goal.setTargetAmount(update.getTargetAmount());
        if (update.getDeadline() != null) goal.setDeadline(update.getDeadline());
        if (update.getRiskLevel() != null) goal.setRiskLevel(update.getRiskLevel());
        goalMapper.updateById(goal);
    }

    public void delete(Long userId, Long id) {
        InvestGoal goal = goalMapper.selectById(id);
        if (goal == null || !goal.getUserId().equals(userId)) {
            throw new BusinessException("目标不存在");
        }
        goal.setStatus(0);
        goalMapper.updateById(goal);
    }

    public List<PortfolioDTO> getGoalPortfolios(Long goalId) {
        R<List<PortfolioDTO>> res = tradeFeignClient.listByGoal(goalId);
        return res.getData() != null ? res.getData() : List.of();
    }

    public List<PortfolioDTO> getUnlinkedPortfolios(Long userId) {
        R<List<PortfolioDTO>> res = tradeFeignClient.listUnlinked(userId);
        return res.getData() != null ? res.getData() : List.of();
    }

    public void bindPortfolio(Long goalId, Long portfolioId) {
        InvestGoal goal = goalMapper.selectById(goalId);
        if (goal == null) throw new BusinessException("目标不存在");
        tradeFeignClient.bindToGoal(portfolioId, goalId);
    }

    public void unbindPortfolio(Long goalId, Long portfolioId) {
        InvestGoal goal = goalMapper.selectById(goalId);
        if (goal == null) throw new BusinessException("目标不存在");
        tradeFeignClient.unbindFromGoal(portfolioId);
    }

    public Map<String, Object> getProgress(Long goalId) {
        InvestGoal goal = goalMapper.selectById(goalId);
        if (goal == null) throw new BusinessException("目标不存在");

        // 优先从关联组合的 totalProfit 之和计算 currentAmount
        BigDecimal currentAmount = goal.getCurrentAmount();
        List<PortfolioDTO> portfolios = getGoalPortfolios(goalId);
        if (!portfolios.isEmpty()) {
            currentAmount = portfolios.stream()
                    .map(p -> p.getTotalProfit() != null ? p.getTotalProfit() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        Map<String, Object> progress = new HashMap<>();
        progress.put("goal", goal);
        progress.put("currentAmount", currentAmount);
        progress.put("targetAmount", goal.getTargetAmount());
        if (goal.getTargetAmount().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal rate = currentAmount
                    .divide(goal.getTargetAmount(), 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
            progress.put("progressRate", rate.compareTo(new BigDecimal("100")) > 0 ? new BigDecimal("100") : rate);
        } else {
            progress.put("progressRate", BigDecimal.ZERO);
        }
        return progress;
    }
}
