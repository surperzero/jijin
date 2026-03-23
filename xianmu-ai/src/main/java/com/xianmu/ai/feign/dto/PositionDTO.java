package com.xianmu.ai.feign.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PositionDTO {
    private Long id;
    private Long portfolioId;
    private String code;
    private String name;
    private Integer type;
    private BigDecimal quantity;
    private BigDecimal avgCost;
    private BigDecimal currentPrice;
    private BigDecimal marketValue;
    private BigDecimal profit;
    private BigDecimal profitRate;
}
