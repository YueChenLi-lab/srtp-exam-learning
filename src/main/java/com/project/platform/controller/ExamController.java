package com.project.platform.controller;

import com.project.platform.entity.Exam;
import com.project.platform.entity.ExamQuestion;
import com.project.platform.service.ExamService;
import com.project.platform.vo.PageVO;
import com.project.platform.vo.ResponseVO;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 考试管理
 */
@RestController
@RequestMapping("/exam")
public class ExamController {

    @Resource
    private ExamService examService;

    @GetMapping("page")
    public ResponseVO<PageVO<Exam>> page(@RequestParam Map<String, Object> query,
                                         @RequestParam(defaultValue = "1") Integer pageNum,
                                         @RequestParam(defaultValue = "10") Integer pageSize) {
        return ResponseVO.ok(examService.page(query, pageNum, pageSize));
    }

    @GetMapping("selectById/{id}")
    public ResponseVO<Exam> selectById(@PathVariable Integer id) {
        return ResponseVO.ok(examService.selectById(id));
    }

    @GetMapping("list")
    public ResponseVO<List<Exam>> list() {
        return ResponseVO.ok(examService.list());
    }

    @GetMapping("active")
    public ResponseVO<List<Exam>> activeExams() {
        return ResponseVO.ok(examService.selectActiveExams());
    }

    @PostMapping("add")
    public ResponseVO add(@RequestBody Exam entity) {
        examService.insert(entity);
        return ResponseVO.ok();
    }

    @PutMapping("update")
    public ResponseVO update(@RequestBody Exam entity) {
        examService.updateById(entity);
        return ResponseVO.ok();
    }

    @DeleteMapping("delBatch")
    public ResponseVO delBatch(@RequestBody List<Integer> ids) {
        examService.removeByIds(ids);
        return ResponseVO.ok();
    }

    @PostMapping("setQuestions/{examId}")
    public ResponseVO setQuestions(@PathVariable Integer examId, @RequestBody List<Integer> questionIds) {
        examService.setExamQuestions(examId, questionIds);
        return ResponseVO.ok();
    }

    @GetMapping("questions/{examId}")
    public ResponseVO<List<ExamQuestion>> getQuestions(@PathVariable Integer examId) {
        return ResponseVO.ok(examService.getExamQuestions(examId));
    }
}
