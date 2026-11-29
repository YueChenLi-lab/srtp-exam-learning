package com.project.platform.controller;

import com.project.platform.entity.Question;
import com.project.platform.exception.CustomException;
import com.project.platform.service.*;
import com.project.platform.utils.UserRole;
import com.project.platform.vo.ResponseVO;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
public class LearningController {
    private final LearningQuestions questions;
    private final QuestionService questionService;
    private final StudentExcelImport excel;
    private final PracticeService practice;

    public LearningController(LearningQuestions questions, QuestionService questionService, StudentExcelImport excel, PracticeService practice) {
        this.questions = questions;
        this.questionService = questionService;
        this.excel = excel;
        this.practice = practice;
    }

    @PostMapping("/learning/questions/generate")
    public ResponseVO<List<Question>> generate(@RequestBody LearningQuestions.Prompt prompt) {
        UserRole.require("ADMIN");
        return ResponseVO.ok(questions.generate(prompt));
    }

    @PostMapping("/learning/questions/save")
    public ResponseVO<List<Question>> save(@RequestBody List<Question> drafts) {
        UserRole.require("ADMIN");
        if (drafts.isEmpty() || drafts.size() > 20) throw new CustomException("每次保存 1–20 道题");
        drafts.forEach(LearningQuestions::validate);
        drafts.forEach(questionService::insert);
        return ResponseVO.ok(drafts);
    }

    @PostMapping(value = "/student/importExcel", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseVO<StudentExcelImport.Report> importStudents(@RequestParam MultipartFile file) {
        UserRole.require("ADMIN");
        return ResponseVO.ok(excel.importFile(file));
    }

    @GetMapping("/student/importTemplate")
    public ResponseEntity<byte[]> template() throws IOException {
        UserRole.require("ADMIN");
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=students-template.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excel.template());
    }

    @PostMapping(value = "/practice/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseVO<PracticeService.SetView> importPractice(@RequestParam MultipartFile file) {
        return ResponseVO.ok(practice.importFile(UserRole.require("STUDENT"), file));
    }

    @GetMapping("/practice")
    public ResponseVO<List<PracticeService.SetRow>> practiceList() {
        return ResponseVO.ok(practice.list(UserRole.require("STUDENT")));
    }

    @GetMapping("/practice/{id}")
    public ResponseVO<PracticeService.SetView> practice(@PathVariable long id) {
        return ResponseVO.ok(practice.get(UserRole.require("STUDENT"), id));
    }

    @PostMapping("/practice/{id}/questions/{questionId}/answer")
    public ResponseVO<LearningQuestions.Feedback> practiceAnswer(@PathVariable long id, @PathVariable int questionId,
                                                                 @RequestBody PracticeService.Attempt attempt) {
        return ResponseVO.ok(practice.answer(UserRole.require("STUDENT"), id, questionId, attempt));
    }

    @GetMapping("/wrong-book")
    public ResponseVO<List<PracticeService.WrongItem>> wrongs(@RequestParam(defaultValue = "all") String filter,
                                                              @RequestParam(defaultValue = "0") int offset) {
        return ResponseVO.ok(practice.wrongs(UserRole.require("STUDENT"), filter, offset));
    }

    @PostMapping("/wrong-book/{id}/retry")
    public ResponseVO<LearningQuestions.Feedback> retry(@PathVariable long id, @RequestBody PracticeService.Attempt attempt) {
        return ResponseVO.ok(practice.retry(UserRole.require("STUDENT"), id, attempt));
    }

    @DeleteMapping("/wrong-book/{id}")
    public ResponseVO<Void> deleteWrong(@PathVariable long id) {
        practice.deleteWrong(UserRole.require("STUDENT"), id);
        return ResponseVO.ok();
    }
}
