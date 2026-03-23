package com.xianmu.market.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_stock_info")
public class StockInfo {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String stockCode;
    private String stockName;
    private String market;
    private String sector;
    private String industry;
    private BigDecimal currentPrice;
    private BigDecimal changePct;
    private Long volume;
    private BigDecimal turnover;
    private BigDecimal marketCap;
    private BigDecimal peRatio;
    private BigDecimal pbRatio;
    private Integer status;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
