package com.project.platform.service.impl;

import com.project.platform.entity.Exam;
import com.project.platform.entity.ExamQuestion;
import com.project.platform.mapper.ExamMapper;
import com.project.platform.service.ExamService;
import com.project.platform.vo.PageVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ExamServiceImpl implements ExamService {

    @Resource
    private ExamMapper examMapper;

    @Override
    public PageVO<Exam> page(Map<String, Object> query, Integer pageNum, Integer pageSize) {
        PageVO<Exam> page = new PageVO<>();
        List<Exam> list = examMapper.queryPage((pageNum - 1) * pageSize, pageSize, query);
        page.setList(list);
        page.setTotal(examMapper.queryCount(query));
        return page;
    }

    @Override
    public Exam selectById(Integer id) {
        return examMapper.selectById(id);
    }

    @Override
    public List<Exam> list() {
        return examMapper.list();
    }

    @Override
    public void insert(Exam entity) {
        if (entity.getStatus() == null) {
            entity.setStatus("未发布");
        }
        if (entity.getDuration() == null) {
            entity.setDuration(120);
        }
        if (entity.getTotalScore() == null) {
            entity.setTotalScore(100);
        }
        if (entity.getPassScore() == null) {
            entity.setPassScore(60);
        }
        examMapper.insert(entity);
    }

    @Override
    public void updateById(Exam entity) {
        examMapper.updateById(entity);
    }

    @Override
    public void removeByIds(List<Integer> ids) {
        examMapper.removeByIds(ids);
    }

    @Override
    public List<Exam> selectActiveExams() {
        return examMapper.selectActiveExams();
    }

    @Override
    @Transactional
    public void setExamQuestions(Integer examId, List<Integer> questionIds) {
        examMapper.deleteExamQuestions(examId);
        for (int i = 0; i < questionIds.size(); i++) {
            ExamQuestion eq = new ExamQuestion();
            eq.setExamId(examId);
            eq.setQuestionId(questionIds.get(i));
            eq.setScore(5);
            eq.setSortOrder(i + 1);
            examMapper.insertExamQuestion(eq);
        }
    }

    @Override
    public List<ExamQuestion> getExamQuestions(Integer examId) {
        return examMapper.selectExamQuestions(examId);
    }

    @Override
    public int countTotal() {
        return examMapper.queryCountTotal();
    }
}
