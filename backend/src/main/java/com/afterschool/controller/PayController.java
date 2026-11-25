package com.afterschool.controller;

import com.afterschool.common.LogOperation;
import com.afterschool.common.PageResult;
import com.afterschool.common.ParamUtil;
import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.entity.Payment;
import com.afterschool.service.PaymentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 缴费：账单预览、合并支付、缴费记录。
 */
@RestController
@RequestMapping("/api/pay")
public class PayController {

    private final PaymentService paymentService;

    public PayController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** 待缴账单（含减免抵扣） */
    @GetMapping("/bill")
    @RequireRole({"parent"})
    public R<Map<String, Object>> bill(@RequestParam Long studentId) {
        return R.ok(paymentService.bill(studentId));
    }

    /** 缴费（文档 5.3）：传 enrollmentIds 则只付这些课，不传则付全部未缴 */
    @PostMapping
    @RequireRole({"parent", "admin"})
    @LogOperation(module = "缴费", action = "在线缴费")
    public R<Payment> pay(@RequestBody Map<String, Object> body) {
        Long studentId = ParamUtil.longVal(body.get("studentId"));
        List<Long> ids = new ArrayList<>();
        Object raw = body.get("enrollmentIds");
        if (raw instanceof List<?>) {
            for (Object o : (List<?>) raw) {
                Long v = ParamUtil.longVal(o);
                if (v != null) {
                    ids.add(v);
                }
            }
        }
        return R.ok(paymentService.pay(studentId, ids, ParamUtil.str(body.get("payMethod"))));
    }

    @GetMapping("/page")
    @RequireRole({"admin"})
    public R<PageResult<Payment>> page(@RequestParam(required = false) Integer page,
                                       @RequestParam(required = false) Integer size,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) Integer status) {
        return R.ok(PageResult.of(paymentService.page(page, size, keyword, status)));
    }

    @GetMapping("/student/{studentId}")
    public R<List<Payment>> byStudent(@PathVariable Long studentId) {
        return R.ok(paymentService.listByStudent(studentId));
    }
}
