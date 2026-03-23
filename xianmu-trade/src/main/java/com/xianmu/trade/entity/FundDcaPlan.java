package com.xianmu.trade.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("t_fund_dca_plan")
public class FundDcaPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long portfolioId;
    private String code;
    private String name;
    private BigDecimal amount;
    /** 1每周 2每两周 3每月 */
    private Integer frequency;
    /** 执行日(周几1-7或几号1-28) */
    private Integer executeDay;
    private LocalDate nextExecuteDate;
    /** 0暂停 1执行中 */
    private Integer status;
    private BigDecimal totalInvested;
    private Integer totalCount;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
