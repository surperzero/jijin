package com.xianmu.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.trade.entity.Portfolio;
import com.xianmu.trade.entity.Position;
import com.xianmu.trade.mapper.PortfolioMapper;
import com.xianmu.trade.mapper.PositionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PortfolioService {

    private static final String PORTFOLIO_NOT_FOUND = "Portfolio not found";
    private static final String FAMILY_PORTFOLIO_NOT_FOUND = "Family portfolio not found";
    private static final String GOAL_ALREADY_BOUND = "Portfolio is already bound to another goal";

    private final PortfolioMapper portfolioMapper;
    private final PositionMapper positionMapper;
    private final PositionRefreshService positionRefreshService;

    public Portfolio create(Long userId, String name, String description, Integer type, BigDecimal initialAmount) {
        Portfolio portfolio = new Portfolio();
        portfolio.setUserId(userId);
        portfolio.setName(name);
        portfolio.setDescription(description);
        portfolio.setType(type != null ? type : 1);
        portfolio.setInitialAmount(initialAmount != null ? initialAmount : BigDecimal.ZERO);
        portfolio.setTotalAmount(initialAmount != null ? initialAmount : BigDecimal.ZERO);
        portfolio.setTotalProfit(BigDecimal.ZERO);
        portfolio.setProfitRate(BigDecimal.ZERO);
        portfolio.setVisibility(1);
        portfolio.setStatus(1);
        portfolioMapper.insert(portfolio);
        return portfolio;
    }

    public List<Portfolio> listByUser(Long userId) {
        return portfolioMapper.selectList(
                new LambdaQueryWrapper<Portfolio>()
                        .eq(Portfolio::getUserId, userId)
                        .eq(Portfolio::getStatus, 1)
                        .orderByDesc(Portfolio::getCreatedAt));
    }

    public Portfolio getById(Long id) {
        positionRefreshService.refreshPortfolio(id);
        return portfolioMapper.selectById(id);
    }

    public Portfolio getOwnedById(Long userId, Long id) {
        Portfolio portfolio = getById(id);
        if (portfolio == null || !portfolio.getUserId().equals(userId) || portfolio.getStatus() == null || portfolio.getStatus() != 1) {
            throw new BusinessException(PORTFOLIO_NOT_FOUND);
        }
        return portfolio;
    }

    public void update(Long userId, Long id, Portfolio update) {
        Portfolio existing = portfolioMapper.selectById(id);
        if (existing == null || !existing.getUserId().equals(userId)) {
            throw new BusinessException(PORTFOLIO_NOT_FOUND);
        }
        if (update.getName() != null) {
            existing.setName(update.getName());
        }
        if (update.getDescription() != null) {
            existing.setDescription(update.getDescription());
        }
        if (update.getVisibility() != null) {
            existing.setVisibility(update.getVisibility());
        }
        portfolioMapper.updateById(existing);
    }

    public void delete(Long userId, Long id) {
        Portfolio existing = portfolioMapper.selectById(id);
        if (existing == null || !existing.getUserId().equals(userId)) {
            throw new BusinessException(PORTFOLIO_NOT_FOUND);
        }
        existing.setStatus(0);
        portfolioMapper.updateById(existing);
    }

    public List<Portfolio> listByGoal(Long goalId) {
        return portfolioMapper.selectList(
                new LambdaQueryWrapper<Portfolio>()
                        .eq(Portfolio::getGoalId, goalId)
                        .eq(Portfolio::getStatus, 1));
    }

    public List<Portfolio> listUnlinked(Long userId) {
        return portfolioMapper.selectList(
                new LambdaQueryWrapper<Portfolio>()
                        .eq(Portfolio::getUserId, userId)
                        .isNull(Portfolio::getGoalId)
                        .eq(Portfolio::getStatus, 1));
    }

    public void bindToGoal(Long portfolioId, Long goalId) {
        Portfolio portfolio = portfolioMapper.selectById(portfolioId);
        if (portfolio == null) {
            throw new BusinessException(PORTFOLIO_NOT_FOUND);
        }
        if (portfolio.getGoalId() != null && !portfolio.getGoalId().equals(goalId)) {
            throw new BusinessException(GOAL_ALREADY_BOUND);
        }
        portfolio.setGoalId(goalId);
        portfolioMapper.updateById(portfolio);
    }

    public void unbindFromGoal(Long portfolioId) {
        Portfolio portfolio = portfolioMapper.selectById(portfolioId);
        if (portfolio == null) {
            throw new BusinessException(PORTFOLIO_NOT_FOUND);
        }
        portfolio.setGoalId(null);
        portfolioMapper.updateById(portfolio);
    }

    public List<Position> getPositions(Long portfolioId) {
        return getPositions(portfolioId, null);
    }

    public List<Position> getPositions(Long portfolioId, Integer type) {
        positionRefreshService.refreshPortfolio(portfolioId);
        LambdaQueryWrapper<Position> wrapper = new LambdaQueryWrapper<Position>()
                .eq(Position::getPortfolioId, portfolioId);
        if (type != null) {
            wrapper.eq(Position::getType, type);
        }
        wrapper.orderByDesc(Position::getMarketValue);
        return positionMapper.selectList(wrapper);
    }

    public List<Position> getOwnedPositions(Long userId, Long portfolioId, Integer type) {
        getOwnedById(userId, portfolioId);
        return getPositions(portfolioId, type);
    }

    public void refreshOwnedPortfolio(Long userId, Long portfolioId) {
        getOwnedById(userId, portfolioId);
        positionRefreshService.forceRefreshPortfolio(portfolioId);
    }

    public Portfolio createFamilyPortfolio(Long familyId, Long userId, String name, String description,
                                           Integer type, BigDecimal initialAmount) {
        Portfolio portfolio = new Portfolio();
        portfolio.setUserId(userId);
        portfolio.setFamilyId(familyId);
        portfolio.setName(name);
        portfolio.setDescription(description);
        portfolio.setType(type != null ? type : 1);
        portfolio.setInitialAmount(initialAmount != null ? initialAmount : BigDecimal.ZERO);
        portfolio.setTotalAmount(initialAmount != null ? initialAmount : BigDecimal.ZERO);
        portfolio.setTotalProfit(BigDecimal.ZERO);
        portfolio.setProfitRate(BigDecimal.ZERO);
        portfolio.setVisibility(1);
        portfolio.setStatus(1);
        portfolioMapper.insert(portfolio);
        return portfolio;
    }

    public List<Portfolio> listByFamily(Long familyId) {
        return portfolioMapper.selectList(
                new LambdaQueryWrapper<Portfolio>()
                        .eq(Portfolio::getFamilyId, familyId)
                        .eq(Portfolio::getStatus, 1)
                        .orderByDesc(Portfolio::getCreatedAt));
    }

    public void updateFamilyPortfolio(Long id, Portfolio update) {
        Portfolio existing = portfolioMapper.selectById(id);
        if (existing == null || existing.getFamilyId() == null) {
            throw new BusinessException(FAMILY_PORTFOLIO_NOT_FOUND);
        }
        if (update.getName() != null) {
            existing.setName(update.getName());
        }
        if (update.getDescription() != null) {
            existing.setDescription(update.getDescription());
        }
        if (update.getVisibility() != null) {
            existing.setVisibility(update.getVisibility());
        }
        portfolioMapper.updateById(existing);
    }

    public void deleteFamilyPortfolio(Long id) {
        Portfolio existing = portfolioMapper.selectById(id);
        if (existing == null || existing.getFamilyId() == null) {
            throw new BusinessException(FAMILY_PORTFOLIO_NOT_FOUND);
        }
        existing.setStatus(0);
        portfolioMapper.updateById(existing);
    }

    public Page<Portfolio> searchPublic(String keyword, int page, int size) {
        LambdaQueryWrapper<Portfolio> wrapper = new LambdaQueryWrapper<Portfolio>()
                .eq(Portfolio::getVisibility, 1)
                .eq(Portfolio::getStatus, 1);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Portfolio::getName, keyword);
        }
        wrapper.orderByDesc(Portfolio::getCreatedAt);
        return portfolioMapper.selectPage(new Page<>(page, size), wrapper);
    }

    public List<Portfolio> listPublicByUser(Long userId) {
        return portfolioMapper.selectList(
                new LambdaQueryWrapper<Portfolio>()
                        .eq(Portfolio::getUserId, userId)
                        .eq(Portfolio::getVisibility, 1)
                        .eq(Portfolio::getStatus, 1)
                        .orderByDesc(Portfolio::getCreatedAt));
    }
}
