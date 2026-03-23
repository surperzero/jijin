package com.xianmu.family.feign.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PortfolioDTO {
    private Long id;
    private Long userId;
    private Long familyId;
    private String name;
    private BigDecimal totalAmount;
    private BigDecimal totalProfit;
    private BigDecimal profitRate;
}
