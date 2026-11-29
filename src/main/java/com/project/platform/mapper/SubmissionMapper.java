package com.project.platform.mapper;

import com.project.platform.entity.Submission;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface SubmissionMapper {
    List<Submission> queryPage(Integer offset, Integer pageSize, @Param("query") Map<String, Object> query);

    int queryCount(@Param("query") Map<String, Object> query);

    @Select("SELECT s.*, e.name as exam_name, st.nickname as student_name, st.student_no FROM submission s LEFT JOIN exam e ON s.exam_id = e.id LEFT JOIN student st ON s.student_id = st.id WHERE s.id = #{id}")
    Submission selectById(Integer id);

    @Select("SELECT * FROM submission WHERE id = #{id} FOR UPDATE")
    Submission lockById(Integer id);

    int insert(Submission entity);

    int updateById(Submission entity);

    boolean removeByIds(List<Integer> ids);

    @Select("SELECT s.*, e.name as exam_name FROM submission s LEFT JOIN exam e ON s.exam_id = e.id WHERE s.student_id = #{studentId} ORDER BY s.create_time DESC")
    List<Submission> selectByStudentId(Integer studentId);

    @Select("SELECT * FROM submission WHERE exam_id = #{examId} AND student_id = #{studentId} AND status = '进行中' LIMIT 1")
    Submission selectActiveSubmission(@Param("examId") Integer examId, @Param("studentId") Integer studentId);

    @Select("SELECT * FROM submission WHERE exam_id = #{examId} AND student_id = #{studentId} LIMIT 1")
    Submission selectByExamAndStudent(@Param("examId") Integer examId, @Param("studentId") Integer studentId);

    int queryCountTotal();

    @Select("SELECT AVG(score) FROM submission WHERE status = '已提交'")
    Double selectAvgScore();

    List<Map<String, Object>> examPassRateStats();

    List<Map<String, Object>> scoreDistribution();

    List<Map<String, Object>> classAvgScore();

    @Select("SELECT e.name as examName, s.score, s.submit_time as submitTime " +
            "FROM submission s JOIN exam e ON s.exam_id = e.id " +
            "WHERE s.student_id = #{studentId} AND s.status = '已提交' " +
            "ORDER BY s.submit_time ASC")
    List<Map<String, Object>> studentScoreTrend(Integer studentId);

    @Select("SELECT e.name as examName, s.score, e.pass_score as passScore, e.total_score as totalScore " +
            "FROM submission s JOIN exam e ON s.exam_id = e.id " +
            "WHERE s.student_id = #{studentId} AND s.status = '已提交' " +
            "ORDER BY s.submit_time DESC")
    List<Map<String, Object>> studentExamScores(Integer studentId);

    List<Map<String, Object>> studentDifficultyStats(Integer studentId);
}
