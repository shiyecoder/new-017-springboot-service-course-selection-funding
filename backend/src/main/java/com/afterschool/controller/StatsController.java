package com.afterschool.controller;

import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.common.UserContext;
import com.afterschool.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 看板：教务端 6 张图 + 教师端工作台。
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    @RequireRole({"admin"})
    public R<Map<String, Object>> overview() {
        return R.ok(statsService.overview());
    }

    @GetMapping("/charts")
    @RequireRole({"admin"})
    public R<Map<String, Object>> charts() {
        return R.ok(statsService.charts());
    }

    @GetMapping("/teacher")
    @RequireRole({"teacher"})
    public R<Map<String, Object>> teacher() {
        return R.ok(statsService.teacherDashboard(UserContext.userId()));
    }
}
