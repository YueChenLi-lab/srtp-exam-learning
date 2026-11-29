package com.project.platform.controller;

import com.alibaba.fastjson2.JSONObject;
import com.project.platform.entity.Submission;
import com.project.platform.service.SubmissionService;
import com.project.platform.utils.UserRole;
import com.project.platform.vo.PageVO;
import com.project.platform.vo.ResponseVO;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 提交记录管理
 */
@RestController
@RequestMapping("/submission")
public class SubmissionController {

    @Resource
    private SubmissionService submissionService;

    @GetMapping("page")
    public ResponseVO<PageVO<Submission>> page(@RequestParam Map<String, Object> query,
                                               @RequestParam(defaultValue = "1") Integer pageNum,
                                               @RequestParam(defaultValue = "10") Integer pageSize) {
        UserRole.require("ADMIN");
        return ResponseVO.ok(submissionService.page(query, pageNum, pageSize));
    }

    @GetMapping("selectById/{id}")
    public ResponseVO<Submission> selectById(@PathVariable Integer id) {
        UserRole.require("ADMIN");
        return ResponseVO.ok(submissionService.selectById(id));
    }

    /**
     * 学生开始考试
     */
    @PostMapping("start/{examId}")
    public ResponseVO<Submission> startExam(@PathVariable Integer examId) {
        int studentId = UserRole.require("STUDENT");
        Submission submission = submissionService.startExam(examId, studentId);
        return ResponseVO.ok(submission);
    }

    /**
     * 学生提交考试
     */
    @PostMapping("submit/{submissionId}")
    public ResponseVO submitExam(@PathVariable Integer submissionId, @RequestBody JSONObject body) {
        if (UserRole.isAdmin()) {
            submissionService.updateManualScore(submissionId, body.getInteger("score"));
            return ResponseVO.ok();
        }
        int studentId = UserRole.require("STUDENT");
        return ResponseVO.ok(submissionService.submitExam(submissionId, studentId, body.getString("answers")));
    }

    /**
     * 获取当前学生的考试记录
     */
    @GetMapping("myRecords")
    public ResponseVO<List<Submission>> myRecords() {
        int studentId = UserRole.require("STUDENT");
        return ResponseVO.ok(submissionService.selectByStudentId(studentId));
    }

    /**
     * 获取进行中的考试
     */
    @GetMapping("active/{examId}")
    public ResponseVO<Submission> getActive(@PathVariable Integer examId) {
        int studentId = UserRole.require("STUDENT");
        return ResponseVO.ok(submissionService.getActiveSubmission(examId, studentId));
    }

    /**
     * 检查是否已参加过该考试
     */
    @GetMapping("check/{examId}")
    public ResponseVO<Submission> checkExam(@PathVariable Integer examId) {
        int studentId = UserRole.require("STUDENT");
        return ResponseVO.ok(submissionService.getByExamAndStudent(examId, studentId));
    }

    @DeleteMapping("delBatch")
    public ResponseVO delBatch(@RequestBody List<Integer> ids) {
        UserRole.require("ADMIN");
        submissionService.removeByIds(ids);
        return ResponseVO.ok();
    }
}
