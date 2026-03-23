package com.xianmu.ai.feign.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PortfolioDTO {
    private Long id;
    private Long userId;
    private String name;
    private String description;
    private Integer type;
    private BigDecimal totalAmount;
    private BigDecimal totalProfit;
    private BigDecimal profitRate;
    private BigDecimal todayProfit;
    private BigDecimal todayProfitRate;
}
