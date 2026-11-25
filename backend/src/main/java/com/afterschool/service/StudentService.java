package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.entity.Enrollment;
import com.afterschool.entity.Student;
import com.afterschool.entity.SysUser;
import com.afterschool.mapper.EnrollmentMapper;
import com.afterschool.mapper.StudentMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 学生档案：选课、点名、减免都以学生为主体。
 */
@Service
public class StudentService {

    private final StudentMapper studentMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final Lookup lookup;

    public StudentService(StudentMapper studentMapper, EnrollmentMapper enrollmentMapper, Lookup lookup) {
        this.studentMapper = studentMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.lookup = lookup;
    }

    public Page<Student> page(Integer page, Integer size, String keyword, String grade, String className) {
        Page<Student> p = studentMapper.selectPage(Pages.of(page, size), Wrappers.<Student>lambdaQuery()
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(Student::getName, keyword).or().like(Student::getStudentNo, keyword))
                .eq(grade != null && !grade.isBlank(), Student::getGrade, grade)
                .eq(className != null && !className.isBlank(), Student::getClassName, className)
                .orderByAsc(Student::getGrade).orderByAsc(Student::getClassName).orderByAsc(Student::getId));
        fill(p.getRecords());
        return p;
    }

    public void fill(List<Student> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Long, SysUser> users = lookup.users(list.stream().map(Student::getParentId)
                .collect(Collectors.toList()));
        for (Student s : list) {
            SysUser u = users.get(s.getParentId());
            if (u != null) {
                s.setParentName(u.getRealName());
                s.setParentPhone(u.getPhone());
            }
        }
    }

    public Student get(Long id) {
        Student s = studentMapper.selectById(id);
        if (s == null) {
            throw new BizException(404, "学生不存在");
        }
        fill(List.of(s));
        return s;
    }

    @Transactional
    public Student create(Student body) {
        if (body.getName() == null || body.getName().isBlank()) {
            throw new BizException(400, "学生姓名不能为空");
        }
        if (body.getStudentNo() == null || body.getStudentNo().isBlank()) {
            long seq = studentMapper.selectCount(null) + 1;
            body.setStudentNo(String.format("2026%05d", seq));
        }
        if (studentMapper.selectCount(Wrappers.<Student>lambdaQuery()
                .eq(Student::getStudentNo, body.getStudentNo())) > 0) {
            throw new BizException(400, "学号已存在：" + body.getStudentNo());
        }
        body.setId(null);
        body.setStatus(1);
        studentMapper.insert(body);
        return get(body.getId());
    }

    @Transactional
    public void update(Long id, Student body) {
        Student db = studentMapper.selectById(id);
        if (db == null) {
            throw new BizException(404, "学生不存在");
        }
        body.setId(id);
        body.setStudentNo(db.getStudentNo());
        studentMapper.updateById(body);
    }

    /** 有选课记录的学生不允许直接删除，避免选课/点名数据悬空 */
    @Transactional
    public void delete(Long id) {
        Long cnt = enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getStudentId, id).ne(Enrollment::getPayStatus, 3));
        if (cnt != null && cnt > 0) {
            throw new BizException(400, "该学生存在有效选课记录，请先退课再删除");
        }
        studentMapper.deleteById(id);
    }

    public List<Student> listByGrade(String grade) {
        return studentMapper.selectList(Wrappers.<Student>lambdaQuery()
                .eq(grade != null && !grade.isBlank(), Student::getGrade, grade)
                .eq(Student::getStatus, 1).orderByAsc(Student::getClassName));
    }
}
