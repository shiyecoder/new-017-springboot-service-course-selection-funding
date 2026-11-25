package com.afterschool.controller;

import com.afterschool.common.LogOperation;
import com.afterschool.common.PageResult;
import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.entity.Student;
import com.afterschool.service.StudentService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生档案（教务端）。
 */
@RestController
@RequestMapping("/api/student")
@RequireRole({"admin"})
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/page")
    public R<PageResult<Student>> page(@RequestParam(required = false) Integer page,
                                       @RequestParam(required = false) Integer size,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String grade,
                                       @RequestParam(required = false) String className) {
        return R.ok(PageResult.of(studentService.page(page, size, keyword, grade, className)));
    }

    @GetMapping("/list")
    public R<List<Student>> list(@RequestParam(required = false) String grade) {
        return R.ok(studentService.listByGrade(grade));
    }

    @GetMapping("/{id}")
    public R<Student> detail(@PathVariable Long id) {
        return R.ok(studentService.get(id));
    }

    @PostMapping
    @LogOperation(module = "学生档案", action = "新增学生")
    public R<Student> create(@RequestBody Student body) {
        return R.ok(studentService.create(body));
    }

    @PutMapping("/{id}")
    @LogOperation(module = "学生档案", action = "修改学生")
    public R<Void> update(@PathVariable Long id, @RequestBody Student body) {
        studentService.update(id, body);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @LogOperation(module = "学生档案", action = "删除学生")
    public R<Void> delete(@PathVariable Long id) {
        studentService.delete(id);
        return R.ok();
    }
}
