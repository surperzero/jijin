package com.xianmu.social.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data @TableName("t_notification")
public class Notification {
    @TableId(type=IdType.AUTO) private Long id;
    private Long userId; private Long fromUserId; private Integer type;
    private Long targetId; private Integer targetType; private String content;
    private Integer isRead;
    @TableField(fill=FieldFill.INSERT) private LocalDateTime createdAt;
}
