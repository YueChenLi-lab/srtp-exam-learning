package com.project.platform.mapper;

import com.project.platform.entity.Student;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface StudentMapper {
    List<Student> queryPage(Integer offset, Integer pageSize, @Param("query") Map<String, Object> query);

    int queryCount(@Param("query") Map<String, Object> query);

    @Select("SELECT * FROM student WHERE id = #{id}")
    Student selectById(Integer id);

    @Select("SELECT * FROM student")
    List<Student> list();

    int insert(Student entity);

    int updateById(Student entity);

    boolean removeByIds(List<Integer> ids);

    @Select("SELECT * FROM student WHERE username = #{username}")
    Student selectByUserName(String username);

    @Select("SELECT * FROM student WHERE tel = #{tel}")
    Student selectByTel(String tel);
}
