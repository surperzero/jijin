package com.xianmu.market.controller;

import com.xianmu.common.result.R;
import com.xianmu.market.entity.FundInfo;
import com.xianmu.market.entity.KlineDaily;
import com.xianmu.market.entity.StockInfo;
import com.xianmu.market.service.MarketService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/feign/market")
@RequiredArgsConstructor
public class MarketFeignController {

    private static final String STOCK_NOT_FOUND = "Stock not found";
    private static final String FUND_NOT_FOUND = "Fund not found";
    private static final String REALTIME_FUND_FETCH_FAILED = "Failed to fetch real-time fund value";

    private final MarketService marketService;

    @GetMapping("/stock/{code}")
    public R<StockInfo> getStock(@PathVariable String code) {
        StockInfo stock = marketService.getStockByCode(code);
        return stock != null ? R.ok(stock) : R.fail(STOCK_NOT_FOUND);
    }

    @GetMapping("/fund/{code}")
    public R<FundInfo> getFund(@PathVariable String code) {
        FundInfo fund = marketService.getFundByCode(code);
        return fund != null ? R.ok(fund) : R.fail(FUND_NOT_FOUND);
    }

    @GetMapping("/fund/{code}/realtime")
    public R<FundInfo> getFundRealtime(@PathVariable String code) {
        FundInfo fund = marketService.getFundRealtime(code);
        return fund != null ? R.ok(fund) : R.fail(REALTIME_FUND_FETCH_FAILED);
    }

    @GetMapping("/kline/{code}")
    public R<List<KlineDaily>> getKline(@PathVariable String code, @RequestParam(defaultValue = "2") Integer type) {
        return R.ok(marketService.getKlineData(code, type));
    }
}
