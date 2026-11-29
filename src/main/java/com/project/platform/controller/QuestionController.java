package com.project.platform.controller;

import com.project.platform.entity.Question;
import com.project.platform.service.QuestionService;
import com.project.platform.service.SubmissionService;
import com.project.platform.utils.UserRole;
import com.project.platform.vo.PageVO;
import com.project.platform.vo.ResponseVO;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 题库管理
 */
@RestController
@RequestMapping("/question")
public class QuestionController {

    @Resource
    private QuestionService questionService;

    @Resource
    private SubmissionService submissionService;

    @GetMapping("page")
    public ResponseVO<PageVO<Question>> page(@RequestParam Map<String, Object> query,
                                             @RequestParam(defaultValue = "1") Integer pageNum,
                                             @RequestParam(defaultValue = "10") Integer pageSize) {
        UserRole.require("ADMIN");
        return ResponseVO.ok(questionService.page(query, pageNum, pageSize));
    }

    @GetMapping("selectById/{id}")
    public ResponseVO<Question> selectById(@PathVariable Integer id) {
        UserRole.require("ADMIN");
        return ResponseVO.ok(questionService.selectById(id));
    }

    @GetMapping("list")
    public ResponseVO<List<Question>> list() {
        UserRole.require("ADMIN");
        return ResponseVO.ok(questionService.list());
    }

    @GetMapping("byExam/{examId}")
    public ResponseVO<List<Question>> byExam(@PathVariable Integer examId) {
        List<Question> questions = questionService.selectByExamId(examId);
        if (!UserRole.isAdmin()) {
            var submission = submissionService.getByExamAndStudent(examId, UserRole.require("STUDENT"));
            if (submission == null || !"已提交".equals(submission.getStatus())) {
                questions.forEach(q -> { q.setAnswer(null); q.setAnalysis(null); });
            }
        }
        return ResponseVO.ok(questions);
    }

    @PostMapping("add")
    public ResponseVO add(@RequestBody Question entity) {
        UserRole.require("ADMIN");
        questionService.insert(entity);
        return ResponseVO.ok();
    }

    @PutMapping("update")
    public ResponseVO update(@RequestBody Question entity) {
        UserRole.require("ADMIN");
        questionService.updateById(entity);
        return ResponseVO.ok();
    }

    @DeleteMapping("delBatch")
    public ResponseVO delBatch(@RequestBody List<Integer> ids) {
        UserRole.require("ADMIN");
        questionService.removeByIds(ids);
        return ResponseVO.ok();
    }

    /**
     * 随机抽取题目
     */
    @GetMapping("random")
    public ResponseVO<List<Question>> random(@RequestParam Map<String, Object> query,
                                              @RequestParam(defaultValue = "10") Integer count) {
        UserRole.require("ADMIN");
        return ResponseVO.ok(questionService.randomQuestions(query, count));
    }
}
