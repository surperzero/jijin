package com.xianmu.market.controller;

import com.xianmu.common.result.R;
import com.xianmu.market.crawler.FundCrawler;
import com.xianmu.market.crawler.StockCrawler;
import com.xianmu.market.entity.StockInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/market")
@RequiredArgsConstructor
public class MarketSyncController {

    private final FundCrawler fundCrawler;
    private final StockCrawler stockCrawler;

    /**
     * 手动触发基金数据同步
     */
    @PostMapping("/sync/fund")
    public R<?> syncFunds(@RequestParam(defaultValue = "100") int limit) {
        fundCrawler.syncFunds(limit);
        return R.ok("基金同步完成");
    }

    /**
     * 手动触发股票数据同步
     */
    @PostMapping("/sync/stock")
    public R<?> syncStocks(@RequestParam(defaultValue = "2") int pages) {
        stockCrawler.syncStocks(pages);
        return R.ok("股票同步完成");
    }

    /**
     * 手动触发K线同步
     */
    @PostMapping("/sync/kline")
    public R<?> syncKline(@RequestParam String code, @RequestParam(defaultValue = "1") int market,
                           @RequestParam(defaultValue = "120") int limit) {
        stockCrawler.syncKline(code, market, limit);
        return R.ok("K线同步完成");
    }

    /**
     * 获取大盘指数（实时从东方财富拉取）
     */
    @GetMapping("/index/list")
    public R<List<StockInfo>> getIndexList() {
        return R.ok(stockCrawler.fetchIndexList());
    }

    /**
     * 获取热门股票（实时从东方财富拉取涨幅榜）
     */
    @GetMapping("/hot")
    public R<List<StockInfo>> getHotStocks() {
        return R.ok(stockCrawler.fetchStockList(1, 20));
    }
}
