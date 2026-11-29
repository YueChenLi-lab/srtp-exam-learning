package com.project.platform.service;

import com.project.platform.entity.Question;
import com.project.platform.vo.PageVO;

import java.util.List;
import java.util.Map;

public interface QuestionService {
    PageVO<Question> page(Map<String, Object> query, Integer pageNum, Integer pageSize);

    Question selectById(Integer id);

    List<Question> list();

    void insert(Question entity);

    void updateById(Question entity);

    void removeByIds(List<Integer> ids);

    List<Question> selectByExamId(Integer examId);

    int countTotal();

    List<Question> randomQuestions(Map<String, Object> query, int count);
}
