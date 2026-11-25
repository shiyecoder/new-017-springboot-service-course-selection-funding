package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.common.UserContext;
import com.afterschool.entity.AfterClassCourse;
import com.afterschool.entity.Enrollment;
import com.afterschool.entity.Payment;
import com.afterschool.entity.Student;
import com.afterschool.entity.Subsidy;
import com.afterschool.mapper.EnrollmentMapper;
import com.afterschool.mapper.PaymentMapper;
import com.afterschool.mapper.SubsidyMapper;
import com.afterschool.mapper.AfterClassCourseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 选课：核心校验都在这里。
 * 规则（需求文档 3.4）：
 * 1) 同一学生同一时段（星期 + 时段）只能选一门 → 冲突直接拦下；
 * 2) 名额满 → 进入候补队列，有人退课自动补位；
 * 3) 退课后剩余候补位次前移。
 */
@Service
public class EnrollService {

    private final EnrollmentMapper enrollmentMapper;
    private final AfterClassCourseMapper courseMapper;
    private final PaymentMapper paymentMapper;
    private final SubsidyMapper subsidyMapper;
    private final CourseService courseService;
    private final Lookup lookup;

    public EnrollService(EnrollmentMapper enrollmentMapper, AfterClassCourseMapper courseMapper,
                         PaymentMapper paymentMapper, SubsidyMapper subsidyMapper,
                         CourseService courseService, Lookup lookup) {
        this.enrollmentMapper = enrollmentMapper;
        this.courseMapper = courseMapper;
        this.paymentMapper = paymentMapper;
        this.subsidyMapper = subsidyMapper;
        this.courseService = courseService;
        this.lookup = lookup;
    }

    /** 管理端分页：按课程、缴费状态、学生姓名筛 */
    public Page<Enrollment> page(Integer page, Integer size, Long courseId, Integer payStatus,
                                 String studentName, String term) {
        List<Long> studentIds = null;
        if (studentName != null && !studentName.isBlank()) {
            studentIds = lookup.students(enrollmentMapper.selectList(null).stream()
                    .map(Enrollment::getStudentId).collect(Collectors.toList()))
                    .values().stream()
                    .filter(s -> s.getName() != null && s.getName().contains(studentName))
                    .map(Student::getId).collect(Collectors.toList());
            if (studentIds.isEmpty()) {
                return new Page<>(1, 10);
            }
        }
        List<Long> courseIds = null;
        if (term != null && !term.isBlank()) {
            courseIds = courseMapper.selectList(Wrappers.<AfterClassCourse>lambdaQuery()
                    .eq(AfterClassCourse::getTerm, term))
                    .stream().map(AfterClassCourse::getId).collect(Collectors.toList());
            if (courseIds.isEmpty()) {
                return new Page<>(1, 10);
            }
        }
        Page<Enrollment> p = enrollmentMapper.selectPage(Pages.of(page, size),
                Wrappers.<Enrollment>lambdaQuery()
                        .eq(courseId != null, Enrollment::getCourseId, courseId)
                        .eq(payStatus != null, Enrollment::getPayStatus, payStatus)
                        .in(studentIds != null, Enrollment::getStudentId, studentIds)
                        .in(courseIds != null, Enrollment::getCourseId, courseIds)
                        .orderByDesc(Enrollment::getEnrollTime));
        fill(p.getRecords());
        return p;
    }

    public void fill(List<Enrollment> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Long, Student> students = lookup.students(list.stream().map(Enrollment::getStudentId)
                .collect(Collectors.toList()));
        Map<Long, AfterClassCourse> courses = lookup.courses(list.stream().map(Enrollment::getCourseId)
                .collect(Collectors.toList()));
        Map<Long, String> teachers = lookup.userNames(courses.values().stream()
                .map(AfterClassCourse::getTeacherId).collect(Collectors.toList()));
        Map<Long, String> parents = lookup.userNames(students.values().stream()
                .map(Student::getParentId).collect(Collectors.toList()));
        for (Enrollment e : list) {
            Student s = students.get(e.getStudentId());
            AfterClassCourse c = courses.get(e.getCourseId());
            if (s != null) {
                e.setStudentName(s.getName());
                e.setGrade(s.getGrade());
                e.setParentName(parents.get(s.getParentId()));
            }
            if (c != null) {
                e.setCourseName(c.getName());
                e.setWeekday(c.getWeekday());
                e.setTimeSlot(c.getTimeSlot());
                e.setTeacherName(teachers.get(c.getTeacherId()));
            }
        }
    }

