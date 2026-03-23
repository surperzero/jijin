package com.xianmu.goal.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("t_goal_allocation")
public class GoalAllocation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long goalId;
    private String assetType;
    private BigDecimal ratio;
    private String fundCode;
}
