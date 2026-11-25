package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.common.UserContext;
import com.afterschool.entity.AfterClassCourse;
import com.afterschool.entity.Enrollment;
import com.afterschool.entity.LessonAttendance;
import com.afterschool.entity.LessonSession;
import com.afterschool.mapper.AfterClassCourseMapper;
import com.afterschool.mapper.EnrollmentMapper;
import com.afterschool.mapper.LessonAttendanceMapper;
import com.afterschool.mapper.LessonSessionMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 上课与考勤：教师登记上课 → 点名 → 确认课时，确认后才计入结算。
 * 状态机：登记（confirmed=0）→ 教师确认（confirmed=1）→ 计入 settlement。
 */
@Service
public class SessionService {

    private final LessonSessionMapper sessionMapper;
    private final LessonAttendanceMapper attendanceMapper;
    private final AfterClassCourseMapper courseMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final Lookup lookup;

    public SessionService(LessonSessionMapper sessionMapper, LessonAttendanceMapper attendanceMapper,
                          AfterClassCourseMapper courseMapper, EnrollmentMapper enrollmentMapper,
                          Lookup lookup) {
        this.sessionMapper = sessionMapper;
        this.attendanceMapper = attendanceMapper;
        this.courseMapper = courseMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.lookup = lookup;
    }

    public Page<LessonSession> page(Integer page, Integer size, Long courseId, Integer confirmed,
                                    String term, Long teacherId) {
        List<Long> courseIds = null;
        if (term != null && !term.isBlank() || teacherId != null) {
            courseIds = courseMapper.selectList(Wrappers.<AfterClassCourse>lambdaQuery()
                            .eq(term != null && !term.isBlank(), AfterClassCourse::getTerm, term)
                            .eq(teacherId != null, AfterClassCourse::getTeacherId, teacherId))
                    .stream().map(AfterClassCourse::getId).collect(Collectors.toList());
            if (courseIds.isEmpty()) {
                return new Page<>(1, 10);
            }
        }
        Page<LessonSession> p = sessionMapper.selectPage(Pages.of(page, size),
                Wrappers.<LessonSession>lambdaQuery()
                        .eq(courseId != null, LessonSession::getCourseId, courseId)
                        .eq(confirmed != null, LessonSession::getConfirmed, confirmed)
                        .in(courseIds != null, LessonSession::getCourseId, courseIds)
                        .orderByDesc(LessonSession::getSessionDate).orderByDesc(LessonSession::getSeq));
        fill(p.getRecords());
        return p;
    }

