package com.project.platform.entity;

import lombok.Data;

/**
 * 考试题目关联表
 */
@Data
public class ExamQuestion {
    private Integer id;
    private Integer examId;
    private Integer questionId;
    private Integer score;
    private Integer sortOrder;
}
