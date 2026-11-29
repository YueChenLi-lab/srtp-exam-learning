package com.project.platform.controller;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.project.platform.entity.Question;
import com.project.platform.entity.Submission;
import com.project.platform.mapper.SubmissionMapper;
import com.project.platform.service.AiService;
import com.project.platform.service.QuestionService;
import com.project.platform.utils.CurrentUserThreadLocal;
import com.project.platform.utils.UserRole;
import com.project.platform.vo.ResponseVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AI 功能接口
 */
@Slf4j
@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    private AiService aiService;

    @Resource
    private QuestionService questionService;

    @Resource
    private SubmissionMapper submissionMapper;

    /**
     * AI生成题目（预览，不保存）
     */
    @PostMapping("generateQuestions")
    public ResponseVO<List<Question>> generateQuestions(@RequestBody JSONObject params) {
        UserRole.require("ADMIN");
        String topic = params.getString("topic");
        String type = params.getString("type");
        String difficulty = params.getOrDefault("difficulty", "中等").toString();
        int count = params.getIntValue("count", 5);

        if (count > 20) count = 20;

        String resultJson = aiService.generateQuestions(topic, type, difficulty, count);
        log.info("AI生成题目结果: {}", resultJson);

        List<Question> questions = parseGeneratedQuestions(resultJson);
        return ResponseVO.ok(questions);
    }

    /**
     * AI生成并直接保存到题库
     */
    @PostMapping("generateAndSave")
    public ResponseVO<Integer> generateAndSave(@RequestBody JSONObject params) {
        UserRole.require("ADMIN");
        String topic = params.getString("topic");
        String type = params.getString("type");
        String difficulty = params.getOrDefault("difficulty", "中等").toString();
        int count = params.getIntValue("count", 5);

        if (count > 20) count = 20;

        String resultJson = aiService.generateQuestions(topic, type, difficulty, count);
        List<Question> questions = parseGeneratedQuestions(resultJson);

        int saved = 0;
        for (Question q : questions) {
            try {
                questionService.insert(q);
                saved++;
            } catch (Exception e) {
                log.warn("保存AI生成题目失败: {}", e.getMessage());
            }
        }
        return ResponseVO.ok(saved);
    }

    /**
     * AI批改简答题
     */
    @PostMapping("gradeEssay")
    public ResponseVO<JSONObject> gradeEssay(@RequestBody JSONObject params) {
        UserRole.require("ADMIN");
        String question = params.getString("question");
        String standardAnswer = params.getString("standardAnswer");
        String studentAnswer = params.getString("studentAnswer");
        int maxScore = params.getIntValue("maxScore", 20);

        String result = aiService.gradeEssay(question, standardAnswer, studentAnswer, maxScore);
        log.info("AI批改结果: {}", result);

        JSONObject jsonResult = JSON.parseObject(result);
        return ResponseVO.ok(jsonResult);
    }

    /**
     * AI解析题目
     */
    @PostMapping("analyzeQuestion")
    public ResponseVO<JSONObject> analyzeQuestion(@RequestBody JSONObject params) {
        String question = params.getString("question");
        String options = params.getString("options");
        String answer = params.getString("answer");

        String result = aiService.analyzeQuestion(question, options, answer);
        log.info("AI解析结果: {}", result);

        JSONObject jsonResult = JSON.parseObject(result);
        return ResponseVO.ok(jsonResult);
    }

    /**
     * 学生端 - AI分析我的弱项
     */
    @GetMapping("analyzeMyWeakPoints")
    public ResponseVO<JSONObject> analyzeMyWeakPoints() {
        Integer studentId = CurrentUserThreadLocal.getCurrentUser().getId();
        List<Map<String, Object>> records = submissionMapper.studentExamScores(studentId);

        if (records == null || records.isEmpty()) {
            JSONObject empty = new JSONObject();
            empty.put("summary", "暂无考试记录，快去参加考试吧！");
            empty.put("weakPoints", new ArrayList<>());
            empty.put("suggestions", List.of("积极参加考试", "认真复习课程内容", "多做练习题"));
            empty.put("encouragement", "加油！每一次考试都是成长的机会！");
            return ResponseVO.ok(empty);
        }

        // 构建成绩摘要字符串给AI分析
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> r : records) {
            sb.append(String.format("考试：%s，得分：%s/%s，及格线：%s\n",
                    r.get("examName"), r.get("score"), r.get("totalScore"), r.get("passScore")));
        }

        String result = aiService.analyzeWeakPoints(sb.toString());
        log.info("AI弱项分析结果: {}", result);

        JSONObject jsonResult = JSON.parseObject(result);
        return ResponseVO.ok(jsonResult);
    }

    /**
     * 解析AI返回的题目JSON
     */
    private List<Question> parseGeneratedQuestions(String resultJson) {
        List<Question> questions = new ArrayList<>();
        try {
            JSONObject root = JSON.parseObject(resultJson);
            JSONArray arr = root.getJSONArray("questions");
            if (arr == null) return questions;

            for (int i = 0; i < arr.size(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                Question q = new Question();
                q.setTitle(obj.getString("title"));
                q.setType(obj.getString("type"));
                q.setAnswer(obj.getString("answer"));
                q.setAnalysis(obj.getString("analysis"));
                q.setDifficulty(obj.getOrDefault("difficulty", "中等").toString());
                q.setCategory(obj.getString("category"));
                q.setScore(obj.getIntValue("score", 5));

                // 处理options：如果是数组则序列化为JSON字符串
                Object opts = obj.get("options");
                if (opts instanceof JSONArray) {
                    q.setOptions(opts.toString());
                } else {
                    q.setOptions(null);
                }
                questions.add(q);
            }
        } catch (Exception e) {
            log.error("解析AI生成题目JSON失败: {}, 原始内容: {}", e.getMessage(), resultJson);
        }
        return questions;
    }
}
