package com.afterschool.controller;

import com.afterschool.common.LogOperation;
import com.afterschool.common.ParamUtil;
import com.afterschool.common.PageResult;
import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.entity.AfterClassCourse;
import com.afterschool.service.CourseService;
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
import java.util.Map;

/**
 * 课程：家长端选课大厅、教师端我的课程、教务端课程管理与审核。
 */
@RestController
@RequestMapping("/api/course")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    /** 可选课程（文档 5.3）：按年级、类别筛，带名额余量 */
    @GetMapping("/list")
    public R<List<AfterClassCourse>> list(@RequestParam(required = false) String grade,
                                          @RequestParam(required = false) String category) {
        return R.ok(courseService.listForParent(grade, category));
    }

    /** 教务端分页 */
    @GetMapping("/page")
    @RequireRole({"admin"})
    public R<PageResult<AfterClassCourse>> page(@RequestParam(required = false) Integer page,
                                                @RequestParam(required = false) Integer size,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String category,
                                                @RequestParam(required = false) String gradeRange,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(required = false) String term) {
        return R.ok(PageResult.of(courseService.page(page, size, keyword, category, gradeRange, status, term)));
    }

    @GetMapping("/{id}")
    public R<AfterClassCourse> detail(@PathVariable Long id) {
        return R.ok(courseService.get(id));
    }

    @PostMapping
    @RequireRole({"admin", "teacher"})
    @LogOperation(module = "课程管理", action = "新建课程")
    public R<AfterClassCourse> create(@RequestBody AfterClassCourse body) {
        return R.ok(courseService.save(body, "admin".equals(com.afterschool.common.UserContext.roleCode())));
    }

    @PutMapping("/{id}")
    @RequireRole({"admin", "teacher"})
    @LogOperation(module = "课程管理", action = "修改课程")
    public R<AfterClassCourse> update(@PathVariable Long id, @RequestBody AfterClassCourse body) {
        body.setId(id);
        return R.ok(courseService.save(body, "admin".equals(com.afterschool.common.UserContext.roleCode())));
    }

    @PutMapping("/{id}/audit")
    @RequireRole({"admin"})
    @LogOperation(module = "课程管理", action = "审核课程")
    public R<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean pass = Boolean.parseBoolean(String.valueOf(body.get("pass")));
        courseService.audit(id, pass, ParamUtil.str(body.get("remark")));
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({"admin"})
    @LogOperation(module = "课程管理", action = "删除课程")
    public R<Void> delete(@PathVariable Long id) {
        courseService.delete(id);
        return R.ok();
    }

    /** 教师端：我的课程（含课时进度） */
    @GetMapping("/mine")
    @RequireRole({"teacher"})
    public R<List<Map<String, Object>>> mine() {
        return R.ok(courseService.myCourses(com.afterschool.common.UserContext.userId()));
    }
}
