package com.xianmu.trade.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_price_alert")
public class PriceAlert {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String code;
    private String name;
    private Integer type;
    private Integer conditionType;
    private BigDecimal targetValue;
    private Integer status;
    private LocalDateTime triggeredAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
