package com.xianmu.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_family_member")
public class FamilyMember {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long familyId;
    private Long userId;
    private Integer role;
    private String nickname;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime joinedAt;
}
