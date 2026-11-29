package com.project.platform.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.project.platform.entity.Question;
import com.project.platform.entity.Submission;
import com.project.platform.exception.CustomException;
import com.project.platform.mapper.QuestionMapper;
import com.project.platform.mapper.SubmissionMapper;
import com.project.platform.service.LearningQuestions;
import com.project.platform.service.PracticeService;
import com.project.platform.service.SubmissionService;
import com.project.platform.vo.PageVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class SubmissionServiceImpl implements SubmissionService {

    @Resource
    private SubmissionMapper submissionMapper;

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private PracticeService practiceService;

    @Override
    public PageVO<Submission> page(Map<String, Object> query, Integer pageNum, Integer pageSize) {
        PageVO<Submission> page = new PageVO<>();
        List<Submission> list = submissionMapper.queryPage((pageNum - 1) * pageSize, pageSize, query);
        page.setList(list);
        page.setTotal(submissionMapper.queryCount(query));
        return page;
    }

    @Override
    public Submission selectById(Integer id) {
        return submissionMapper.selectById(id);
    }

    @Override
    public Submission startExam(Integer examId, Integer studentId) {
        Submission existing = submissionMapper.selectByExamAndStudent(examId, studentId);
        if (existing != null) {
            return existing;
        }
        Submission submission = new Submission();
        submission.setExamId(examId);
        submission.setStudentId(studentId);
        submission.setStatus("进行中");
        submission.setStartTime(LocalDateTime.now());
        submissionMapper.insert(submission);
        return submission;
    }

    @Override
    @Transactional
    public int submitExam(Integer submissionId, int studentId, String answers) {
        Submission submission = submissionMapper.lockById(submissionId);
        if (submission == null || !Integer.valueOf(studentId).equals(submission.getStudentId())) {
            throw new CustomException(HttpStatus.NOT_FOUND, "提交记录不存在");
        }
        if ("已提交".equals(submission.getStatus())) return submission.getScore() == null ? 0 : submission.getScore();
        JSONObject submitted;
        try {
            submitted = answers == null || answers.length() > 40_000 ? null : JSON.parseObject(answers);
        } catch (RuntimeException e) {
            throw new CustomException("答案格式无效");
        }
        if (submitted == null) throw new CustomException("答案格式无效或超过长度限制");
        JSONObject saved = new JSONObject();
        int score = 0;
        for (Question question : questionMapper.selectByExamId(submission.getExamId())) {
            String key = question.getId().toString();
            Object value = submitted.getOrDefault(key, "");
            if (!(value instanceof String answer) || answer.length() > 2000) throw new CustomException("单题答案格式无效");
            saved.put(key, answer);
            if (LearningQuestions.subjective(question)) continue;
            if (LearningQuestions.correct(question, answer)) score += LearningQuestions.score(question);
            else practiceService.recordExamWrong(studentId, question, answer);
        }
        submission.setAnswers(saved.toJSONString());
        submission.setScore(score);
        submission.setStatus("已提交");
        submission.setSubmitTime(LocalDateTime.now());
        submissionMapper.updateById(submission);
        return score;
    }

    @Override
    @Transactional
    public void updateManualScore(Integer submissionId, Integer score) {
        Submission submission = submissionMapper.lockById(submissionId);
        if (submission == null || !"已提交".equals(submission.getStatus())) throw new CustomException("提交记录不存在或尚未交卷");
        int max = questionMapper.selectByExamId(submission.getExamId()).stream().mapToInt(LearningQuestions::score).sum();
        if (score == null || score < 0 || score > max) throw new CustomException("得分超过试卷允许范围");
        Submission change = new Submission();
        change.setId(submissionId);
        change.setScore(score);
        submissionMapper.updateById(change);
    }

    @Override
    public void removeByIds(List<Integer> ids) {
        submissionMapper.removeByIds(ids);
    }

    @Override
    public List<Submission> selectByStudentId(Integer studentId) {
        return submissionMapper.selectByStudentId(studentId);
    }

    @Override
    public Submission getActiveSubmission(Integer examId, Integer studentId) {
        return submissionMapper.selectActiveSubmission(examId, studentId);
    }

    @Override
    public Submission getByExamAndStudent(Integer examId, Integer studentId) {
        return submissionMapper.selectByExamAndStudent(examId, studentId);
    }

    @Override
    public int countTotal() {
        return submissionMapper.queryCountTotal();
    }

    @Override
    public Double avgScore() {
        return submissionMapper.selectAvgScore();
    }
}
