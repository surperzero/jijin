package com.xianmu.trade.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("t_investment_footprint")
public class InvestmentFootprint {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long portfolioId;
    private Long familyId;
    private LocalDate tradeDate;
    private Integer actionType; // 1=加仓 2=减仓
    private String code;
    private String name;
    private Integer assetType; // 1=基金 2=股票
    private BigDecimal quantity;
    private BigDecimal amount;
    private Integer visibility; // 0=公开 1=隐藏
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
