package com.xianmu.market.task;

import com.xianmu.market.crawler.FundCrawler;
import com.xianmu.market.crawler.StockCrawler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MarketSyncTask implements CommandLineRunner {

    private final FundCrawler fundCrawler;
    private final StockCrawler stockCrawler;

    /**
     * 应用启动时执行一次初始同步
     */
    @Override
    public void run(String... args) {
        log.info("=== 开始初始数据同步 ===");
        try {
            // 同步前100只基金
            fundCrawler.syncFunds(100);
        } catch (Exception e) {
            log.error("基金初始同步失败", e);
        }
        try {
            // 同步前2页股票（100只）
            stockCrawler.syncStocks(2);
        } catch (Exception e) {
            log.error("股票初始同步失败", e);
        }
        try {
            // 同步热门股票K线数据
            log.info("开始同步热门股票K线数据...");
            String[][] hotStocks = {
                    {"600519", "1"}, // 贵州茅台
                    {"000001", "0"}, // 平安银行
                    {"601318", "1"}, // 中国平安
                    {"000858", "0"}, // 五粮液
                    {"002594", "0"}, // 比亚迪
            };
            for (String[] s : hotStocks) {
                stockCrawler.syncKline(s[0], Integer.parseInt(s[1]), 120);
                Thread.sleep(300);
            }
            log.info("热门股票K线数据同步完成");
        } catch (Exception e) {
            log.error("股票K线初始同步失败", e);
        }
        log.info("=== 初始数据同步完成 ===");
    }

    /**
     * 每个交易日 9:30-15:00 每5分钟刷新股票行情
     */
    @Scheduled(cron = "0 */5 9-14 * * MON-FRI")
    public void refreshStockQuotes() {
        log.info("定时刷新股票行情...");
        try {
            stockCrawler.syncStocks(2);
        } catch (Exception e) {
            log.error("定时刷新股票行情失败", e);
        }
    }

    /**
     * 每天 18:00 更新基金净值（收盘后净值公布）
     */
    @Scheduled(cron = "0 0 18 * * MON-FRI")
    public void refreshFundNav() {
        log.info("定时刷新基金净值...");
        try {
            fundCrawler.syncFunds(100);
        } catch (Exception e) {
            log.error("定时刷新基金净值失败", e);
        }
    }

    /**
     * 每天 16:30 同步K线数据（收盘后）
     */
    @Scheduled(cron = "0 30 16 * * MON-FRI")
    public void syncKlineData() {
        log.info("定时同步K线数据...");
        // 同步几只热门股票的K线
        String[][] hotStocks = {
                {"600519", "1"}, // 贵州茅台
                {"000001", "0"}, // 平安银行
                {"601318", "1"}, // 中国平安
                {"000858", "0"}, // 五粮液
                {"002594", "0"}, // 比亚迪
        };
        for (String[] s : hotStocks) {
            try {
                stockCrawler.syncKline(s[0], Integer.parseInt(s[1]), 30);
                Thread.sleep(300);
            } catch (Exception e) {
                log.warn("同步K线 {} 失败", s[0]);
            }
        }
    }
}
