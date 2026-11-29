package com.project.platform.controller;

import com.project.platform.service.ExamService;
import com.project.platform.service.QuestionService;
import com.project.platform.service.StudentService;
import com.project.platform.service.SubmissionService;
import com.project.platform.vo.ResponseVO;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 数据统计
 */
@RestController
@RequestMapping("/stats")
public class StatsController {

    @Resource
    private StudentService studentService;

    @Resource
    private QuestionService questionService;

    @Resource
    private ExamService examService;

    @Resource
    private SubmissionService submissionService;

    @GetMapping("overview")
    public ResponseVO<Map<String, Object>> overview() {
        Map<String, Object> data = new HashMap<>();
        data.put("studentCount", studentService.list().size());
        data.put("questionCount", questionService.countTotal());
        data.put("examCount", examService.countTotal());
        data.put("submissionCount", submissionService.countTotal());
        Double avgScore = submissionService.avgScore();
        data.put("avgScore", avgScore != null ? Math.round(avgScore * 10.0) / 10.0 : 0);
        return ResponseVO.ok(data);
    }
}
