package com.xianmu.trade.task;

import com.xianmu.trade.service.FundTradeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FundSettlementTask {

    private final FundTradeService fundTradeService;

    /**
     * 每个交易日早9点结算前一天的待确认订单
     */
    @Scheduled(cron = "0 0 9 * * MON-FRI")
    public void settleFundOrders() {
        log.info("开始基金T+1结算...");
        int count = fundTradeService.settlePendingOrders();
        log.info("基金T+1结算完成, 结算{}笔", count);
    }
}
