package com.xianmu.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;

@Data
@TableName("t_ai_quota")
public class AiQuota {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Integer totalQuota;
    private Integer usedQuota;
    private LocalDate resetDate;
}
