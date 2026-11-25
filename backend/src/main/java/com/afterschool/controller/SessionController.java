package com.afterschool.controller;

import com.afterschool.common.LogOperation;
import com.afterschool.common.PageResult;
import com.afterschool.common.ParamUtil;
import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.entity.LessonAttendance;
import com.afterschool.entity.LessonSession;
import com.afterschool.service.SessionService;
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
 * 上课与考勤：登记上课、点名、确认课时。
 */
@RestController
@RequestMapping("/api/session")
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @GetMapping("/page")
    public R<PageResult<LessonSession>> page(@RequestParam(required = false) Integer page,
                                             @RequestParam(required = false) Integer size,
                                             @RequestParam(required = false) Long courseId,
                                             @RequestParam(required = false) Integer confirmed,
                                             @RequestParam(required = false) String term,
                                             @RequestParam(required = false) Long teacherId) {
        return R.ok(PageResult.of(sessionService.page(page, size, courseId, confirmed, term, teacherId)));
    }

    /** 登记一次上课（文档 5.3） */
    @PostMapping
    @RequireRole({"teacher", "admin"})
    @LogOperation(module = "上课与考勤", action = "登记上课")
    public R<LessonSession> create(@RequestBody Map<String, Object> body) {
        return R.ok(sessionService.create(ParamUtil.longVal(body.get("courseId")),
                ParamUtil.date(body.get("sessionDate")), ParamUtil.str(body.get("note"))));
    }

    /** 教师确认课时（文档 5.3），确认后才计入结算 */
    @PutMapping("/{id}/confirm")
    @RequireRole({"teacher", "admin"})
    @LogOperation(module = "上课与考勤", action = "确认课时")
    public R<Void> confirm(@PathVariable Long id) {
        sessionService.confirm(id);
        return R.ok();
    }

    /** 点名名单 */
    @GetMapping("/{id}/roster")
    public R<List<LessonAttendance>> roster(@PathVariable Long id) {
        return R.ok(sessionService.roster(id));
    }

    /** 提交点名 */
    @PostMapping("/{id}/checkin")
    @RequireRole({"teacher", "admin"})
    @LogOperation(module = "上课与考勤", action = "提交点名")
    @SuppressWarnings("unchecked")
    public R<Map<String, Object>> checkin(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object raw = body.get("items");
        List<Map<String, Object>> items = raw instanceof List ? (List<Map<String, Object>>) raw : null;
        return R.ok(sessionService.checkin(id, items, ParamUtil.intVal(body.get("attendance"))));
    }

    @GetMapping("/{id}")
    public R<LessonSession> detail(@PathVariable Long id) {
        return R.ok(sessionService.get(id));
    }
}
