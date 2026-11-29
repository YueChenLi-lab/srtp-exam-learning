package com.project.platform.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.project.platform.dto.CurrentUserDTO;
import com.project.platform.dto.RetrievePasswordDTO;
import com.project.platform.dto.UpdatePasswordDTO;
import com.project.platform.entity.Student;
import com.project.platform.exception.CustomException;
import com.project.platform.mapper.StudentMapper;
import com.project.platform.service.StudentService;
import com.project.platform.utils.CurrentUserThreadLocal;
import com.project.platform.vo.PageVO;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class StudentServiceImpl implements StudentService {

    @Resource
    private StudentMapper studentMapper;

    @Value("${resetPassword}")
    private String resetPassword;

    @Override
    public PageVO<Student> page(Map<String, Object> query, Integer pageNum, Integer pageSize) {
        PageVO<Student> page = new PageVO<>();
        List<Student> list = studentMapper.queryPage((pageNum - 1) * pageSize, pageSize, query);
        page.setList(list);
        page.setTotal(studentMapper.queryCount(query));
        return page;
    }

    @Override
    public Student selectById(Integer id) {
        return studentMapper.selectById(id);
    }

    @Override
    public List<Student> list() {
        return studentMapper.list();
    }

    @Override
    public void insert(Student entity) {
        Student exist = studentMapper.selectByUserName(entity.getUsername());
        if (exist != null && !exist.getId().equals(entity.getId())) {
            throw new CustomException("用户名已存在");
        }
        if (entity.getPassword() == null) {
            entity.setPassword(resetPassword);
        }
        if (entity.getStatus() == null) {
            entity.setStatus("启用");
        }
        studentMapper.insert(entity);
    }

    @Override
    public void updateById(Student entity) {
        Student exist = studentMapper.selectByUserName(entity.getUsername());
        if (exist != null && !exist.getId().equals(entity.getId())) {
            throw new CustomException("用户名已存在");
        }
        studentMapper.updateById(entity);
    }

    @Override
    public void removeByIds(List<Integer> ids) {
        studentMapper.removeByIds(ids);
    }

    @Override
    public CurrentUserDTO login(String username, String password) {
        Student student = studentMapper.selectByUserName(username);
        if (student == null || !student.getPassword().equals(password)) {
            throw new CustomException("用户名或密码错误");
        }
        if ("禁用".equals(student.getStatus())) {
            throw new CustomException("账号已禁用，请联系管理员");
        }
        CurrentUserDTO currentUserDTO = new CurrentUserDTO();
        BeanUtils.copyProperties(student, currentUserDTO);
        return currentUserDTO;
    }

    @Override
    public void register(JSONObject data) {
        Student student = new Student();
        student.setUsername(data.getString("username"));
        student.setNickname(data.getString("nickname"));
        student.setAvatarUrl(data.getString("avatarUrl"));
        student.setPassword(data.getString("password"));
        student.setStudentNo(data.getString("studentNo"));
        student.setClassName(data.getString("className"));
        student.setStatus("启用");
        insert(student);
    }

    @Override
    public void updateCurrentUserInfo(CurrentUserDTO currentUserDTO) {
        Student student = studentMapper.selectById(currentUserDTO.getId());
        student.setNickname(currentUserDTO.getNickname());
        student.setAvatarUrl(currentUserDTO.getAvatarUrl());
        student.setTel(currentUserDTO.getTel());
        student.setEmail(currentUserDTO.getEmail());
        studentMapper.updateById(student);
    }

    @Override
    public void updateCurrentUserPassword(UpdatePasswordDTO updatePassword) {
        Student student = studentMapper.selectById(CurrentUserThreadLocal.getCurrentUser().getId());
        if (!student.getPassword().equals(updatePassword.getOldPassword())) {
            throw new CustomException("旧密码不正确");
        }
        student.setPassword(updatePassword.getNewPassword());
        studentMapper.updateById(student);
    }

    @Override
    public void resetPassword(Integer id) {
        Student student = studentMapper.selectById(id);
        student.setPassword(resetPassword);
        studentMapper.updateById(student);
    }

    @Override
    public void retrievePassword(RetrievePasswordDTO retrievePasswordDTO) {
        Student student = studentMapper.selectByTel(retrievePasswordDTO.getTel());
        if (student == null) {
            throw new CustomException("手机号不存在");
        }
        student.setPassword(retrievePasswordDTO.getPassword());
        studentMapper.updateById(student);
    }
}
