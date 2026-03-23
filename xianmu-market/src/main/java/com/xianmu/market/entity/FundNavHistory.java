package com.xianmu.market.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@TableName("t_fund_nav_history")
public class FundNavHistory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String fundCode;
    private LocalDate navDate;
    private BigDecimal nav;
    private BigDecimal accNav;
    private BigDecimal dayGrowth;
}
