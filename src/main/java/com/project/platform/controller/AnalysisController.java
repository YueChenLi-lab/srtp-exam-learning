package com.project.platform.controller;

import com.project.platform.mapper.ExamMapper;
import com.project.platform.mapper.QuestionMapper;
import com.project.platform.mapper.StudentMapper;
import com.project.platform.mapper.SubmissionMapper;
import com.project.platform.utils.CurrentUserThreadLocal;
import com.project.platform.vo.ResponseVO;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 学习分析
 */
@RestController
@RequestMapping("/analysis")
public class AnalysisController {

    @Resource
    private SubmissionMapper submissionMapper;

    @Resource
    private ExamMapper examMapper;

    @Resource
    private StudentMapper studentMapper;

    @Resource
    private QuestionMapper questionMapper;

    /**
     * 管理端 - 考试通过率统计（每场考试）
     */
    @GetMapping("examPassRate")
    public ResponseVO<List<Map<String, Object>>> examPassRate() {
        List<Map<String, Object>> result = submissionMapper.examPassRateStats();
        return ResponseVO.ok(result);
    }

    /**
     * 管理端 - 分数段分布（全平台）
     */
    @GetMapping("scoreDistribution")
    public ResponseVO<List<Map<String, Object>>> scoreDistribution() {
        List<Map<String, Object>> result = submissionMapper.scoreDistribution();
        return ResponseVO.ok(result);
    }

    /**
     * 管理端 - 班级平均分统计
     */
    @GetMapping("classStats")
    public ResponseVO<List<Map<String, Object>>> classStats() {
        List<Map<String, Object>> result = submissionMapper.classAvgScore();
        return ResponseVO.ok(result);
    }

    /**
     * 管理端 - 知识点题目数量统计
     */
    @GetMapping("categoryStats")
    public ResponseVO<List<Map<String, Object>>> categoryStats() {
        List<Map<String, Object>> result = questionMapper.categoryStats();
        return ResponseVO.ok(result);
    }

    /**
     * 学生端 - 个人分数趋势
     */
    @GetMapping("myScoreTrend")
    public ResponseVO<List<Map<String, Object>>> myScoreTrend() {
        Integer studentId = CurrentUserThreadLocal.getCurrentUser().getId();
        List<Map<String, Object>> result = submissionMapper.studentScoreTrend(studentId);
        return ResponseVO.ok(result);
    }

    /**
     * 学生端 - 个人各考试得分情况
     */
    @GetMapping("myExamScores")
    public ResponseVO<List<Map<String, Object>>> myExamScores() {
        Integer studentId = CurrentUserThreadLocal.getCurrentUser().getId();
        List<Map<String, Object>> result = submissionMapper.studentExamScores(studentId);
        return ResponseVO.ok(result);
    }

    /**
     * 学生端 - 弱项分析（按题型统计正确率）
     */
    @GetMapping("myWeakPoints")
    public ResponseVO<Map<String, Object>> myWeakPoints() {
        Integer studentId = CurrentUserThreadLocal.getCurrentUser().getId();
        // 按难度统计参与考试次数
        List<Map<String, Object>> diffStats = submissionMapper.studentDifficultyStats(studentId);
        Map<String, Object> result = new HashMap<>();
        result.put("difficultyStats", diffStats);
        return ResponseVO.ok(result);
    }
}
