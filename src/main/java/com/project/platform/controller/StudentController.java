package com.project.platform.controller;

import com.project.platform.entity.Student;
import com.project.platform.service.StudentService;
import com.project.platform.vo.PageVO;
import com.project.platform.vo.ResponseVO;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 学生管理
 */
@RestController
@RequestMapping("/student")
public class StudentController {

    @Resource
    private StudentService studentService;

    @GetMapping("page")
    public ResponseVO<PageVO<Student>> page(@RequestParam Map<String, Object> query,
                                            @RequestParam(defaultValue = "1") Integer pageNum,
                                            @RequestParam(defaultValue = "10") Integer pageSize) {
        return ResponseVO.ok(studentService.page(query, pageNum, pageSize));
    }

    @GetMapping("selectById/{id}")
    public ResponseVO<Student> selectById(@PathVariable Integer id) {
        return ResponseVO.ok(studentService.selectById(id));
    }

    @GetMapping("list")
    public ResponseVO<List<Student>> list() {
        return ResponseVO.ok(studentService.list());
    }

    @PostMapping("add")
    public ResponseVO add(@RequestBody Student entity) {
        studentService.insert(entity);
        return ResponseVO.ok();
    }

    @PutMapping("update")
    public ResponseVO update(@RequestBody Student entity) {
        studentService.updateById(entity);
        return ResponseVO.ok();
    }

    @DeleteMapping("delBatch")
    public ResponseVO delBatch(@RequestBody List<Integer> ids) {
        studentService.removeByIds(ids);
        return ResponseVO.ok();
    }
}
