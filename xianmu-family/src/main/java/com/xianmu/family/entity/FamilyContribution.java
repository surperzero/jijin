package com.xianmu.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_family_contribution")
public class FamilyContribution {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long familyId;
    private Long userId;
    private BigDecimal amount;
    private Integer type; // 1=转入 2=转出
    private LocalDateTime createdAt;
}