    /** 家长端：某个孩子的选课列表（含候补与已退，便于展示状态） */
    public List<Enrollment> listByStudent(Long studentId) {
        assertStudentMine(studentId);
        List<Enrollment> list = enrollmentMapper.selectList(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getStudentId, studentId)
                .orderByDesc(Enrollment::getEnrollTime));
        fill(list);
        return list;
    }

    /** 教师端：我课程下的选课名单 */
    public List<Enrollment> listByCourse(Long courseId) {
        List<Enrollment> list = enrollmentMapper.selectList(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getCourseId, courseId)
                .eq(Enrollment::getWaitNo, 0)
                .ne(Enrollment::getPayStatus, 3)
                .orderByAsc(Enrollment::getStudentId));
        fill(list);
        return list;
    }

    @Transactional
    public Enrollment enroll(Long studentId, Long courseId) {
        if (studentId == null || courseId == null) {
            throw new BizException(400, "请选择学生与课程");
        }
        assertStudentMine(studentId);
        AfterClassCourse course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BizException(404, "课程不存在");
        }
        if (course.getStatus() == null || (course.getStatus() != 1 && course.getStatus() != 2)) {
            throw new BizException(400, "该课程当前不可选（待审或已结课）");
        }
        Student student = lookup.students(List.of(studentId)).get(studentId);
        if (student == null) {
            throw new BizException(404, "学生不存在");
        }
        if (!CourseService.gradeMatch(course.getGradeRange(), student.getGrade())) {
            throw new BizException(400, "该课程不面向" + student.getGrade() + "，请选择适用年级内的课程");
        }

        List<Enrollment> mine = enrollmentMapper.selectList(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getStudentId, studentId)
                .ne(Enrollment::getPayStatus, 3));
        // 1) 同一时段冲突校验：星期与时段的组合相同即视为冲突
        for (Enrollment e : mine) {
            AfterClassCourse c = courseMapper.selectById(e.getCourseId());
            if (c == null) {
                continue;
            }
            boolean sameSlot = Objects.equals(c.getWeekday(), course.getWeekday())
                    && Objects.equals(c.getTimeSlot(), course.getTimeSlot());
            if (sameSlot) {
                throw new BizException(400, "时间冲突：已选「" + c.getName() + "」（周"
                        + weekdayName(c.getWeekday()) + " " + c.getTimeSlot() + "），同一时段只能选一门");
            }
            if (Objects.equals(e.getCourseId(), courseId)) {
                throw new BizException(400, "该学生已选过这门课");
            }
        }
        if (mine.size() >= 4) {
            throw new BizException(400, "同一学生本学期最多选 4 门课后服务课程");
        }

        // 2) 名额判断：有空位就是正式选课，否则排队候补
        Long filled = enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getCourseId, courseId)
                .eq(Enrollment::getWaitNo, 0)
                .ne(Enrollment::getPayStatus, 3));
        int waitNo = 0;
        if (filled != null && filled >= course.getCapacity()) {
            Long waiting = enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                    .eq(Enrollment::getCourseId, courseId).gt(Enrollment::getWaitNo, 0));
            waitNo = (waiting == null ? 0 : waiting.intValue()) + 1;
        }

        BigDecimal amount = course.getFeePerLesson()
                .multiply(BigDecimal.valueOf(course.getTotalLessons()));

        // 退过的课重新选：复用原记录，避免撞唯一索引
        Enrollment exist = enrollmentMapper.selectOne(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getCourseId, courseId)
                .eq(Enrollment::getStudentId, studentId).last("limit 1"));
        if (exist != null) {
            Enrollment upd = new Enrollment();
            upd.setId(exist.getId());
            upd.setPayStatus(0);
            upd.setWaitNo(waitNo);
            upd.setAmount(amount);
            upd.setPaymentId(null);
            upd.setEnrollTime(LocalDateTime.now());
            upd.setClassName(student.getClassName());
            enrollmentMapper.updateById(upd);
        } else {
            Enrollment e = new Enrollment();
            e.setEnrollNo("XK" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                    + String.format("%03d", (System.currentTimeMillis() % 1000)));
            e.setCourseId(courseId);
            e.setStudentId(studentId);
            e.setClassName(student.getClassName());
            e.setPayStatus(0);
            e.setAmount(amount);
            e.setWaitNo(waitNo);
            e.setEnrollTime(LocalDateTime.now());
            enrollmentMapper.insert(e);
            exist = e;
        }
        courseService.refreshStatus(courseId);
        return exist;
    }

    /**
     * 退课：已缴费的同步写退费金额，随后把候补第一位补上来。
     */
    @Transactional
    public void cancel(Long id, boolean admin) {
        Enrollment db = enrollmentMapper.selectById(id);
        if (db == null) {
            throw new BizException(404, "选课记录不存在");
        }
        if (!admin) {
            assertStudentMine(db.getStudentId());
        }
        if (db.getPayStatus() != null && db.getPayStatus() == 3) {
            throw new BizException(400, "该记录已退课");
        }
        Enrollment upd = new Enrollment();
        upd.setId(id);
        upd.setPayStatus(3);
        upd.setWaitNo(0);
        enrollmentMapper.updateById(upd);

        if (db.getPaymentId() != null) {
            Payment pay = paymentMapper.selectById(db.getPaymentId());
            if (pay != null) {
                Payment p = new Payment();
                p.setId(pay.getId());
                BigDecimal refund = (pay.getRefundAmount() == null ? BigDecimal.ZERO : pay.getRefundAmount())
                        .add(db.getAmount() == null ? BigDecimal.ZERO : db.getAmount());
                p.setRefundAmount(refund);
                p.setStatus(2);
                paymentMapper.updateById(p);
            }
        }
        promote(db.getCourseId());
        courseService.refreshStatus(db.getCourseId());
    }

    /** 管理端释放名额：未缴费且已过选课截止的选课直接作废 */
    @Transactional
    public void release(Long id) {
        Enrollment db = enrollmentMapper.selectById(id);
        if (db == null) {
            throw new BizException(404, "选课记录不存在");
        }
        if (db.getPayStatus() != null && db.getPayStatus() == 1) {
            throw new BizException(400, "已缴费的选课不能直接释放，请走退课流程");
        }
        cancel(id, true);
    }

    /** 候补补位：把该课程候补第一位转正，其余位次前移 */
    @Transactional
    public void promote(Long courseId) {
        List<Enrollment> waits = enrollmentMapper.selectList(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getCourseId, courseId)
                .gt(Enrollment::getWaitNo, 0)
                .orderByAsc(Enrollment::getWaitNo));
        if (waits.isEmpty()) {
            return;
        }
        AfterClassCourse course = courseMapper.selectById(courseId);
        Long filled = enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getCourseId, courseId)
                .eq(Enrollment::getWaitNo, 0)
                .ne(Enrollment::getPayStatus, 3));
        if (course != null && filled != null && filled < course.getCapacity()) {
            Enrollment first = waits.get(0);
            Enrollment upd = new Enrollment();
            upd.setId(first.getId());
            upd.setWaitNo(0);
            enrollmentMapper.updateById(upd);
            waits.remove(0);
        }
        int idx = 1;
        for (Enrollment w : waits) {
            Enrollment upd = new Enrollment();
            upd.setId(w.getId());
            upd.setWaitNo(idx++);
            enrollmentMapper.updateById(upd);
        }
    }

    /** 家长只能操作自己孩子的记录（防越权） */
    public void assertStudentMine(Long studentId) {
        String role = UserContext.roleCode();
        if (!"parent".equals(role)) {
            return;
        }
        Student s = lookup.students(List.of(studentId)).get(studentId);
        if (s == null || !Objects.equals(s.getParentId(), UserContext.userId())) {
            throw new BizException(403, "只能查看和操作自己孩子的选课");
        }
    }

    public static String weekdayName(Integer wd) {
        String[] names = {"", "一", "二", "三", "四", "五", "六", "日"};
        return wd == null || wd < 1 || wd > 7 ? "?" : names[wd];
    }
}
