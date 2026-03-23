package com.xianmu.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.constant.RedisConstant;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import com.xianmu.trade.entity.*;
import com.xianmu.trade.feign.MarketFeignClient;
import com.xianmu.trade.feign.dto.MarketFundDTO;
import com.xianmu.trade.mapper.*;
import com.xianmu.trade.util.TradingDayUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class FundTradeService {

    private static final int TYPE_FUND = 1;
    private static final int PORTFOLIO_TYPE_SELF_HELD = 3;
    private static final BigDecimal MIN_BUY_AMOUNT = new BigDecimal("10");

    private final TradeOrderMapper tradeOrderMapper;
    private final PositionMapper positionMapper;
    private final PortfolioMapper portfolioMapper;
    private final SimAccountMapper simAccountMapper;
    private final FundDcaPlanMapper fundDcaPlanMapper;
    private final MarketFeignClient marketFeignClient;
    private final RedisTemplate<String, Object> redisTemplate;
    private final InvestmentFootprintService footprintService;

    // ========== 基金买卖（T+1） ==========

    /**
     * 基金申购 — T+1：余额立即扣除，持仓在结算日更新
     */
    @Transactional
    public TradeOrder buyFund(Long userId, Long portfolioId, String code, String name,
                              BigDecimal amount, BigDecimal nav) {
        return buyFund(userId, portfolioId, code, name, amount, nav, 1);
    }

    @Transactional
    public TradeOrder buyFund(Long userId, Long portfolioId, String code, String name,
                              BigDecimal amount, BigDecimal nav, int settleDays) {
        if (amount.compareTo(MIN_BUY_AMOUNT) < 0) {
            throw new BusinessException("最低申购金额为10元");
        }

        String lockKey = RedisConstant.LOCK_PREFIX + "trade:" + userId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 30, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(locked)) {
            throw new BusinessException("请勿重复提交");
        }

        try {
            BigDecimal quantity = amount.divide(nav, 4, RoundingMode.HALF_UP);
            boolean isSelfHeld = isSelfHeldPortfolio(portfolioId);

            // 自持基金不扣余额，普通组合扣余额
            if (!isSelfHeld) {
                SimAccount account = getOrCreateAccount(userId);
                if (account.getBalance().compareTo(amount) < 0) {
                    throw new BusinessException("余额不足");
                }
                account.setBalance(account.getBalance().subtract(amount));
                simAccountMapper.updateById(account);
            }

            TradeOrder order = new TradeOrder();
            order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 32));
            order.setUserId(userId);
            order.setPortfolioId(portfolioId);
            order.setCode(code);
            order.setName(name);
            order.setType(TYPE_FUND);
            order.setDirection(1); // 买入
            order.setQuantity(quantity);
            order.setPrice(nav);
            order.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
            order.setStatus(1); // 待确认
            order.setSettleDate(TradingDayUtil.nextNTradingDay(LocalDate.now(), settleDays));
            order.setSource(1);
            tradeOrderMapper.insert(order);

            footprintService.record(userId, portfolioId, null, code, name, TYPE_FUND, 1, quantity, amount.setScale(2, RoundingMode.HALF_UP));

            // T+N：不更新持仓，等结算日确认
            return order;
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    /**
     * 基金赎回 — T+1：份额立即扣除（防重复卖），余额在结算日增加
     */
    @Transactional
    public TradeOrder sellFund(Long userId, Long portfolioId, String code, String name,
                               BigDecimal quantity, BigDecimal nav) {
        return sellFund(userId, portfolioId, code, name, quantity, nav, 1);
    }

    @Transactional
    public TradeOrder sellFund(Long userId, Long portfolioId, String code, String name,
                               BigDecimal quantity, BigDecimal nav, int settleDays) {
        if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("赎回份额必须大于0");
        }

        String lockKey = RedisConstant.LOCK_PREFIX + "trade:" + userId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 30, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(locked)) {
            throw new BusinessException("请勿重复提交");
        }

        try {
            BigDecimal amount = quantity.multiply(nav).setScale(2, RoundingMode.HALF_UP);

            // 立即扣除份额，防止重复卖出
            updatePositionSell(portfolioId, code, quantity, nav);

            TradeOrder order = new TradeOrder();
            order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 32));
            order.setUserId(userId);
            order.setPortfolioId(portfolioId);
            order.setCode(code);
            order.setName(name);
            order.setType(TYPE_FUND);
            order.setDirection(2); // 卖出
            order.setQuantity(quantity);
            order.setPrice(nav);
            order.setAmount(amount);
            order.setStatus(1); // 待确认
            order.setSettleDate(TradingDayUtil.nextNTradingDay(LocalDate.now(), settleDays));
            order.setSource(1);
            tradeOrderMapper.insert(order);

            footprintService.record(userId, portfolioId, null, code, name, TYPE_FUND, 2, quantity, amount);

            // T+N：不加余额，等结算日确认
            return order;
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    // ========== 家庭组合交易（跳过 SimAccount） ==========

    @Transactional
    public TradeOrder buyFundForFamily(Long userId, Long portfolioId, String code, String name,
                                        BigDecimal amount, BigDecimal nav) {
        return buyFundForFamily(userId, portfolioId, code, name, amount, nav, 1);
    }

    @Transactional
    public TradeOrder buyFundForFamily(Long userId, Long portfolioId, String code, String name,
                                        BigDecimal amount, BigDecimal nav, int settleDays) {
        if (amount.compareTo(MIN_BUY_AMOUNT) < 0) {
            throw new BusinessException("最低申购金额为10元");
        }

        String lockKey = RedisConstant.LOCK_PREFIX + "trade:" + userId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 30, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(locked)) {
            throw new BusinessException("请勿重复提交");
        }

        try {
            BigDecimal quantity = amount.divide(nav, 4, RoundingMode.HALF_UP);

            TradeOrder order = new TradeOrder();
            order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 32));
            order.setUserId(userId);
            order.setPortfolioId(portfolioId);
            order.setCode(code);
            order.setName(name);
            order.setType(TYPE_FUND);
            order.setDirection(1);
            order.setQuantity(quantity);
            order.setPrice(nav);
            order.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
            order.setStatus(1);
            order.setSettleDate(TradingDayUtil.nextNTradingDay(LocalDate.now(), settleDays));
            order.setSource(1);
            tradeOrderMapper.insert(order);

            footprintService.record(userId, portfolioId, null, code, name, TYPE_FUND, 1, quantity, amount.setScale(2, RoundingMode.HALF_UP));

            return order;
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    @Transactional
    public TradeOrder sellFundForFamily(Long userId, Long portfolioId, String code, String name,
                                         BigDecimal quantity, BigDecimal nav) {
        return sellFundForFamily(userId, portfolioId, code, name, quantity, nav, 1);
    }

    @Transactional
    public TradeOrder sellFundForFamily(Long userId, Long portfolioId, String code, String name,
                                         BigDecimal quantity, BigDecimal nav, int settleDays) {
        if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("赎回份额必须大于0");
        }

        String lockKey = RedisConstant.LOCK_PREFIX + "trade:" + userId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 30, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(locked)) {
            throw new BusinessException("请勿重复提交");
        }

        try {
            BigDecimal amount = quantity.multiply(nav).setScale(2, RoundingMode.HALF_UP);

            updatePositionSell(portfolioId, code, quantity, nav);

            TradeOrder order = new TradeOrder();
            order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 32));
            order.setUserId(userId);
            order.setPortfolioId(portfolioId);
            order.setCode(code);
            order.setName(name);
            order.setType(TYPE_FUND);
            order.setDirection(2);
            order.setQuantity(quantity);
            order.setPrice(nav);
            order.setAmount(amount);
            order.setStatus(1);
            order.setSettleDate(TradingDayUtil.nextNTradingDay(LocalDate.now(), settleDays));
            order.setSource(1);
            tradeOrderMapper.insert(order);

            footprintService.record(userId, portfolioId, null, code, name, TYPE_FUND, 2, quantity, amount);

            return order;
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    // ========== T+1 结算 ==========

    /**
     * 结算所有到期的待确认订单
     */
    @Transactional
    public int settlePendingOrders() {
        List<TradeOrder> pendingOrders = tradeOrderMapper.selectList(
                new LambdaQueryWrapper<TradeOrder>()
                        .eq(TradeOrder::getStatus, 1)
                        .eq(TradeOrder::getType, TYPE_FUND)
                        .le(TradeOrder::getSettleDate, LocalDate.now()));

        int settled = 0;
        for (TradeOrder order : pendingOrders) {
            try {
                settleOneOrder(order);
                settled++;
            } catch (Exception e) {
                log.error("结算订单失败, orderNo={}", order.getOrderNo(), e);
            }
        }
        return settled;
    }

    private void settleOneOrder(TradeOrder order) {
        boolean isSelfHeld = isSelfHeldPortfolio(order.getPortfolioId());

        // 计算结算天数（从订单创建日到结算日的交易日数量）
        int settleDays = calculateSettleDays(order.getCreatedAt().toLocalDate(), order.getSettleDate());

        if (order.getDirection() == 1) {
            // 买入确认：更新持仓
            updatePositionBuy(order.getUserId(), order.getPortfolioId(),
                    order.getCode(), order.getName(), order.getQuantity(), order.getPrice(), settleDays);
        } else {
            // 卖出确认：份额已扣，增加余额
            if (!isSelfHeld) {
                SimAccount account = getOrCreateAccount(order.getUserId());
                account.setBalance(account.getBalance().add(order.getAmount()));
                simAccountMapper.updateById(account);
            }
        }

        order.setStatus(2); // 已成交
        tradeOrderMapper.updateById(order);
    }

    private int calculateSettleDays(LocalDate from, LocalDate to) {
        int days = 0;
        LocalDate current = from;
        while (current.isBefore(to)) {
            current = current.plusDays(1);
            if (TradingDayUtil.isTradingDay(current)) {
                days++;
            }
        }
        return days > 0 ? days : 1; // 默认至少 T+1
    }

    // ========== 撤单 ==========

    /**
     * 撤销待确认订单
     */
    @Transactional
    public void cancelOrder(Long userId, Long orderId) {
        TradeOrder order = tradeOrderMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        if (order.getStatus() != 1) {
            throw new BusinessException("只能撤销待确认的订单");
        }

        boolean isSelfHeld = isSelfHeldPortfolio(order.getPortfolioId());

        if (order.getDirection() == 1) {
            // 买入撤单：退回余额
            if (!isSelfHeld) {
                SimAccount account = getOrCreateAccount(userId);
                account.setBalance(account.getBalance().add(order.getAmount()));
                simAccountMapper.updateById(account);
            }
        } else {
            // 卖出撤单：恢复持仓份额
            updatePositionBuy(order.getUserId(), order.getPortfolioId(),
                    order.getCode(), order.getName(), order.getQuantity(), order.getPrice());
        }

        order.setStatus(3); // 已撤单
        tradeOrderMapper.updateById(order);
    }

    // ========== 自持基金直接添加 ==========

    /**
     * 自持基金 — 直接添加持仓（即时生效，不走T+1）
     * @param amount 持有金额（投入成本）
     * @param profit 持有收益
     */
    @Transactional
    public void addSelfHeldPosition(Long userId, Long portfolioId, String code, String name,
                                     BigDecimal amount, BigDecimal profit) {
        Portfolio portfolio = portfolioMapper.selectById(portfolioId);
        if (portfolio == null || !portfolio.getUserId().equals(userId)) {
            throw new BusinessException("组合不存在");
        }
        if (portfolio.getType() != PORTFOLIO_TYPE_SELF_HELD) {
            throw new BusinessException("仅自持基金组合支持直接添加");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("持有金额必须大于0");
        }

        // 获取当前净值来计算份额
        BigDecimal currentNav = fetchCurrentNav(code);
        if (currentNav == null || currentNav.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("无法获取基金净值，请稍后重试");
        }

        // 市值 = 持有金额 + 持有收益
        BigDecimal marketValue = amount.add(profit != null ? profit : BigDecimal.ZERO);
        // 份额 = 市值 / 当前净值
        BigDecimal shares = marketValue.divide(currentNav, 4, RoundingMode.HALF_UP);
        // 成本价 = 持有金额 / 份额
        BigDecimal costPrice = amount.divide(shares, 4, RoundingMode.HALF_UP);

        updatePositionBuy(userId, portfolioId, code, name, shares, costPrice);
    }

    private BigDecimal fetchCurrentNav(String code) {
        try {
            R<MarketFundDTO> result = marketFeignClient.getFundRealtime(code);
            if (result != null && result.getCode() == 200 && result.getData() != null) {
                MarketFundDTO fund = result.getData();
                if (fund.getNav() != null && fund.getDayGrowth() != null) {
                    return fund.getNav().multiply(
                            BigDecimal.ONE.add(fund.getDayGrowth().divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP))
                    ).setScale(4, RoundingMode.HALF_UP);
                }
                return fund.getNav();
            }
        } catch (Exception e) {
            log.warn("获取基金 {} 实时净值失败", code, e);
        }
        return null;
    }

    // ========== 持仓更新 ==========

    public void updatePositionBuy(Long userId, Long portfolioId, String code, String name,
                            BigDecimal quantity, BigDecimal nav) {
        updatePositionBuy(userId, portfolioId, code, name, quantity, nav, 1);
    }

    public void updatePositionBuy(Long userId, Long portfolioId, String code, String name,
                            BigDecimal quantity, BigDecimal nav, int settleDays) {
        Position position = positionMapper.selectOne(
                new LambdaQueryWrapper<Position>()
                        .eq(Position::getPortfolioId, portfolioId)
                        .eq(Position::getCode, code)
                        .eq(Position::getType, TYPE_FUND));

        if (position == null) {
            position = new Position();
            position.setPortfolioId(portfolioId);
            position.setUserId(userId);
            position.setCode(code);
            position.setName(name);
            position.setType(TYPE_FUND);
            position.setQuantity(quantity);
            position.setAvgCost(nav);
            position.setCurrentPrice(nav);
            position.setMarketValue(nav.multiply(quantity).setScale(2, RoundingMode.HALF_UP));
            position.setProfit(BigDecimal.ZERO);
            position.setProfitRate(BigDecimal.ZERO);
            position.setSettleDays(settleDays);
            positionMapper.insert(position);
        } else {
            BigDecimal totalCost = position.getAvgCost().multiply(position.getQuantity())
                    .add(nav.multiply(quantity));
            BigDecimal totalQty = position.getQuantity().add(quantity);
            position.setQuantity(totalQty);
            position.setAvgCost(totalCost.divide(totalQty, 4, RoundingMode.HALF_UP));
            position.setCurrentPrice(nav);
            position.setMarketValue(nav.multiply(totalQty).setScale(2, RoundingMode.HALF_UP));
            positionMapper.updateById(position);
        }
    }

    private void updatePositionSell(Long portfolioId, String code, BigDecimal quantity, BigDecimal nav) {
        Position position = positionMapper.selectOne(
                new LambdaQueryWrapper<Position>()
                        .eq(Position::getPortfolioId, portfolioId)
                        .eq(Position::getCode, code)
                        .eq(Position::getType, TYPE_FUND));

        if (position == null || position.getQuantity().compareTo(quantity) < 0) {
            throw new BusinessException("持仓份额不足");
        }
        BigDecimal newQty = position.getQuantity().subtract(quantity);
        if (newQty.compareTo(BigDecimal.ZERO) == 0) {
            positionMapper.deleteById(position.getId());
        } else {
            position.setQuantity(newQty);
            position.setMarketValue(nav.multiply(newQty).setScale(2, RoundingMode.HALF_UP));
            positionMapper.updateById(position);
        }
    }

    // ========== 订单查询 ==========

    public Page<TradeOrder> listOrders(Long userId, int page, int size) {
        return tradeOrderMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<TradeOrder>()
                        .eq(TradeOrder::getUserId, userId)
                        .eq(TradeOrder::getType, TYPE_FUND)
                        .orderByDesc(TradeOrder::getCreatedAt));
    }

    // ========== 定投计划 ==========

    public FundDcaPlan createDcaPlan(Long userId, Long portfolioId, String code, String name,
                                     BigDecimal amount, Integer frequency, Integer executeDay) {
        if (amount.compareTo(MIN_BUY_AMOUNT) < 0) {
            throw new BusinessException("最低定投金额为10元");
        }
        FundDcaPlan plan = new FundDcaPlan();
        plan.setUserId(userId);
        plan.setPortfolioId(portfolioId);
        plan.setCode(code);
        plan.setName(name);
        plan.setAmount(amount);
        plan.setFrequency(frequency);
        plan.setExecuteDay(executeDay);
        plan.setNextExecuteDate(calcNextExecuteDate(frequency, executeDay));
        plan.setStatus(1);
        plan.setTotalInvested(BigDecimal.ZERO);
        plan.setTotalCount(0);
        fundDcaPlanMapper.insert(plan);
        return plan;
    }

    public List<FundDcaPlan> listDcaPlans(Long userId) {
        return fundDcaPlanMapper.selectList(
                new LambdaQueryWrapper<FundDcaPlan>()
                        .eq(FundDcaPlan::getUserId, userId)
                        .orderByDesc(FundDcaPlan::getCreatedAt));
    }

    public void cancelDcaPlan(Long userId, Long planId) {
        FundDcaPlan plan = fundDcaPlanMapper.selectById(planId);
        if (plan == null || !plan.getUserId().equals(userId)) {
            throw new BusinessException("定投计划不存在");
        }
        plan.setStatus(0);
        fundDcaPlanMapper.updateById(plan);
    }

    private LocalDate calcNextExecuteDate(Integer frequency, Integer executeDay) {
        LocalDate today = LocalDate.now();
        if (frequency == 0) {
            return today.plusDays(1);
        } else if (frequency == 1 || frequency == 2) {
            DayOfWeek target = DayOfWeek.of(executeDay);
            LocalDate next = today.with(TemporalAdjusters.nextOrSame(target));
            if (next.equals(today)) {
                next = next.plusWeeks(1);
            }
            if (frequency == 2) {
                next = next.plusWeeks(1);
            }
            return next;
        } else {
            LocalDate candidate = today.withDayOfMonth(Math.min(executeDay, today.lengthOfMonth()));
            if (!candidate.isAfter(today)) {
                LocalDate nextMonth = today.plusMonths(1);
                candidate = nextMonth.withDayOfMonth(Math.min(executeDay, nextMonth.lengthOfMonth()));
            }
            return candidate;
        }
    }

    // ========== 工具方法 ==========

    private boolean isSelfHeldPortfolio(Long portfolioId) {
        Portfolio portfolio = portfolioMapper.selectById(portfolioId);
        return portfolio != null && portfolio.getType() == PORTFOLIO_TYPE_SELF_HELD;
    }

    private SimAccount getOrCreateAccount(Long userId) {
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
        return account;
    }
}
