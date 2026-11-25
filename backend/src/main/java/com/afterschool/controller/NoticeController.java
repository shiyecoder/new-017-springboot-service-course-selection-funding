package com.afterschool.controller;

import com.afterschool.common.LogOperation;
import com.afterschool.common.PageResult;
import com.afterschool.common.ParamUtil;
import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.common.UserContext;
import com.afterschool.entity.SysNotice;
import com.afterschool.service.NoticeService;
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
 * 公告：各端只看到已发布且面向自己角色的公告。
 */
@RestController
@RequestMapping("/api/notice")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    /** 公告列表（文档 5.2） */
    @GetMapping("/list")
    public R<List<SysNotice>> list(@RequestParam(required = false) Integer limit) {
        return R.ok(noticeService.visible(UserContext.roleCode()));
    }

    @GetMapping("/page")
    @RequireRole({"admin"})
    public R<PageResult<SysNotice>> page(@RequestParam(required = false) Integer page,
                                         @RequestParam(required = false) Integer size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer status) {
        return R.ok(PageResult.of(noticeService.page(page, size, keyword, status)));
    }

    @GetMapping("/{id}")
    public R<SysNotice> detail(@PathVariable Long id) {
        return R.ok(noticeService.get(id));
    }

    @PostMapping
    @RequireRole({"admin"})
    @LogOperation(module = "公告管理", action = "发布公告")
    public R<SysNotice> create(@RequestBody SysNotice body) {
        body.setId(null);
        return R.ok(noticeService.save(body));
    }

    @PutMapping("/{id}")
    @RequireRole({"admin"})
    @LogOperation(module = "公告管理", action = "修改公告")
    public R<SysNotice> update(@PathVariable Long id, @RequestBody SysNotice body) {
        body.setId(id);
        return R.ok(noticeService.save(body));
    }

    @PutMapping("/{id}/status")
    @RequireRole({"admin"})
    @LogOperation(module = "公告管理", action = "上下线公告")
    public R<Void> status(@PathVariable Long id, @RequestBody java.util.Map<String, Object> body) {
        noticeService.changeStatus(id, ParamUtil.intVal(body.get("status")));
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({"admin"})
    @LogOperation(module = "公告管理", action = "删除公告")
    public R<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        return R.ok();
    }
}
