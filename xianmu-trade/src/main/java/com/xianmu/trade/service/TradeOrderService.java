package com.xianmu.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.constant.RedisConstant;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.trade.entity.Position;
import com.xianmu.trade.entity.SimAccount;
import com.xianmu.trade.entity.TradeOrder;
import com.xianmu.trade.mapper.PositionMapper;
import com.xianmu.trade.mapper.PortfolioMapper;
import com.xianmu.trade.mapper.SimAccountMapper;
import com.xianmu.trade.mapper.TradeOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class TradeOrderService {

    private static final String DUPLICATE_SUBMISSION = "Duplicate submission";
    private static final String INSUFFICIENT_BALANCE = "Insufficient balance";
    private static final String INSUFFICIENT_POSITION = "Insufficient position";

    private final TradeOrderMapper tradeOrderMapper;
    private final PositionMapper positionMapper;
    private final PortfolioMapper portfolioMapper;
    private final SimAccountMapper simAccountMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    @Deprecated
    @Transactional
    public TradeOrder placeOrder(Long userId, Long portfolioId, String code, String name,
                                 Integer type, Integer direction, BigDecimal quantity, BigDecimal price) {
        String lockKey = RedisConstant.LOCK_PREFIX + "trade:" + userId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 30, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(locked)) {
            throw new BusinessException(DUPLICATE_SUBMISSION);
        }

        try {
            BigDecimal amount = price.multiply(quantity).setScale(2, RoundingMode.HALF_UP);

            SimAccount account = simAccountMapper.selectOne(
                    new LambdaQueryWrapper<SimAccount>().eq(SimAccount::getUserId, userId));
            if (account == null) {
                account = new SimAccount();
                account.setUserId(userId);
                account.setBalance(new BigDecimal("1000000"));
                account.setTotalAsset(new BigDecimal("1000000"));
                account.setTotalProfit(BigDecimal.ZERO);
                account.setProfitRate(BigDecimal.ZERO);
                simAccountMapper.insert(account);
            }

            if (direction == 1) {
                if (account.getBalance().compareTo(amount) < 0) {
                    throw new BusinessException(INSUFFICIENT_BALANCE);
                }
                account.setBalance(account.getBalance().subtract(amount));
            }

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
            order.setStatus(2);
            order.setSource(1);
            tradeOrderMapper.insert(order);

            updatePosition(userId, portfolioId, code, name, type, direction, quantity, price);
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

        if (direction == 1) {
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
        } else {
            if (position == null || position.getQuantity().compareTo(quantity) < 0) {
                throw new BusinessException(INSUFFICIENT_POSITION);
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
