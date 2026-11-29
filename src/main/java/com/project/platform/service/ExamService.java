package com.project.platform.service;

import com.project.platform.entity.Exam;
import com.project.platform.entity.ExamQuestion;
import com.project.platform.vo.PageVO;

import java.util.List;
import java.util.Map;

public interface ExamService {
    PageVO<Exam> page(Map<String, Object> query, Integer pageNum, Integer pageSize);

    Exam selectById(Integer id);

    List<Exam> list();

    void insert(Exam entity);

    void updateById(Exam entity);

    void removeByIds(List<Integer> ids);

    List<Exam> selectActiveExams();

    void setExamQuestions(Integer examId, List<Integer> questionIds);

    List<ExamQuestion> getExamQuestions(Integer examId);

    int countTotal();
}
