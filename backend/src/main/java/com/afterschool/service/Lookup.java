package com.afterschool.service;

import com.afterschool.entity.AfterClassCourse;
import com.afterschool.entity.Student;
import com.afterschool.entity.SysUser;
import com.afterschool.mapper.AfterClassCourseMapper;
import com.afterschool.mapper.StudentMapper;
import com.afterschool.mapper.SysUserMapper;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 批量名称解析：列表页需要把 teacher_id / student_id 换成姓名，
 * 逐条查询会产生 N+1，这里统一按 ID 集合一次查完。
 */
@Component
public class Lookup {

    private final SysUserMapper userMapper;
    private final StudentMapper studentMapper;
    private final AfterClassCourseMapper courseMapper;

    public Lookup(SysUserMapper userMapper, StudentMapper studentMapper,
                  AfterClassCourseMapper courseMapper) {
        this.userMapper = userMapper;
        this.studentMapper = studentMapper;
        this.courseMapper = courseMapper;
    }

    private <K> List<K> distinct(Collection<K> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return ids.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
    }

    public Map<Long, SysUser> users(Collection<Long> ids) {
        List<Long> list = distinct(ids);
        if (list.isEmpty()) {
            return new HashMap<>();
        }
        return userMapper.selectBatchIds(list).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
    }

    public Map<Long, String> userNames(Collection<Long> ids) {
        Map<Long, String> m = new HashMap<>();
        users(ids).forEach((k, v) -> m.put(k, v.getRealName() == null ? v.getUsername() : v.getRealName()));
        return m;
    }

    public Map<Long, Student> students(Collection<Long> ids) {
        List<Long> list = distinct(ids);
        if (list.isEmpty()) {
            return new HashMap<>();
        }
        return studentMapper.selectBatchIds(list).stream()
                .collect(Collectors.toMap(Student::getId, s -> s, (a, b) -> a));
    }

    public Map<Long, AfterClassCourse> courses(Collection<Long> ids) {
        List<Long> list = distinct(ids);
        if (list.isEmpty()) {
            return new HashMap<>();
        }
        return courseMapper.selectBatchIds(list).stream()
                .collect(Collectors.toMap(AfterClassCourse::getId, c -> c, (a, b) -> a));
    }
}
