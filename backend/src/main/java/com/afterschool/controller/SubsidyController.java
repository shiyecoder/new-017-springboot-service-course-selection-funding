package com.afterschool.controller;

import com.afterschool.common.LogOperation;
import com.afterschool.common.PageResult;
import com.afterschool.common.ParamUtil;
import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.entity.Subsidy;
import com.afterschool.service.SubsidyService;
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
 * 减免：家长申请、教务审核。
 */
@RestController
@RequestMapping("/api/subsidy")
public class SubsidyController {

    private final SubsidyService subsidyService;

    public SubsidyController(SubsidyService subsidyService) {
        this.subsidyService = subsidyService;
    }

    @GetMapping("/page")
    @RequireRole({"admin"})
    public R<PageResult<Subsidy>> page(@RequestParam(required = false) Integer page,
                                       @RequestParam(required = false) Integer size,
                                       @RequestParam(required = false) Integer status,
                                       @RequestParam(required = false) String type,
                                       @RequestParam(required = false) String term,
                                       @RequestParam(required = false) String keyword) {
        return R.ok(PageResult.of(subsidyService.page(page, size, status, type, term, keyword)));
    }

    /** 申请减免（文档 5.3） */
    @PostMapping
    @RequireRole({"parent", "admin"})
    @LogOperation(module = "减免审核", action = "提交减免申请")
    public R<Subsidy> apply(@RequestBody Map<String, Object> body) {
        return R.ok(subsidyService.apply(ParamUtil.longVal(body.get("studentId")),
                ParamUtil.str(body.get("subsidyType")), ParamUtil.decimal(body.get("ratio")),
                ParamUtil.str(body.get("proofFile")), ParamUtil.str(body.get("validTerm"))));
    }

    /** 审核减免（文档 5.3） */
    @PutMapping("/{id}/audit")
    @RequireRole({"admin"})
    @LogOperation(module = "减免审核", action = "审核减免申请")
    public R<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean pass = Boolean.parseBoolean(String.valueOf(body.get("pass")));
        subsidyService.audit(id, pass, ParamUtil.str(body.get("remark")));
        return R.ok();
    }

    @GetMapping("/student/{studentId}")
    public R<List<Subsidy>> byStudent(@PathVariable Long studentId) {
        return R.ok(subsidyService.listByStudent(studentId));
    }
}
