package com.xianmu.trade.feign.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class MarketStockDTO {
    private String stockCode;
    private BigDecimal currentPrice;
    private BigDecimal changePct;
}
