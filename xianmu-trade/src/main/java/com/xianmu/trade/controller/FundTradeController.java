package com.xianmu.trade.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.result.R;
import com.xianmu.trade.entity.FundDcaPlan;
import com.xianmu.trade.entity.TradeOrder;
import com.xianmu.trade.service.FundTradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/trade/fund")
@RequiredArgsConstructor
public class FundTradeController {

    private final FundTradeService fundTradeService;

    @PostMapping("/buy")
    public R<TradeOrder> buyFund(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        int settleDays = body.get("settleDays") != null ? Integer.parseInt(body.get("settleDays").toString()) : 1;
        return R.ok(fundTradeService.buyFund(userId,
                Long.parseLong(body.get("portfolioId").toString()),
                (String) body.get("code"),
                (String) body.get("name"),
                new BigDecimal(body.get("amount").toString()),
                new BigDecimal(body.get("nav").toString()),
                settleDays));
    }

    @PostMapping("/sell")
    public R<TradeOrder> sellFund(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        int settleDays = body.get("settleDays") != null ? Integer.parseInt(body.get("settleDays").toString()) : 1;
        return R.ok(fundTradeService.sellFund(userId,
                Long.parseLong(body.get("portfolioId").toString()),
                (String) body.get("code"),
                (String) body.get("name"),
                new BigDecimal(body.get("quantity").toString()),
                new BigDecimal(body.get("nav").toString()),
                settleDays));
    }

    @GetMapping("/orders")
    public R<Page<TradeOrder>> listOrders(@RequestHeader("X-User-Id") Long userId,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return R.ok(fundTradeService.listOrders(userId, page, size));
    }

    // ========== 定投计划 ==========

    @PostMapping("/dca")
    public R<FundDcaPlan> createDcaPlan(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        return R.ok(fundTradeService.createDcaPlan(userId,
                Long.parseLong(body.get("portfolioId").toString()),
                (String) body.get("code"),
                (String) body.get("name"),
                new BigDecimal(body.get("amount").toString()),
                Integer.parseInt(body.get("frequency").toString()),
                Integer.parseInt(body.get("executeDay").toString())));
    }

    @GetMapping("/dca/list")
    public R<List<FundDcaPlan>> listDcaPlans(@RequestHeader("X-User-Id") Long userId) {
        return R.ok(fundTradeService.listDcaPlans(userId));
    }

    @DeleteMapping("/dca/{id}")
    public R<Void> cancelDcaPlan(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        fundTradeService.cancelDcaPlan(userId, id);
        return R.ok();
    }

    // ========== 自持基金 ==========

    @PostMapping("/self-held/add")
    public R<?> addSelfHeldPosition(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        fundTradeService.addSelfHeldPosition(userId,
                Long.parseLong(body.get("portfolioId").toString()),
                (String) body.get("code"),
                (String) body.get("name"),
                new BigDecimal(body.get("amount").toString()),
                body.get("profit") != null ? new BigDecimal(body.get("profit").toString()) : BigDecimal.ZERO);
        return R.ok();
    }

    // ========== 撤单 ==========

    @PostMapping("/order/{id}/cancel")
    public R<?> cancelOrder(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        fundTradeService.cancelOrder(userId, id);
        return R.ok();
    }
}
