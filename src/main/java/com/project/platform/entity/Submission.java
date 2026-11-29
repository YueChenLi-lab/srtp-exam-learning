package com.project.platform.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 提交记录表
 */
@Data
public class Submission {
    private Integer id;
    private Integer examId;
    private Integer studentId;
    private String answers;
    private Integer score;
    private String status;
    private LocalDateTime startTime;
    private LocalDateTime submitTime;
    private LocalDateTime createTime;

    // 关联字段（非数据库字段，用于展示）
    private String examName;
    private String studentName;
    private String studentNo;
}
