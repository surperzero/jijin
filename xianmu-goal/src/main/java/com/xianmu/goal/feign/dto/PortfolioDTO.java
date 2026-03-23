package com.xianmu.goal.feign.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PortfolioDTO {
    private Long id;
    private Long userId;
    private String name;
    private BigDecimal totalAmount;
    private BigDecimal totalProfit;
    private BigDecimal profitRate;
    private Long goalId;
}
