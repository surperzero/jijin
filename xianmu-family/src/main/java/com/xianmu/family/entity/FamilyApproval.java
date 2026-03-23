package com.xianmu.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_family_approval")
public class FamilyApproval {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long familyId;
    private Long applicantId;
    private Integer type;
    private Long targetPortfolioId;
    private String detail;
    private Integer status;
    private Long approverId;
    private LocalDateTime approvedAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
