package com.xianmu.market.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("t_fund_info")
public class FundInfo {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String fundCode;
    private String fundName;
    private String fundType;
    private String company;
    private String manager;
    private LocalDate establishDate;
    private BigDecimal fundSize;
    private BigDecimal nav;
    private LocalDate navDate;
    private BigDecimal dayGrowth;
    private BigDecimal weekGrowth;
    private BigDecimal monthGrowth;
    private BigDecimal yearGrowth;
    private Integer status;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
