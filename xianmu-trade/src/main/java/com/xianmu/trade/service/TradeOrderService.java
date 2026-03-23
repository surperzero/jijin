package com.xianmu.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.constant.RedisConstant;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.trade.entity.*;
import com.xianmu.trade.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class TradeOrderService {

    private final TradeOrderMapper tradeOrderMapper;
    private final PositionMapper positionMapper;
    private final PortfolioMapper portfolioMapper;
    private final SimAccountMapper simAccountMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    @Deprecated
    @Transactional
    public TradeOrder placeOrder(Long userId, Long portfolioId, String code, String name,
                                  Integer type, Integer direction, BigDecimal quantity, BigDecimal price) {
        // 分布式锁防重复提交
        String lockKey = RedisConstant.LOCK_PREFIX + "trade:" + userId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 30, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(locked)) {
            throw new BusinessException("请勿重复提交");
        }

        try {
            BigDecimal amount = price.multiply(quantity).setScale(2, RoundingMode.HALF_UP);

            // 获取模拟账户
            SimAccount account = simAccountMapper.selectOne(
                    new LambdaQueryWrapper<SimAccount>().eq(SimAccount::getUserId, userId));
            if (account == null) {
                // 自动创建模拟账户
                account = new SimAccount();
                account.setUserId(userId);
                account.setBalance(new BigDecimal("1000000"));
                account.setTotalAsset(new BigDecimal("1000000"));
                account.setTotalProfit(BigDecimal.ZERO);
                account.setProfitRate(BigDecimal.ZERO);
                simAccountMapper.insert(account);
            }

            if (direction == 1) { // 买入
                if (account.getBalance().compareTo(amount) < 0) {
                    throw new BusinessException("余额不足");
                }
                account.setBalance(account.getBalance().subtract(amount));
            }

            // 创建订单
            TradeOrder order = new TradeOrder();
            order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 32));
            order.setUserId(userId);
            order.setPortfolioId(portfolioId);
            order.setCode(code);
            order.setName(name);
            order.setType(type);
            order.setDirection(direction);
            order.setQuantity(quantity);
            order.setPrice(price);
            order.setAmount(amount);
            order.setStatus(2); // 模拟交易直接成交
            order.setSource(1);
            tradeOrderMapper.insert(order);

            // 更新持仓
            updatePosition(userId, portfolioId, code, name, type, direction, quantity, price);

            // 更新账户
            simAccountMapper.updateById(account);

            return order;
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    private void updatePosition(Long userId, Long portfolioId, String code, String name,
                                 Integer type, Integer direction, BigDecimal quantity, BigDecimal price) {
        Position position = positionMapper.selectOne(
                new LambdaQueryWrapper<Position>()
                        .eq(Position::getPortfolioId, portfolioId)
                        .eq(Position::getCode, code));

        if (direction == 1) { // 买入
            if (position == null) {
                position = new Position();
                position.setPortfolioId(portfolioId);
                position.setUserId(userId);
                position.setCode(code);
                position.setName(name);
                position.setType(type);
                position.setQuantity(quantity);
                position.setAvgCost(price);
                position.setCurrentPrice(price);
                position.setMarketValue(price.multiply(quantity));
                position.setProfit(BigDecimal.ZERO);
                position.setProfitRate(BigDecimal.ZERO);
                positionMapper.insert(position);
            } else {
                BigDecimal totalCost = position.getAvgCost().multiply(position.getQuantity())
                        .add(price.multiply(quantity));
                BigDecimal totalQty = position.getQuantity().add(quantity);
                position.setQuantity(totalQty);
                position.setAvgCost(totalCost.divide(totalQty, 4, RoundingMode.HALF_UP));
                position.setCurrentPrice(price);
                position.setMarketValue(price.multiply(totalQty));
                positionMapper.updateById(position);
            }
        } else { // 卖出
            if (position == null || position.getQuantity().compareTo(quantity) < 0) {
                throw new BusinessException("持仓不足");
            }
            BigDecimal newQty = position.getQuantity().subtract(quantity);
            if (newQty.compareTo(BigDecimal.ZERO) == 0) {
                positionMapper.deleteById(position.getId());
            } else {
                position.setQuantity(newQty);
                position.setMarketValue(price.multiply(newQty));
                positionMapper.updateById(position);
            }
        }
    }

    public Page<TradeOrder> listOrders(Long userId, int page, int size) {
        return tradeOrderMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<TradeOrder>()
                        .eq(TradeOrder::getUserId, userId)
                        .orderByDesc(TradeOrder::getCreatedAt));
    }
}
