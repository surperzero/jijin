package com.xianmu.trade.feign.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class MarketFundDTO {
    private String fundCode;
    private BigDecimal nav;
    private BigDecimal dayGrowth;
}
