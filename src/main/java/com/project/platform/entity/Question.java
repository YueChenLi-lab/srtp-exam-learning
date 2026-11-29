package com.project.platform.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题目信息表
 */
@Data
public class Question {
    private Integer id;
    private String title;
    private String type;
    private String options;
    private String imageText;
    private String answer;
    private String analysis;
    private String difficulty;
    private String category;
    private Integer score;
    private LocalDateTime createTime;
}
