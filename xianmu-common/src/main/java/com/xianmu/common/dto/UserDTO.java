package com.xianmu.common.dto;

import lombok.Data;
import java.io.Serializable;

@Data
public class UserDTO implements Serializable {
    private Long id;
    private String username;
    private String nickname;
    private String phone;
    private String email;
    private String avatar;
    private Integer gender;
    private Integer riskLevel;
    private Integer status;
    /** 0普通用户 1管理员 */
    private Integer role;
}
