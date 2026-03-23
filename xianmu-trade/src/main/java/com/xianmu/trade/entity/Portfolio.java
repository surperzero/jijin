package com.xianmu.trade.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_portfolio")
public class Portfolio {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String name;
    private String description;
    private Integer type;
    private BigDecimal initialAmount;
    private BigDecimal totalAmount;
    private BigDecimal totalProfit;
    private BigDecimal profitRate;
    private BigDecimal todayProfit;
    private BigDecimal todayProfitRate;
    private Integer visibility;
    private Long goalId;
    private Long familyId;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
