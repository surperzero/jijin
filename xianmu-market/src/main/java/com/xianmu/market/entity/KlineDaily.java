package com.xianmu.market.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@TableName("t_kline_daily")
public class KlineDaily {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private Integer type;
    private LocalDate tradeDate;
    private BigDecimal openPrice;
    private BigDecimal closePrice;
    private BigDecimal highPrice;
    private BigDecimal lowPrice;
    private Long volume;
    private BigDecimal turnover;
}
