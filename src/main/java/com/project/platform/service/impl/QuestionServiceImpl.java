package com.project.platform.service.impl;

import com.project.platform.entity.Question;
import com.project.platform.mapper.QuestionMapper;
import com.project.platform.service.QuestionService;
import com.project.platform.vo.PageVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class QuestionServiceImpl implements QuestionService {

    @Resource
    private QuestionMapper questionMapper;

    @Override
    public PageVO<Question> page(Map<String, Object> query, Integer pageNum, Integer pageSize) {
        PageVO<Question> page = new PageVO<>();
        List<Question> list = questionMapper.queryPage((pageNum - 1) * pageSize, pageSize, query);
        page.setList(list);
        page.setTotal(questionMapper.queryCount(query));
        return page;
    }

    @Override
    public Question selectById(Integer id) {
        return questionMapper.selectById(id);
    }

    @Override
    public List<Question> list() {
        return questionMapper.list();
    }

    @Override
    public void insert(Question entity) {
        if (entity.getScore() == null) {
            entity.setScore(5);
        }
        if (entity.getDifficulty() == null) {
            entity.setDifficulty("中等");
        }
        questionMapper.insert(entity);
    }

    @Override
    public void updateById(Question entity) {
        questionMapper.updateById(entity);
    }

    @Override
    public void removeByIds(List<Integer> ids) {
        questionMapper.removeByIds(ids);
    }

    @Override
    public List<Question> selectByExamId(Integer examId) {
        return questionMapper.selectByExamId(examId);
    }

    @Override
    public int countTotal() {
        return questionMapper.queryCount(new java.util.HashMap<>());
    }

    @Override
    public List<Question> randomQuestions(Map<String, Object> query, int count) {
        return questionMapper.randomQuestions(query, count);
    }
}
