package com.afterschool.service;

import com.afterschool.entity.AfterClassCourse;
import com.afterschool.entity.Enrollment;
import com.afterschool.entity.LessonSession;
import com.afterschool.entity.Payment;
import com.afterschool.entity.Subsidy;
import com.afterschool.entity.Settlement;
import com.afterschool.mapper.AfterClassCourseMapper;
import com.afterschool.mapper.EnrollmentMapper;
import com.afterschool.mapper.LessonSessionMapper;
import com.afterschool.mapper.PaymentMapper;
import com.afterschool.mapper.SettlementMapper;
import com.afterschool.mapper.StatsMapper;
import com.afterschool.mapper.SubsidyMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 看板数据：顶部指标 + 6 个图表 + 待办提醒。
 * 口径写死在 SQL 里，保证页面数字与数据库一致，方便答辩时逐条对账。
 */
@Service
public class StatsService {

    private final StatsMapper statsMapper;
    private final AfterClassCourseMapper courseMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final LessonSessionMapper sessionMapper;
    private final SubsidyMapper subsidyMapper;
    private final PaymentMapper paymentMapper;
    private final SettlementMapper settlementMapper;
    private final CourseService courseService;

    public StatsService(StatsMapper statsMapper, AfterClassCourseMapper courseMapper,
                        EnrollmentMapper enrollmentMapper, LessonSessionMapper sessionMapper,
                        SubsidyMapper subsidyMapper, PaymentMapper paymentMapper,
                        SettlementMapper settlementMapper, CourseService courseService) {
        this.statsMapper = statsMapper;
        this.courseMapper = courseMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.sessionMapper = sessionMapper;
        this.subsidyMapper = subsidyMapper;
        this.paymentMapper = paymentMapper;
        this.settlementMapper = settlementMapper;
        this.courseService = courseService;
    }

    /** 顶部四个指标 + 待办数量 */
    public Map<String, Object> overview() {
        Map<String, Object> m = new LinkedHashMap<>();
        Long courses = courseMapper.selectCount(Wrappers.<AfterClassCourse>lambdaQuery()
                .eq(AfterClassCourse::getTerm, CourseService.CURRENT_TERM)
                .in(AfterClassCourse::getStatus, 1, 2, 3));
        Long enrolls = enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                .ne(Enrollment::getPayStatus, 3));
        List<Payment> pays = paymentMapper.selectList(Wrappers.<Payment>lambdaQuery()
                .eq(Payment::getStatus, 1));
        BigDecimal paid = pays.stream().map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Long subsidies = subsidyMapper.selectCount(Wrappers.<Subsidy>lambdaQuery()
                .eq(Subsidy::getAuditStatus, 1));

        m.put("courseCount", courses);
        m.put("enrollCount", enrolls);
        m.put("paidAmount", paid);
        m.put("subsidyCount", subsidies);
        m.put("pendingSubsidy", subsidyMapper.selectCount(Wrappers.<Subsidy>lambdaQuery()
                .eq(Subsidy::getAuditStatus, 0)));
        m.put("pendingCourse", courseMapper.selectCount(Wrappers.<AfterClassCourse>lambdaQuery()
                .eq(AfterClassCourse::getStatus, 0)));
        m.put("pendingSession", sessionMapper.selectCount(Wrappers.<LessonSession>lambdaQuery()
                .eq(LessonSession::getConfirmed, 0)));
        m.put("waitCount", enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                .gt(Enrollment::getWaitNo, 0)));
        m.put("refundCount", enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getPayStatus, 3)));
        Long totalLessons = settlementMapper.selectList(Wrappers.<Settlement>lambdaQuery()
                        .eq(Settlement::getTerm, CourseService.CURRENT_TERM_LABEL))
                .stream().map(Settlement::getActualLessons).filter(java.util.Objects::nonNull)
                .mapToLong(Integer::longValue).sum();
        m.put("confirmedLessons", totalLessons);
        return m;
    }

    /** 看板 6 张图，一次取回，前端只做渲染 */
    public Map<String, Object> charts() {
        Map<String, Object> m = new HashMap<>();
        m.put("trend", statsMapper.enrollTrend());
        m.put("category", statsMapper.categoryEnroll());
        m.put("payStatus", statsMapper.payStatusDist());
        m.put("teacherLessons", statsMapper.teacherLessons());
        m.put("weekday", statsMapper.weekdaySessions());
        m.put("capacity", statsMapper.capacityUsage());
        m.put("subsidy", statsMapper.subsidyDist());
        return m;
    }

    /** 教师端工作台：在授课程、选课学生、已确认课时、待结算金额 */
    public Map<String, Object> teacherDashboard(Long teacherId) {
        Map<String, Object> m = new LinkedHashMap<>();
        // 与「我的课程」同口径：本学期本人所有课程（含待审的），数字才对得上
        List<AfterClassCourse> myCourses = courseMapper.selectList(Wrappers.<AfterClassCourse>lambdaQuery()
                .eq(AfterClassCourse::getTeacherId, teacherId)
                .eq(AfterClassCourse::getTerm, CourseService.CURRENT_TERM));
        int students = 0;
        int confirmed = 0;
        for (AfterClassCourse c : myCourses) {
            Long cnt = enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                    .eq(Enrollment::getCourseId, c.getId())
                    .eq(Enrollment::getWaitNo, 0)
                    .ne(Enrollment::getPayStatus, 3));
            students += cnt == null ? 0 : cnt.intValue();
            Long conf = sessionMapper.selectCount(Wrappers.<LessonSession>lambdaQuery()
                    .eq(LessonSession::getCourseId, c.getId())
                    .eq(LessonSession::getConfirmed, 1));
            confirmed += conf == null ? 0 : conf.intValue();
        }
        BigDecimal settle = settlementMapper.selectList(Wrappers.<Settlement>lambdaQuery()
                        .eq(Settlement::getTeacherId, teacherId)
                        .eq(Settlement::getTerm, CourseService.CURRENT_TERM_LABEL))
                .stream().map(Settlement::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        m.put("courseCount", myCourses.size());
        m.put("studentCount", students);
        m.put("confirmedLessons", confirmed);
        m.put("settleAmount", settle);
        m.put("progress", statsMapper.teacherCourseProgress(teacherId, CourseService.CURRENT_TERM));

        // 待确认课时：补齐课程名与应到人数，前端不必再逐条查课程
        Map<Long, String> courseNames = new HashMap<>();
        for (AfterClassCourse c : myCourses) {
            courseNames.put(c.getId(), c.getName());
        }
        List<LessonSession> pending = sessionMapper.selectList(Wrappers.<LessonSession>lambdaQuery()
                .eq(LessonSession::getConfirmed, 0)
                .in(LessonSession::getCourseId, myCourses.isEmpty() ? List.of(-1)
                        : myCourses.stream().map(AfterClassCourse::getId).collect(java.util.stream.Collectors.toList()))
                .orderByDesc(LessonSession::getSessionDate).last("limit 5"));
        for (LessonSession one : pending) {
            one.setCourseName(courseNames.get(one.getCourseId()));
            Long cnt = enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                    .eq(Enrollment::getCourseId, one.getCourseId())
                    .eq(Enrollment::getWaitNo, 0)
                    .ne(Enrollment::getPayStatus, 3));
            one.setShouldAttend(cnt == null ? 0 : cnt.intValue());
        }
        m.put("pendingSessions", pending);
        return m;
    }
}
