package com.xianmu.market.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.result.R;
import com.xianmu.market.entity.FundInfo;
import com.xianmu.market.entity.FundNavHistory;
import com.xianmu.market.entity.KlineDaily;
import com.xianmu.market.entity.StockInfo;
import com.xianmu.market.service.MarketService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/market")
@RequiredArgsConstructor
public class MarketController {

    private static final String FUND_NOT_FOUND = "Fund not found";
    private static final String STOCK_NOT_FOUND = "Stock not found";

    private final MarketService marketService;

    @GetMapping("/fund/list")
    public R<Page<FundInfo>> getFundList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String type) {
        return R.ok(marketService.getFundList(page, size, type));
    }

    @GetMapping("/fund/{code}")
    public R<FundInfo> getFundDetail(@PathVariable String code) {
        FundInfo fund = marketService.getFundByCode(code);
        return fund != null ? R.ok(fund) : R.fail(FUND_NOT_FOUND);
    }

    @GetMapping("/fund/{code}/nav")
    public R<List<FundNavHistory>> getFundNav(@PathVariable String code,
                                              @RequestParam(defaultValue = "365") int limit) {
        return R.ok(marketService.getFundNavHistory(code, limit));
    }

    @GetMapping("/stock/list")
    public R<Page<StockInfo>> getStockList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sector) {
        return R.ok(marketService.getStockList(page, size, sector));
    }

    @GetMapping("/stock/{code}")
    public R<StockInfo> getStockDetail(@PathVariable String code) {
        StockInfo stock = marketService.getStockByCode(code);
        return stock != null ? R.ok(stock) : R.fail(STOCK_NOT_FOUND);
    }

    @GetMapping("/stock/{code}/kline")
    public R<List<KlineDaily>> getStockKline(@PathVariable String code,
                                             @RequestParam(defaultValue = "101") int klt) {
        return R.ok(marketService.getKlineData(code, klt));
    }

    @GetMapping("/stock/{code}/trends")
    public R<Map<String, Object>> getStockTrends(@PathVariable String code) {
        return R.ok(marketService.getStockTrends(code));
    }

    @GetMapping("/search")
    public R<Map<String, Object>> search(@RequestParam String keyword) {
        Map<String, Object> result = new HashMap<>();
        result.put("funds", marketService.searchFund(keyword));
        result.put("stocks", marketService.searchStock(keyword));
        return R.ok(result);
    }
}
