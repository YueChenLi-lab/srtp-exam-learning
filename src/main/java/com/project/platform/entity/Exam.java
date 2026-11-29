package com.project.platform.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 考试信息表
 */
@Data
public class Exam {
    private Integer id;
    private String name;
    private String description;
    private Integer duration;
    private String status;
    private Integer totalScore;
    private Integer passScore;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime createTime;
}
