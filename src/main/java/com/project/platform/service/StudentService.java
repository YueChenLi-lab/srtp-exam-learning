package com.project.platform.service;

import com.project.platform.entity.Student;
import com.project.platform.vo.PageVO;

import java.util.List;
import java.util.Map;

public interface StudentService extends CommonService {
    PageVO<Student> page(Map<String, Object> query, Integer pageNum, Integer pageSize);

    Student selectById(Integer id);

    List<Student> list();

    void insert(Student entity);

    void updateById(Student entity);

    void removeByIds(List<Integer> ids);
}
