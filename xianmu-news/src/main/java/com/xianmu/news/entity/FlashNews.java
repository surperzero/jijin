package com.xianmu.news.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_flash_news")
public class FlashNews {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String content;
    private String source;
    private Integer importance;
    private LocalDateTime publishTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
