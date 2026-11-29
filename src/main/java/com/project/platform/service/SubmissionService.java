package com.project.platform.service;

import com.project.platform.entity.Submission;
import com.project.platform.vo.PageVO;

import java.util.List;
import java.util.Map;

public interface SubmissionService {
    PageVO<Submission> page(Map<String, Object> query, Integer pageNum, Integer pageSize);

    Submission selectById(Integer id);

    Submission startExam(Integer examId, Integer studentId);

    int submitExam(Integer submissionId, int studentId, String answers);

    void updateManualScore(Integer submissionId, Integer score);

    void removeByIds(List<Integer> ids);

    List<Submission> selectByStudentId(Integer studentId);

    Submission getActiveSubmission(Integer examId, Integer studentId);

    Submission getByExamAndStudent(Integer examId, Integer studentId);

    int countTotal();

    Double avgScore();
}
