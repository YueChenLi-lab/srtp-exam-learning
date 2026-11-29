package com.project.platform.service;

import java.util.List;
import java.util.Map;

public interface AiService {
    String generateFromText(String text, java.util.List<String> types, int perType, String difficulty);

    /**
     * AI生成题目
     * @param topic     知识点/主题
     * @param type      题型（单选/多选/判断/简答）
     * @param difficulty 难度（简单/中等/困难）
     * @param count     数量
     * @return 题目JSON列表字符串
     */
    String generateQuestions(String topic, String type, String difficulty, int count);

    /**
     * AI批改简答题
     * @param question       题目内容
     * @param standardAnswer 参考答案
     * @param studentAnswer  学生答案
     * @param maxScore       满分
     * @return 批改结果JSON
     */
    String gradeEssay(String question, String standardAnswer, String studentAnswer, int maxScore);

    /**
     * AI解析题目
     * @param question 题目内容
     * @param options  选项（可为null）
     * @param answer   正确答案
     * @return 解析文本
     */
    String analyzeQuestion(String question, String options, String answer);

    /**
     * AI弱项分析（根据学生历次答题情况）
     * @param records 历次成绩摘要
     * @return 分析建议文本
     */
    String analyzeWeakPoints(String records);
}
