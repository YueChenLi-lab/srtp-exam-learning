package com.project.platform.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生信息表
 */
@Data
public class Student {
    private Integer id;
    private String username;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String nickname;
    private String avatarUrl;
    private String tel;
    private String email;
    private String studentNo;
    private String className;
    private String status;
    private LocalDateTime createTime;
}
