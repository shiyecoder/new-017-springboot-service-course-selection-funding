package com.afterschool.controller;

import com.afterschool.common.LogOperation;
import com.afterschool.common.PageResult;
import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.entity.Settlement;
import com.afterschool.service.SettlementService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 经费结算：按教师汇总已确认课时，可导出 Excel。
 */
@RestController
@RequestMapping("/api/settlement")
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    /** 结算明细（文档 5.3）：按学期与教师筛 */
    @GetMapping("/list")
    public R<List<Settlement>> list(@RequestParam(required = false) String term,
                                    @RequestParam(required = false) Long teacherId) {
        Long tid = teacherId;
        if (tid == null && "teacher".equals(com.afterschool.common.UserContext.roleCode())) {
            tid = com.afterschool.common.UserContext.userId();
        }
        return R.ok(settlementService.listByTeacher(tid, term));
    }

    @GetMapping("/page")
    @RequireRole({"admin"})
    public R<PageResult<Settlement>> page(@RequestParam(required = false) Integer page,
                                          @RequestParam(required = false) Integer size,
                                          @RequestParam(required = false) String term,
                                          @RequestParam(required = false) Long teacherId,
                                          @RequestParam(required = false) Integer status) {
        return R.ok(PageResult.of(settlementService.page(page, size, term, teacherId, status)));
    }

    @PostMapping("/generate")
    @RequireRole({"admin"})
    @LogOperation(module = "经费结算", action = "生成本学期结算")
    public R<Map<String, Object>> generate(@RequestBody(required = false) Map<String, Object> body) {
        String term = body == null ? null : com.afterschool.common.ParamUtil.str(body.get("term"));
        return R.ok(settlementService.generate(term));
    }

    @PutMapping("/{id}/issue")
    @RequireRole({"admin"})
    @LogOperation(module = "经费结算", action = "标记已发放")
    public R<Void> issue(@PathVariable Long id) {
        settlementService.issue(id);
        return R.ok();
    }

    /** 导出 Excel（文档 3.3：结算表可导出） */
    @GetMapping("/export")
    @RequireRole({"admin"})
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String term) throws IOException {
        byte[] data = settlementService.export(term);
        String name = URLEncoder.encode("课后服务经费结算表.xlsx", StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + name)
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(data);
    }
}
