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

    private static final String GOAL_NOT_FOUND = "Goal not found";
    private static final String PORTFOLIO_NOT_FOUND = "Portfolio not found";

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

    public InvestGoal getById(Long userId, Long goalId) {
        return getOwnedGoal(userId, goalId);
    }

    public void update(Long userId, Long goalId, InvestGoal update) {
        InvestGoal goal = getOwnedGoal(userId, goalId);
        if (update.getName() != null) {
            goal.setName(update.getName());
        }
        if (update.getTargetAmount() != null) {
            goal.setTargetAmount(update.getTargetAmount());
        }
        if (update.getDeadline() != null) {
            goal.setDeadline(update.getDeadline());
        }
        if (update.getRiskLevel() != null) {
            goal.setRiskLevel(update.getRiskLevel());
        }
        goalMapper.updateById(goal);
    }

    public void delete(Long userId, Long goalId) {
        InvestGoal goal = getOwnedGoal(userId, goalId);
        goal.setStatus(0);
        goalMapper.updateById(goal);
    }

    public List<PortfolioDTO> getGoalPortfolios(Long userId, Long goalId) {
        getOwnedGoal(userId, goalId);
        R<List<PortfolioDTO>> res = tradeFeignClient.listByGoal(goalId);
        return res.getData() != null ? res.getData() : List.of();
    }

    public List<PortfolioDTO> getUnlinkedPortfolios(Long userId, Long goalId) {
        getOwnedGoal(userId, goalId);
        R<List<PortfolioDTO>> res = tradeFeignClient.listUnlinked(userId);
        return res.getData() != null ? res.getData() : List.of();
    }

    public void bindPortfolio(Long userId, Long goalId, Long portfolioId) {
        getOwnedGoal(userId, goalId);
        ensurePortfolioOwnedByUser(userId, portfolioId);
        tradeFeignClient.bindToGoal(portfolioId, goalId);
    }

    public void unbindPortfolio(Long userId, Long goalId, Long portfolioId) {
        getOwnedGoal(userId, goalId);
        ensurePortfolioOwnedByUser(userId, portfolioId);
        tradeFeignClient.unbindFromGoal(portfolioId);
    }

    public Map<String, Object> getProgress(Long userId, Long goalId) {
        InvestGoal goal = getOwnedGoal(userId, goalId);

        BigDecimal currentAmount = goal.getCurrentAmount();
        List<PortfolioDTO> portfolios = getGoalPortfolios(userId, goalId);
        if (!portfolios.isEmpty()) {
            currentAmount = portfolios.stream()
                    .map(portfolio -> portfolio.getTotalProfit() != null ? portfolio.getTotalProfit() : BigDecimal.ZERO)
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

    private InvestGoal getOwnedGoal(Long userId, Long goalId) {
        InvestGoal goal = goalMapper.selectById(goalId);
        if (goal == null || !goal.getUserId().equals(userId)) {
            throw new BusinessException(GOAL_NOT_FOUND);
        }
        return goal;
    }

    private void ensurePortfolioOwnedByUser(Long userId, Long portfolioId) {
        R<PortfolioDTO> response = tradeFeignClient.getPortfolio(portfolioId);
        PortfolioDTO portfolio = response.getData();
        if (portfolio == null || !userId.equals(portfolio.getUserId())) {
            throw new BusinessException(PORTFOLIO_NOT_FOUND);
        }
    }
}
