package com.xianmu.trade.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.result.R;
import com.xianmu.trade.entity.Portfolio;
import com.xianmu.trade.entity.Position;
import com.xianmu.trade.entity.TradeOrder;
import com.xianmu.trade.mapper.TradeOrderMapper;
import com.xianmu.trade.service.FundTradeService;
import com.xianmu.trade.service.PortfolioService;
import com.xianmu.trade.service.SimAccountService;
import com.xianmu.trade.service.StockTradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/feign/trade")
@RequiredArgsConstructor
public class TradeFeignController {

    private final PortfolioService portfolioService;
    private final StockTradeService stockTradeService;
    private final FundTradeService fundTradeService;
    private final SimAccountService simAccountService;
    private final TradeOrderMapper tradeOrderMapper;

    @GetMapping("/portfolio/user/{userId}")
    public R<List<Portfolio>> listByUser(@PathVariable Long userId) {
        return R.ok(portfolioService.listByUser(userId));
    }

    @GetMapping("/portfolio/{id}")
    public R<Portfolio> getPortfolio(@PathVariable Long id) {
        Portfolio p = portfolioService.getById(id);
        return p != null ? R.ok(p) : R.fail("组合不存在");
    }

    @GetMapping("/portfolio/goal/{goalId}")
    public R<List<Portfolio>> listByGoal(@PathVariable Long goalId) {
        return R.ok(portfolioService.listByGoal(goalId));
    }

    @GetMapping("/portfolio/unlinked/{userId}")
    public R<List<Portfolio>> listUnlinked(@PathVariable Long userId) {
        return R.ok(portfolioService.listUnlinked(userId));
    }

    @PostMapping("/portfolio/{id}/bindGoal")
    public R<?> bindToGoal(@PathVariable Long id, @RequestParam Long goalId) {
        portfolioService.bindToGoal(id, goalId);
        return R.ok();
    }

    @PostMapping("/portfolio/{id}/unbindGoal")
    public R<?> unbindFromGoal(@PathVariable Long id) {
        portfolioService.unbindFromGoal(id);
        return R.ok();
    }

    @GetMapping("/position/{portfolioId}")
    public R<List<Position>> getPositions(@PathVariable Long portfolioId) {
        return R.ok(portfolioService.getPositions(portfolioId));
    }

    @PostMapping("/order/create")
    public R<TradeOrder> createOrder(@RequestBody Map<String, Object> body) {
        Long userId = Long.parseLong(body.get("userId").toString());
        Long portfolioId = Long.parseLong(body.get("portfolioId").toString());
        String code = (String) body.get("code");
        String name = (String) body.get("name");
        int type = Integer.parseInt(body.get("type").toString());
        int direction = Integer.parseInt(body.get("direction").toString());
        BigDecimal quantity = new BigDecimal(body.get("quantity").toString());
        BigDecimal price = new BigDecimal(body.get("price").toString());

        int settleDays = body.get("settleDays") != null ? Integer.parseInt(body.get("settleDays").toString()) : 1;

        if (type == 1) { // 基金
            if (direction == 1) {
                BigDecimal amount = body.get("amount") != null
                        ? new BigDecimal(body.get("amount").toString())
                        : price.multiply(quantity);
                return R.ok(fundTradeService.buyFund(userId, portfolioId, code, name, amount, price, settleDays));
            } else {
                return R.ok(fundTradeService.sellFund(userId, portfolioId, code, name, quantity, price, settleDays));
            }
        } else { // 股票
            return R.ok(stockTradeService.placeOrder(userId, portfolioId, code, name, direction, quantity, price));
        }
    }

    // ========== 家庭组合 ==========

    @PostMapping("/portfolio/family")
    public R<Portfolio> createFamilyPortfolio(@RequestBody Map<String, Object> body) {
        Long familyId = Long.parseLong(body.get("familyId").toString());
        Long userId = Long.parseLong(body.get("userId").toString());
        String name = (String) body.get("name");
        String description = (String) body.get("description");
        Integer type = body.get("type") != null ? Integer.parseInt(body.get("type").toString()) : 1;
        BigDecimal initialAmount = body.get("initialAmount") != null
                ? new BigDecimal(body.get("initialAmount").toString())
                : BigDecimal.ZERO;
        return R.ok(portfolioService.createFamilyPortfolio(familyId, userId, name, description, type, initialAmount));
    }

