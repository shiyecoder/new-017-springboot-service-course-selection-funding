package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.common.UserContext;
import com.afterschool.entity.AfterClassCourse;
import com.afterschool.entity.Enrollment;
import com.afterschool.entity.Payment;
import com.afterschool.entity.Student;
import com.afterschool.entity.Subsidy;
import com.afterschool.mapper.AfterClassCourseMapper;
import com.afterschool.mapper.EnrollmentMapper;
import com.afterschool.mapper.PaymentMapper;
import com.afterschool.mapper.SubsidyMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 缴费：按选课门数生成账单，减免审核通过的学生按比例抵扣。
 * 需求文档 3.3：在线缴费按选课门数生成账单；3.4：减免审核通过后按比例退费。
 */
@Service
public class PaymentService {

    private final PaymentMapper paymentMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final AfterClassCourseMapper courseMapper;
    private final SubsidyMapper subsidyMapper;
    private final EnrollService enrollService;
    private final Lookup lookup;

    public PaymentService(PaymentMapper paymentMapper, EnrollmentMapper enrollmentMapper,
                          AfterClassCourseMapper courseMapper, SubsidyMapper subsidyMapper,
                          EnrollService enrollService, Lookup lookup) {
        this.paymentMapper = paymentMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.courseMapper = courseMapper;
        this.subsidyMapper = subsidyMapper;
        this.enrollService = enrollService;
        this.lookup = lookup;
    }

    /** 待缴账单预览：家长进入缴费页时先看要付多少、减免多少 */
    public Map<String, Object> bill(Long studentId) {
        enrollService.assertStudentMine(studentId);
        List<Enrollment> list = enrollmentMapper.selectList(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getStudentId, studentId)
                .eq(Enrollment::getWaitNo, 0)
                .eq(Enrollment::getPayStatus, 0));
        enrollService.fill(list);
        BigDecimal total = list.stream().map(Enrollment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ratio = approvedRatio(studentId);
        BigDecimal discount = total.multiply(ratio).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        Map<String, Object> data = new HashMap<>();
        data.put("items", list);
        data.put("total", total);
        data.put("discount", discount);
        data.put("payable", total.subtract(discount));
        data.put("subsidyRatio", ratio);
        return data;
    }

    /** 已审核通过的减免比例（同学生可能有多条，取最高） */
    private BigDecimal approvedRatio(Long studentId) {
        List<Subsidy> list = subsidyMapper.selectList(Wrappers.<Subsidy>lambdaQuery()
                .eq(Subsidy::getStudentId, studentId)
                .eq(Subsidy::getAuditStatus, 1)
                .eq(Subsidy::getValidTerm, CourseService.CURRENT_TERM_LABEL));
        return list.stream().map(Subsidy::getRatio).filter(Objects::nonNull)
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    @Transactional
    public Payment pay(Long studentId, List<Long> enrollmentIds, String payMethod) {
        if (studentId == null) {
            throw new BizException(400, "缺少学生");
        }
        enrollService.assertStudentMine(studentId);
        List<Enrollment> targets = new ArrayList<>();
        if (enrollmentIds != null && !enrollmentIds.isEmpty()) {
            targets = enrollmentMapper.selectBatchIds(enrollmentIds);
        } else {
            targets = enrollmentMapper.selectList(Wrappers.<Enrollment>lambdaQuery()
                    .eq(Enrollment::getStudentId, studentId)
                    .eq(Enrollment::getWaitNo, 0)
                    .eq(Enrollment::getPayStatus, 0));
        }
        targets = targets.stream()
                .filter(e -> Objects.equals(e.getStudentId(), studentId))
                .filter(e -> e.getWaitNo() != null && e.getWaitNo() == 0)
                .filter(e -> e.getPayStatus() != null && e.getPayStatus() == 0)
                .collect(Collectors.toList());
        if (targets.isEmpty()) {
            throw new BizException(400, "没有待缴费的选课记录");
        }
        BigDecimal total = targets.stream().map(Enrollment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ratio = approvedRatio(studentId);
        BigDecimal discount = total.multiply(ratio).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal payable = total.subtract(discount);

        Payment pay = new Payment();
        pay.setPayNo("PAY" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", System.currentTimeMillis() % 1000));
        pay.setParentId(UserContext.userId());
        pay.setStudentId(studentId);
        pay.setCourseCount(targets.size());
        pay.setAmount(payable);
        pay.setDiscountAmount(discount);
        pay.setRefundAmount(BigDecimal.ZERO);
        pay.setStatus(1);
        pay.setPayMethod(payMethod == null || payMethod.isBlank() ? "微信支付" : payMethod);
        pay.setPayTime(LocalDateTime.now());
        paymentMapper.insert(pay);

        for (Enrollment e : targets) {
            Enrollment upd = new Enrollment();
            upd.setId(e.getId());
            upd.setPaymentId(pay.getId());
            // 全额减免记为「已减免」，部分减免仍算已缴（金额已在账单里抵扣）
            upd.setPayStatus(ratio.compareTo(BigDecimal.valueOf(100)) >= 0 ? 2 : 1);
            enrollmentMapper.updateById(upd);
        }
        return pay;
    }

    public Page<Payment> page(Integer page, Integer size, String keyword, Integer status) {
        List<Long> studentIds = null;
        if (keyword != null && !keyword.isBlank()) {
            studentIds = lookup.students(enrollmentMapper.selectList(null).stream()
                    .map(Enrollment::getStudentId).collect(Collectors.toList()))
                    .values().stream()
                    .filter(s -> s.getName() != null && s.getName().contains(keyword))
                    .map(Student::getId).collect(Collectors.toList());
            if (studentIds.isEmpty()) {
                return new Page<>(1, 10);
            }
        }
        Page<Payment> p = paymentMapper.selectPage(Pages.of(page, size),
                Wrappers.<Payment>lambdaQuery()
                        .in(studentIds != null, Payment::getStudentId, studentIds)
                        .eq(status != null, Payment::getStatus, status)
                        .orderByDesc(Payment::getCreateTime));
        fill(p.getRecords());
        return p;
    }

    public List<Payment> listByStudent(Long studentId) {
        enrollService.assertStudentMine(studentId);
        List<Payment> list = paymentMapper.selectList(Wrappers.<Payment>lambdaQuery()
                .eq(Payment::getStudentId, studentId).orderByDesc(Payment::getCreateTime));
        fill(list);
        return list;
    }

    public void fill(List<Payment> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Long, Student> students = lookup.students(list.stream().map(Payment::getStudentId)
                .collect(Collectors.toList()));
        Map<Long, String> parents = lookup.userNames(students.values().stream()
                .map(Student::getParentId).collect(Collectors.toList()));
        for (Payment p : list) {
            Student s = students.get(p.getStudentId());
            if (s != null) {
                p.setStudentName(s.getName());
                p.setParentName(parents.get(s.getParentId()));
            }
        }
    }
}
