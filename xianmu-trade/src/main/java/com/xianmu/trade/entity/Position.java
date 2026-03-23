package com.xianmu.trade.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_position")
public class Position {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long portfolioId;
    private Long userId;
    private String code;
    private String name;
    private Integer type;
    private BigDecimal quantity;
    private BigDecimal avgCost;
    private BigDecimal currentPrice;
    private BigDecimal marketValue;
    private BigDecimal profit;
    private BigDecimal profitRate;
    private BigDecimal todayProfit;
    private BigDecimal todayProfitRate;
    private Integer settleDays; // 结算天数: 1=T+1, 2=T+2(QDII等境外基金)
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