    @GetMapping("/portfolio/family/{familyId}")
    public R<List<Portfolio>> listByFamily(@PathVariable Long familyId) {
        return R.ok(portfolioService.listByFamily(familyId));
    }

    @PutMapping("/portfolio/family/{id}")
    public R<?> updateFamilyPortfolio(@PathVariable Long id, @RequestBody Portfolio portfolio) {
        portfolioService.updateFamilyPortfolio(id, portfolio);
        return R.ok();
    }

    @DeleteMapping("/portfolio/family/{id}")
    public R<?> deleteFamilyPortfolio(@PathVariable Long id) {
        portfolioService.deleteFamilyPortfolio(id);
        return R.ok();
    }

    @PostMapping("/order/create-family")
    public R<TradeOrder> createFamilyOrder(@RequestBody Map<String, Object> body) {
        Long userId = Long.parseLong(body.get("userId").toString());
        Long portfolioId = Long.parseLong(body.get("portfolioId").toString());
        String code = (String) body.get("code");
        String name = (String) body.get("name");
        int type = Integer.parseInt(body.get("type").toString());
        int direction = Integer.parseInt(body.get("direction").toString());
        BigDecimal quantity = new BigDecimal(body.get("quantity").toString());
        BigDecimal price = new BigDecimal(body.get("price").toString());

        int settleDays = body.get("settleDays") != null ? Integer.parseInt(body.get("settleDays").toString()) : 1;

        if (type == 1) {
            if (direction == 1) {
                BigDecimal amount = body.get("amount") != null
                        ? new BigDecimal(body.get("amount").toString())
                        : price.multiply(quantity);
                return R.ok(fundTradeService.buyFundForFamily(userId, portfolioId, code, name, amount, price, settleDays));
            } else {
                return R.ok(fundTradeService.sellFundForFamily(userId, portfolioId, code, name, quantity, price, settleDays));
            }
        } else {
            return R.ok(stockTradeService.placeOrderForFamily(userId, portfolioId, code, name, direction, quantity, price));
        }
    }

    // ========== SimAccount ==========

    @PostMapping("/sim-account/deduct")
    public R<?> deductBalance(@RequestBody Map<String, Object> body) {
        Long userId = Long.parseLong(body.get("userId").toString());
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        simAccountService.deductBalance(userId, amount);
        return R.ok();
    }

    @PostMapping("/sim-account/add")
    public R<?> addBalance(@RequestBody Map<String, Object> body) {
        Long userId = Long.parseLong(body.get("userId").toString());
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        simAccountService.addBalance(userId, amount);
        return R.ok();
    }

    // ========== 家庭组合直接添加持仓（不走T+1） ==========

    @PostMapping("/position/add-family")
    public R<?> addFamilyPosition(@RequestBody Map<String, Object> body) {
        Long userId = Long.parseLong(body.get("userId").toString());
        Long portfolioId = Long.parseLong(body.get("portfolioId").toString());
        String code = (String) body.get("code");
        String name = (String) body.get("name");
        int assetType = Integer.parseInt(body.get("assetType").toString());
        BigDecimal quantity = new BigDecimal(body.get("quantity").toString());
        BigDecimal price = new BigDecimal(body.get("price").toString());

        if (assetType == 1) { // 基金
            fundTradeService.updatePositionBuy(userId, portfolioId, code, name, quantity, price);
        } else { // 股票
            stockTradeService.addPosition(userId, portfolioId, code, name, quantity, price);
        }
        return R.ok();
    }

    // ========== 按组合查询交易记录 ==========

    @GetMapping("/order/portfolio/{portfolioId}")
    public R<Page<TradeOrder>> listOrdersByPortfolio(@PathVariable Long portfolioId,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        Page<TradeOrder> result = tradeOrderMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<TradeOrder>()
                        .eq(TradeOrder::getPortfolioId, portfolioId)
                        .orderByDesc(TradeOrder::getCreatedAt));
        return R.ok(result);
    }
}
