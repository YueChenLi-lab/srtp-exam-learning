package com.project.platform.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员信息表
 */
@Data
public class Admin {
    private Integer id;
    private String username;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String nickname;
    private String avatarUrl;
    private String tel;
    private String email;
    private String status;
    private LocalDateTime createTime;
}
