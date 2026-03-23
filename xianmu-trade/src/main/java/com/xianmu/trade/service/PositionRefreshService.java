package com.xianmu.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xianmu.common.constant.RedisConstant;
import com.xianmu.common.result.R;
import com.xianmu.trade.entity.Portfolio;
import com.xianmu.trade.entity.Position;
import com.xianmu.trade.feign.MarketFeignClient;
import com.xianmu.trade.feign.dto.MarketFundDTO;
import com.xianmu.trade.feign.dto.MarketStockDTO;
import com.xianmu.trade.mapper.PortfolioMapper;
import com.xianmu.trade.mapper.PositionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class PositionRefreshService {

    private static final int TYPE_FUND = 1;
    private static final int TYPE_STOCK = 2;
    private static final long REFRESH_INTERVAL_SECONDS = 30;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final PositionMapper positionMapper;
    private final PortfolioMapper portfolioMapper;
    private final MarketFeignClient marketFeignClient;
    private final RedisTemplate<String, Object> redisTemplate;

    public void refreshPortfolio(Long portfolioId) {
        String redisKey = RedisConstant.TRADE_REFRESH + portfolioId;
        try {
            Boolean absent = redisTemplate.opsForValue().setIfAbsent(redisKey, "1", REFRESH_INTERVAL_SECONDS, TimeUnit.SECONDS);
            if (Boolean.FALSE.equals(absent)) {
                return;
            }
        } catch (Exception e) {
            log.warn("Redis不可用，跳过刷新节流, portfolioId={}", portfolioId);
        }
        try {
            doRefresh(portfolioId);
        } catch (Exception e) {
            log.error("刷新组合持仓失败, portfolioId={}", portfolioId, e);
            try { redisTemplate.delete(redisKey); } catch (Exception ignored) {}
        }
    }

    public void forceRefreshPortfolio(Long portfolioId) {
        try {
            doRefresh(portfolioId);
        } catch (Exception e) {
            log.error("强制刷新组合持仓失败, portfolioId={}", portfolioId, e);
        }
        try {
            String redisKey = RedisConstant.TRADE_REFRESH + portfolioId;
            redisTemplate.opsForValue().set(redisKey, "1", REFRESH_INTERVAL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception ignored) {}
    }

    private void doRefresh(Long portfolioId) {
        List<Position> positions = positionMapper.selectList(
                new LambdaQueryWrapper<Position>().eq(Position::getPortfolioId, portfolioId));

        if (positions.isEmpty()) {
            return;
        }

        BigDecimal totalMarketValue = BigDecimal.ZERO;
        BigDecimal totalProfit = BigDecimal.ZERO;
        BigDecimal totalTodayProfit = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;

        for (Position position : positions) {
            boolean updated = refreshPosition(position);
            if (!updated) {
                // Feign 调用失败，保留原值参与汇总
                totalMarketValue = totalMarketValue.add(safe(position.getMarketValue()));
                totalProfit = totalProfit.add(safe(position.getProfit()));
                totalTodayProfit = totalTodayProfit.add(safe(position.getTodayProfit()));
            } else {
                positionMapper.updateById(position);
                totalMarketValue = totalMarketValue.add(safe(position.getMarketValue()));
                totalProfit = totalProfit.add(safe(position.getProfit()));
                totalTodayProfit = totalTodayProfit.add(safe(position.getTodayProfit()));
            }
            totalCost = totalCost.add(position.getAvgCost().multiply(position.getQuantity()));
        }

        // 更新组合汇总
        Portfolio portfolio = portfolioMapper.selectById(portfolioId);
        if (portfolio != null) {
            portfolio.setTotalAmount(totalMarketValue);
            portfolio.setTotalProfit(totalProfit);
            portfolio.setTodayProfit(totalTodayProfit);
            // 当日收益率 = 当日收益 / (总市值 - 当日收益) × 100
            BigDecimal yesterdayValue = totalMarketValue.subtract(totalTodayProfit);
            if (yesterdayValue.compareTo(BigDecimal.ZERO) > 0) {
                portfolio.setTodayProfitRate(totalTodayProfit.divide(yesterdayValue, 4, RoundingMode.HALF_UP)
                        .multiply(HUNDRED));
            }
            if (totalCost.compareTo(BigDecimal.ZERO) > 0) {
                portfolio.setProfitRate(totalProfit.divide(totalCost, 4, RoundingMode.HALF_UP)
                        .multiply(HUNDRED));
            }
            portfolioMapper.updateById(portfolio);
        }
    }

    /**
     * 刷新单个持仓，返回是否成功
     */
    private boolean refreshPosition(Position position) {
        try {
            if (position.getType() == TYPE_STOCK) {
                return refreshStockPosition(position);
            } else if (position.getType() == TYPE_FUND) {
                return refreshFundPosition(position);
            }
        } catch (Exception e) {
            log.warn("刷新持仓失败, code={}, type={}", position.getCode(), position.getType(), e);
        }
        return false;
    }

    private boolean refreshStockPosition(Position position) {
        R<MarketStockDTO> result = marketFeignClient.getStock(position.getCode());
        if (result == null || result.getCode() != 200 || result.getData() == null) {
            return false;
        }
        MarketStockDTO stock = result.getData();
        BigDecimal currentPrice = stock.getCurrentPrice();
        if (currentPrice == null) return false;

        position.setCurrentPrice(currentPrice);
        BigDecimal marketValue = position.getQuantity().multiply(currentPrice).setScale(2, RoundingMode.HALF_UP);
        position.setMarketValue(marketValue);

        // 总收益 = (现价 - 成本) × 数量
        BigDecimal profit = currentPrice.subtract(position.getAvgCost())
                .multiply(position.getQuantity()).setScale(2, RoundingMode.HALF_UP);
        position.setProfit(profit);

        // 总收益率
        if (position.getAvgCost().compareTo(BigDecimal.ZERO) > 0) {
            position.setProfitRate(currentPrice.subtract(position.getAvgCost())
                    .divide(position.getAvgCost(), 4, RoundingMode.HALF_UP)
                    .multiply(HUNDRED));
        }

        // 当日收益 = 数量 × 现价 × 涨跌幅/100
        if (stock.getChangePct() != null) {
            position.setTodayProfit(position.getQuantity().multiply(currentPrice)
                    .multiply(stock.getChangePct()).divide(HUNDRED, 2, RoundingMode.HALF_UP));
            position.setTodayProfitRate(stock.getChangePct());
        } else {
            position.setTodayProfit(BigDecimal.ZERO);
            position.setTodayProfitRate(BigDecimal.ZERO);
        }

        return true;
    }

    private boolean refreshFundPosition(Position position) {
        R<MarketFundDTO> result = marketFeignClient.getFundRealtime(position.getCode());
        if (result == null || result.getCode() != 200 || result.getData() == null) {
            return false;
        }
        MarketFundDTO fund = result.getData();
        if (fund.getNav() == null) return false;

        BigDecimal yesterdayNav = fund.getNav(); // 昨日净值
        BigDecimal dayGrowth = fund.getDayGrowth(); // 今日估算涨跌幅(%)

        // 今日估算净值 = 昨日净值 × (1 + dayGrowth/100)
        BigDecimal estimatedNav;
        if (dayGrowth != null) {
            estimatedNav = yesterdayNav.multiply(
                    BigDecimal.ONE.add(dayGrowth.divide(HUNDRED, 6, RoundingMode.HALF_UP))
            ).setScale(4, RoundingMode.HALF_UP);
        } else {
            estimatedNav = yesterdayNav;
        }

        position.setCurrentPrice(estimatedNav);
        BigDecimal marketValue = position.getQuantity().multiply(estimatedNav).setScale(2, RoundingMode.HALF_UP);
        position.setMarketValue(marketValue);

        // 总收益 = (估算净值 - 成本) × 份额
        BigDecimal profit = estimatedNav.subtract(position.getAvgCost())
                .multiply(position.getQuantity()).setScale(2, RoundingMode.HALF_UP);
        position.setProfit(profit);

        // 总收益率
        if (position.getAvgCost().compareTo(BigDecimal.ZERO) > 0) {
            position.setProfitRate(estimatedNav.subtract(position.getAvgCost())
                    .divide(position.getAvgCost(), 4, RoundingMode.HALF_UP)
                    .multiply(HUNDRED));
        }

        // 当日收益 = 份额 × (今日估算净值 - 昨日净值)
        BigDecimal todayProfit = position.getQuantity()
                .multiply(estimatedNav.subtract(yesterdayNav))
                .setScale(2, RoundingMode.HALF_UP);
        position.setTodayProfit(todayProfit);

        // 当日收益率 = dayGrowth（即基金当日估算涨跌幅）
        position.setTodayProfitRate(dayGrowth != null ? dayGrowth : BigDecimal.ZERO);

        return true;
    }

    private BigDecimal safe(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
