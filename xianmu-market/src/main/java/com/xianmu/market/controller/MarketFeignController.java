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

    private final MarketService marketService;

    @GetMapping("/stock/{code}")
    public R<StockInfo> getStock(@PathVariable String code) {
        StockInfo stock = marketService.getStockByCode(code);
        return stock != null ? R.ok(stock) : R.fail("股票不存在");
    }

    @GetMapping("/fund/{code}")
    public R<FundInfo> getFund(@PathVariable String code) {
        FundInfo fund = marketService.getFundByCode(code);
        return fund != null ? R.ok(fund) : R.fail("基金不存在");
    }

    /**
     * 实时获取基金估值（从 fundgz.1234567.com.cn 实时抓取，非数据库缓存）
     */
    @GetMapping("/fund/{code}/realtime")
    public R<FundInfo> getFundRealtime(@PathVariable String code) {
        FundInfo fund = marketService.getFundRealtime(code);
        return fund != null ? R.ok(fund) : R.fail("获取实时估值失败");
    }

    @GetMapping("/kline/{code}")
    public R<List<KlineDaily>> getKline(@PathVariable String code, @RequestParam(defaultValue = "2") Integer type) {
        return R.ok(marketService.getKlineData(code, type));
    }
}