    public void fill(List<LessonSession> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Long, AfterClassCourse> courses = lookup.courses(list.stream().map(LessonSession::getCourseId)
                .collect(Collectors.toList()));
        Map<Long, String> teachers = lookup.userNames(courses.values().stream()
                .map(AfterClassCourse::getTeacherId).collect(Collectors.toList()));
        for (LessonSession s : list) {
            AfterClassCourse c = courses.get(s.getCourseId());
            if (c != null) {
                s.setCourseName(c.getName());
                s.setTeacherName(teachers.get(c.getTeacherId()));
            }
            Long should = enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                    .eq(Enrollment::getCourseId, s.getCourseId())
                    .eq(Enrollment::getWaitNo, 0)
                    .ne(Enrollment::getPayStatus, 3));
            s.setShouldAttend(should == null ? 0 : should.intValue());
        }
    }

    /** 登记一次上课：seq 自动递增，日期重复则报错 */
    @Transactional
    public LessonSession create(Long courseId, LocalDate sessionDate, String note) {
        AfterClassCourse course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BizException(404, "课程不存在");
        }
        assertTeacherOf(course);
        if (sessionDate == null) {
            throw new BizException(400, "请选择上课日期");
        }
        Long dup = sessionMapper.selectCount(Wrappers.<LessonSession>lambdaQuery()
                .eq(LessonSession::getCourseId, courseId)
                .eq(LessonSession::getSessionDate, sessionDate));
        if (dup != null && dup > 0) {
            throw new BizException(400, "该课程在这一天已登记过上课记录");
        }
        Long maxSeq = sessionMapper.selectCount(Wrappers.<LessonSession>lambdaQuery()
                .eq(LessonSession::getCourseId, courseId));
        LessonSession s = new LessonSession();
        s.setCourseId(courseId);
        s.setSessionDate(sessionDate);
        s.setSeq((maxSeq == null ? 0 : maxSeq.intValue()) + 1);
        s.setAttendance(0);
        s.setConfirmed(0);
        s.setNote(note);
        s.setCreateTime(LocalDateTime.now());
        s.setUpdateTime(LocalDateTime.now());
        sessionMapper.insert(s);
        return s;
    }

    /** 教师确认课时：确认后才计入结算 */
    @Transactional
    public void confirm(Long id) {
        LessonSession db = sessionMapper.selectById(id);
        if (db == null) {
            throw new BizException(404, "上课记录不存在");
        }
        AfterClassCourse course = courseMapper.selectById(db.getCourseId());
        assertTeacherOf(course);
        if (db.getConfirmed() != null && db.getConfirmed() == 1) {
            throw new BizException(400, "该课时已确认");
        }
        LessonSession upd = new LessonSession();
        upd.setId(id);
        upd.setConfirmed(1);
        upd.setConfirmTime(LocalDateTime.now());
        sessionMapper.updateById(upd);
    }

    public LessonSession get(Long id) {
        LessonSession s = sessionMapper.selectById(id);
        if (s == null) {
            throw new BizException(404, "上课记录不存在");
        }
        List<LessonSession> one = new ArrayList<>();
        one.add(s);
        fill(one);
        return s;
    }

    /** 点名名单：按选课名单生成，未点名的默认到课 */
    public List<LessonAttendance> roster(Long sessionId) {
        LessonSession session = get(sessionId);
        List<Enrollment> enrollments = enrollmentMapper.selectList(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getCourseId, session.getCourseId())
                .eq(Enrollment::getWaitNo, 0)
                .ne(Enrollment::getPayStatus, 3)
                .orderByAsc(Enrollment::getStudentId));
        List<LessonAttendance> exist = attendanceMapper.selectList(Wrappers.<LessonAttendance>lambdaQuery()
                .eq(LessonAttendance::getSessionId, sessionId));
        Map<Long, LessonAttendance> byStudent = exist.stream()
                .collect(Collectors.toMap(LessonAttendance::getStudentId, a -> a, (a, b) -> a));
        Map<Long, com.afterschool.entity.Student> students = lookup.students(
                enrollments.stream().map(Enrollment::getStudentId).collect(Collectors.toList()));
        List<LessonAttendance> out = new ArrayList<>();
        for (Enrollment e : enrollments) {
            LessonAttendance a = byStudent.get(e.getStudentId());
            if (a == null) {
                a = new LessonAttendance();
                a.setSessionId(sessionId);
                a.setStudentId(e.getStudentId());
                a.setPresent(1);
            }
            com.afterschool.entity.Student s = students.get(e.getStudentId());
            if (s != null) {
                a.setStudentName(s.getName());
                a.setClassName(s.getClassName());
            }
            out.add(a);
        }
        return out;
    }

    /**
     * 提交点名：全量覆盖本次课的名单状态，并把实到人数回写到 lesson_session.attendance。
     * 传空名单时按「全员到课」处理，方便教师只改缺席的那几个人。
     */
    @Transactional
    public Map<String, Object> checkin(Long sessionId, List<Map<String, Object>> items, Integer attendance) {
        LessonSession session = get(sessionId);
        List<LessonAttendance> exists = attendanceMapper.selectList(Wrappers.<LessonAttendance>lambdaQuery()
                .eq(LessonAttendance::getSessionId, sessionId));
        if (exists.isEmpty()) {
            // 首次点名：用点名名单初始化，缺省全部到课
            List<LessonAttendance> roster = roster(sessionId);
            for (LessonAttendance a : roster) {
                attendanceMapper.insert(a);
            }
            exists = attendanceMapper.selectList(Wrappers.<LessonAttendance>lambdaQuery()
                    .eq(LessonAttendance::getSessionId, sessionId));
        }
        if (items != null && !items.isEmpty()) {
            Map<Long, Map<String, Object>> index = new HashMap<>();
            for (Map<String, Object> it : items) {
                Long sid = it.get("studentId") == null ? null : Long.valueOf(String.valueOf(it.get("studentId")));
                if (sid != null) {
                    index.put(sid, it);
                }
            }
            for (LessonAttendance a : exists) {
                Map<String, Object> it = index.get(a.getStudentId());
                if (it == null) {
                    continue;
                }
                Integer present = it.get("present") == null ? 1
                        : Integer.valueOf(String.valueOf(it.get("present")));
                LessonAttendance upd = new LessonAttendance();
                upd.setId(a.getId());
                upd.setPresent(present);
                upd.setRemark(it.get("remark") == null ? null : String.valueOf(it.get("remark")));
                attendanceMapper.updateById(upd);
            }
        }
        List<LessonAttendance> after = attendanceMapper.selectList(Wrappers.<LessonAttendance>lambdaQuery()
                .eq(LessonAttendance::getSessionId, sessionId));
        int present = (int) after.stream().filter(a -> a.getPresent() != null && a.getPresent() == 1).count();
        LessonSession upd = new LessonSession();
        upd.setId(sessionId);
        upd.setAttendance(attendance != null ? attendance : present);
        sessionMapper.updateById(upd);

        Map<String, Object> data = new HashMap<>();
        data.put("sessionId", sessionId);
        data.put("shouldAttend", session.getShouldAttend());
        data.put("attendance", upd.getAttendance());
        data.put("absent", Math.max(0, (session.getShouldAttend() == null ? 0 : session.getShouldAttend())
                - upd.getAttendance()));
        return data;
    }

    /** 教师只能操作自己的课 */
    private void assertTeacherOf(AfterClassCourse course) {
        if (!"teacher".equals(UserContext.roleCode())) {
            return;
        }
        if (course == null || !Objects.equals(course.getTeacherId(), UserContext.userId())) {
            throw new BizException(403, "只能操作自己的课程");
        }
    }
}
