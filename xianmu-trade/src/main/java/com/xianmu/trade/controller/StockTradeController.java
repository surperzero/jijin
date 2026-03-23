package com.xianmu.trade.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.result.R;
import com.xianmu.trade.entity.TradeOrder;
import com.xianmu.trade.service.StockTradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/trade/stock")
@RequiredArgsConstructor
public class StockTradeController {

    private final StockTradeService stockTradeService;

    @PostMapping("/order")
    public R<TradeOrder> placeOrder(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        return R.ok(stockTradeService.placeOrder(userId,
                Long.parseLong(body.get("portfolioId").toString()),
                (String) body.get("code"),
                (String) body.get("name"),
                Integer.parseInt(body.get("direction").toString()),
                new BigDecimal(body.get("quantity").toString()),
                new BigDecimal(body.get("price").toString())));
    }

    @GetMapping("/orders")
    public R<Page<TradeOrder>> listOrders(@RequestHeader("X-User-Id") Long userId,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return R.ok(stockTradeService.listOrders(userId, page, size));
    }
}
