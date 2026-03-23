package com.xianmu.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_ai_report")
public class AiReport {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long portfolioId;
    private Integer type;
    private String title;
    private String content;
    private Integer score;
    private String model;
    private Integer tokensUsed;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
