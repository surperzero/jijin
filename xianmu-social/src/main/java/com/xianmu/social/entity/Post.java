package com.xianmu.social.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data @TableName("t_post")
public class Post {
    @TableId(type=IdType.AUTO) private Long id;
    private Long userId; private String content; private String images;
    private Long topicId; private Long portfolioId;
    private Integer viewCount; private Integer likeCount; private Integer commentCount;
    private Integer status;
    @TableField(fill=FieldFill.INSERT) private LocalDateTime createdAt;
}
