package com.project.platform.mapper;

import com.project.platform.entity.Question;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface QuestionMapper {
    List<Question> queryPage(Integer offset, Integer pageSize, @Param("query") Map<String, Object> query);

    int queryCount(@Param("query") Map<String, Object> query);

    @Select("SELECT * FROM question WHERE id = #{id}")
    Question selectById(Integer id);

    @Select("SELECT * FROM question")
    List<Question> list();

    int insert(Question entity);

    int updateById(Question entity);

    boolean removeByIds(List<Integer> ids);

    @Select("SELECT q.* FROM exam_question e JOIN question q ON q.id = e.question_id WHERE e.exam_id = #{examId} ORDER BY e.sort_order, q.id")
    List<Question> selectByExamId(Integer examId);

    int queryCountByIds(@Param("ids") List<Integer> ids);

    List<Question> randomQuestions(@Param("query") Map<String, Object> query, @Param("count") int count);

    @Select("SELECT category, COUNT(*) as total FROM question WHERE category IS NOT NULL AND category != '' GROUP BY category ORDER BY total DESC LIMIT 10")
    List<Map<String, Object>> categoryStats();
}
