package com.xianmu.social.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Data @TableName("t_copy_trade")
public class CopyTrade {
    @TableId(type=IdType.AUTO) private Long id;
    private Long userId; private Long targetUserId; private Long portfolioId;
    private BigDecimal copyRatio; private BigDecimal maxAmount;
    private Integer status; private BigDecimal totalProfit;
    @TableField(fill=FieldFill.INSERT) private LocalDateTime createdAt;
    @TableField(fill=FieldFill.INSERT_UPDATE) private LocalDateTime updatedAt;
}
