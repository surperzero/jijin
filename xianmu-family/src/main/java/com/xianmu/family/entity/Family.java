package com.xianmu.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_family")
public class Family {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Long creatorId;
    private String inviteCode;
    private Integer memberCount;
    private BigDecimal totalAsset;
    private BigDecimal balance;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
