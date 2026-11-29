package com.project.platform.mapper;

import com.project.platform.entity.Exam;
import com.project.platform.entity.ExamQuestion;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface ExamMapper {
    List<Exam> queryPage(Integer offset, Integer pageSize, @Param("query") Map<String, Object> query);

    int queryCount(@Param("query") Map<String, Object> query);

    @Select("SELECT * FROM exam WHERE id = #{id}")
    Exam selectById(Integer id);

    @Select("SELECT * FROM exam")
    List<Exam> list();

    int insert(Exam entity);

    int updateById(Exam entity);

    boolean removeByIds(List<Integer> ids);

    @Select("SELECT * FROM exam WHERE status = '进行中' ORDER BY create_time DESC")
    List<Exam> selectActiveExams();

    void insertExamQuestion(ExamQuestion examQuestion);

    @Delete("DELETE FROM exam_question WHERE exam_id = #{examId}")
    void deleteExamQuestions(Integer examId);

    @Select("SELECT * FROM exam_question WHERE exam_id = #{examId} ORDER BY sort_order")
    List<ExamQuestion> selectExamQuestions(Integer examId);

    int queryCountTotal();
}
