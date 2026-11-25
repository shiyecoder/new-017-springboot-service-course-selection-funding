package com.afterschool.controller;

import com.afterschool.common.LogOperation;
import com.afterschool.common.PageResult;
import com.afterschool.common.ParamUtil;
import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.entity.Enrollment;
import com.afterschool.service.EnrollService;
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
 * 选课：选课、退课、候补补位、释放名额。
 */
@RestController
@RequestMapping("/api/enrollment")
public class EnrollController {

    private final EnrollService enrollService;

    public EnrollController(EnrollService enrollService) {
        this.enrollService = enrollService;
    }

    /** 选课（文档 5.3）：校验时段冲突与名额，满员自动转候补 */
    @PostMapping
    @RequireRole({"parent", "admin"})
    @LogOperation(module = "选课管理", action = "家长选课")
    public R<Enrollment> enroll(@RequestBody Map<String, Object> body) {
        Long courseId = ParamUtil.longVal(body.get("courseId"));
        Long studentId = ParamUtil.longVal(body.get("studentId"));
        return R.ok(enrollService.enroll(studentId, courseId));
    }

    /** 退课（文档 5.3） */
    @DeleteMapping("/{id}")
    @RequireRole({"parent", "admin"})
    @LogOperation(module = "选课管理", action = "退课")
    public R<Void> cancel(@PathVariable Long id) {
        boolean admin = "admin".equals(com.afterschool.common.UserContext.roleCode());
        enrollService.cancel(id, admin);
        return R.ok();
    }

    /** 管理端分页 */
    @GetMapping("/page")
    @RequireRole({"admin"})
    public R<PageResult<Enrollment>> page(@RequestParam(required = false) Integer page,
                                          @RequestParam(required = false) Integer size,
                                          @RequestParam(required = false) Long courseId,
                                          @RequestParam(required = false) Integer payStatus,
                                          @RequestParam(required = false) String studentName,
                                          @RequestParam(required = false) String term) {
        return R.ok(PageResult.of(enrollService.page(page, size, courseId, payStatus, studentName, term)));
    }

    /** 家长端：某个孩子的选课 */
    @GetMapping("/student/{studentId}")
    public R<List<Enrollment>> byStudent(@PathVariable Long studentId) {
        return R.ok(enrollService.listByStudent(studentId));
    }

    /** 教师端：课程名单 */
    @GetMapping("/course/{courseId}")
    @RequireRole({"admin", "teacher"})
    public R<List<Enrollment>> byCourse(@PathVariable Long courseId) {
        return R.ok(enrollService.listByCourse(courseId));
    }

    /** 管理端释放名额（未缴费的选课作废，候补自动补位） */
    @PutMapping("/{id}/release")
    @RequireRole({"admin"})
    @LogOperation(module = "选课管理", action = "释放名额")
    public R<Void> release(@PathVariable Long id) {
        enrollService.release(id);
        return R.ok();
    }
}
