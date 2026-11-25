package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.common.UserContext;
import com.afterschool.entity.AfterClassCourse;
import com.afterschool.entity.Enrollment;
import com.afterschool.mapper.AfterClassCourseMapper;
import com.afterschool.mapper.EnrollmentMapper;
import com.afterschool.mapper.StatsMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 课程管理：发布、审核、名额与课时费维护。
 * 状态机：0 待审 → 1 可选 → 2 已满（名额用尽自动切）/ 3 已结课（学期结束手工切）。
 */
@Service
public class CourseService {

    /** 当前学期，与 sql/init.sql 的 term 取值一致 */
    public static final String CURRENT_TERM = "2026春";
    public static final String CURRENT_TERM_LABEL = "2026 春季学期";

    private final AfterClassCourseMapper courseMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final StatsMapper statsMapper;
    private final Lookup lookup;

    public CourseService(AfterClassCourseMapper courseMapper, EnrollmentMapper enrollmentMapper,
                         StatsMapper statsMapper, Lookup lookup) {
        this.courseMapper = courseMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.statsMapper = statsMapper;
        this.lookup = lookup;
    }

    public Page<AfterClassCourse> page(Integer page, Integer size, String keyword, String category,
                                       String gradeRange, Integer status, String term) {
        Page<AfterClassCourse> p = courseMapper.selectPage(Pages.of(page, size),
                Wrappers.<AfterClassCourse>lambdaQuery()
                        .like(keyword != null && !keyword.isBlank(), AfterClassCourse::getName, keyword)
                        .eq(category != null && !category.isBlank(), AfterClassCourse::getCategory, category)
                        .eq(gradeRange != null && !gradeRange.isBlank(), AfterClassCourse::getGradeRange, gradeRange)
                        .eq(status != null, AfterClassCourse::getStatus, status)
                        .eq(term != null && !term.isBlank(), AfterClassCourse::getTerm, term)
                        .orderByDesc(AfterClassCourse::getCreateTime));
        fill(p.getRecords());
        return p;
    }

    /** 家长端选课大厅：只出可选/已满，按年级与类别筛 */
    public List<AfterClassCourse> listForParent(String grade, String category) {
        List<AfterClassCourse> list = courseMapper.selectList(Wrappers.<AfterClassCourse>lambdaQuery()
                .eq(AfterClassCourse::getTerm, CURRENT_TERM)
                .in(AfterClassCourse::getStatus, 1, 2)
                .eq(category != null && !category.isBlank(), AfterClassCourse::getCategory, category)
                .orderByAsc(AfterClassCourse::getWeekday).orderByAsc(AfterClassCourse::getId));
        if (grade != null && !grade.isBlank()) {
            list.removeIf(c -> !gradeMatch(c.getGradeRange(), grade));
        }
        fill(list);
        return list;
    }

    /** 「三至五年级」这类区间与单个年级的匹配 */
    public static boolean gradeMatch(String range, String grade) {
        if (range == null || range.isBlank()) {
            return true;
        }
        String[] order = {"一年级", "二年级", "三年级", "四年级", "五年级", "六年级"};
        int target = -1;
        for (int i = 0; i < order.length; i++) {
            if (order[i].equals(grade)) {
                target = i;
            }
        }
        if (target < 0) {
            return true;
        }
        int from = 0;
        int to = order.length - 1;
        int idx = range.indexOf('至');
        try {
            if (idx > 0) {
                String a = range.substring(0, idx + 1).replace("至", "");
                String b = range.substring(idx + 1);
                for (int i = 0; i < order.length; i++) {
                    if (order[i].startsWith(a.replace("年级", ""))) {
                        from = i;
                    }
                    if (order[i].startsWith(b.replace("年级", ""))) {
                        to = i;
                    }
                }
            }
        } catch (Exception ignored) {
            return true;
        }
        return target >= from && target <= to;
    }

    /** 批量补教师名与名额统计，避免列表页 N+1 */
    public void fill(List<AfterClassCourse> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Long, String> teachers = lookup.userNames(list.stream().map(AfterClassCourse::getTeacherId)
                .collect(java.util.stream.Collectors.toList()));
        Map<Long, int[]> counts = countMap();
        for (AfterClassCourse c : list) {
            c.setTeacherName(teachers.get(c.getTeacherId()));
            int[] cnt = counts.getOrDefault(c.getId(), new int[]{0, 0});
            c.setEnrolledCount(cnt[0]);
            c.setWaitCount(cnt[1]);
            c.setRemainCount(Math.max(0, c.getCapacity() - cnt[0]));
        }
    }

    private Map<Long, int[]> countMap() {
        Map<Long, int[]> map = new HashMap<>();
        for (Map<String, Object> row : statsMapper.courseCounts()) {
            Long cid = ((Number) row.get("courseId")).longValue();
            int filled = row.get("filled") == null ? 0 : ((Number) row.get("filled")).intValue();
            int waiting = row.get("waiting") == null ? 0 : ((Number) row.get("waiting")).intValue();
            map.put(cid, new int[]{filled, waiting});
        }
        return map;
    }

    public AfterClassCourse get(Long id) {
        AfterClassCourse c = courseMapper.selectById(id);
        if (c == null) {
            throw new BizException(404, "课程不存在");
        }
        List<AfterClassCourse> one = new ArrayList<>();
        one.add(c);
        fill(one);
        return c;
    }

    @Transactional
    public AfterClassCourse save(AfterClassCourse body, boolean admin) {
        if (body.getName() == null || body.getName().isBlank()) {
            throw new BizException(400, "课程名称不能为空");
        }
        if (body.getCapacity() == null || body.getCapacity() <= 0) {
            throw new BizException(400, "名额必须大于 0");
        }
        if (body.getTotalLessons() == null || body.getTotalLessons() <= 0) {
            throw new BizException(400, "总课时必须大于 0");
        }
        if (body.getFeePerLesson() == null || body.getFeePerLesson().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(400, "课时费不能为负");
        }
        if (body.getId() == null) {
            // 课程编号：类别缩写 + 学期 + 序号，不对外暴露自增 ID
            long seq = courseMapper.selectCount(null) + 1;
            body.setCourseNo(String.format("KC%s%03d", CURRENT_TERM.equals(body.getTerm()) ? "C" : "Q", seq));
            if (body.getTerm() == null || body.getTerm().isBlank()) {
                body.setTerm(CURRENT_TERM);
            }
            // 教师自己提交的课程先进待审，教务可直接发布
            body.setStatus(admin ? (body.getStatus() == null ? 1 : body.getStatus()) : 0);
            if (body.getTeacherId() == null) {
                body.setTeacherId(UserContext.userId());
            }
            if (body.getCoverImage() == null || body.getCoverImage().isBlank()) {
                body.setCoverImage("/uploads/seed/course/01.jpg");
            }
            courseMapper.insert(body);
        } else {
            AfterClassCourse db = get(body.getId());
            body.setCourseNo(db.getCourseNo());
            body.setTerm(db.getTerm());
            if (!admin) {
                body.setStatus(db.getStatus());
            }
            courseMapper.updateById(body);
        }
        refreshStatus(body.getId());
        return get(body.getId());
    }

    @Transactional
    public void audit(Long id, boolean pass, String remark) {
        AfterClassCourse db = get(id);
        if (db.getStatus() != 0) {
            throw new BizException(400, "只有待审课程可以审核");
        }
        AfterClassCourse upd = new AfterClassCourse();
        upd.setId(id);
        upd.setStatus(pass ? 1 : 3);
        upd.setIntro(pass ? db.getIntro() : (db.getIntro() == null ? "" : db.getIntro())
                + (remark == null ? "" : "（审核驳回：" + remark + "）"));
        courseMapper.updateById(upd);
        if (pass) {
            refreshStatus(id);
        }
    }

    /** 名额用尽 → 已满，退课后回到可选 */
    @Transactional
    public void refreshStatus(Long id) {
        AfterClassCourse c = courseMapper.selectById(id);
        if (c == null || c.getStatus() == null || (c.getStatus() != 1 && c.getStatus() != 2)) {
            return;
        }
        Long filled = enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getCourseId, id)
                .eq(Enrollment::getWaitNo, 0)
                .ne(Enrollment::getPayStatus, 3));
        Integer status = (filled != null && filled >= c.getCapacity()) ? 2 : 1;
        if (!status.equals(c.getStatus())) {
            AfterClassCourse upd = new AfterClassCourse();
            upd.setId(id);
            upd.setStatus(status);
            courseMapper.updateById(upd);
        }
    }

    @Transactional
    public void delete(Long id) {
        Long cnt = enrollmentMapper.selectCount(Wrappers.<Enrollment>lambdaQuery()
                .eq(Enrollment::getCourseId, id).ne(Enrollment::getPayStatus, 3));
        if (cnt != null && cnt > 0) {
            throw new BizException(400, "该课程已有学生选课，不能删除，可将状态改为已结课");
        }
        courseMapper.deleteById(id);
    }

    /** 教师端：我的课程 + 课时进度 */
    public List<Map<String, Object>> myCourses(Long teacherId) {
        Map<Long, AfterClassCourse> map = new HashMap<>();
        for (AfterClassCourse c : courseMapper.selectList(Wrappers.<AfterClassCourse>lambdaQuery()
                .eq(AfterClassCourse::getTeacherId, teacherId)
                .eq(AfterClassCourse::getTerm, CURRENT_TERM)
                .orderByDesc(AfterClassCourse::getCreateTime))) {
            map.put(c.getId(), c);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> row : statsMapper.teacherCourseProgress(teacherId, CURRENT_TERM)) {
            Long cid = ((Number) row.get("courseId")).longValue();
            AfterClassCourse c = map.get(cid);
            Map<String, Object> item = new HashMap<>(row);
            if (c != null) {
                item.put("category", c.getCategory());
                item.put("gradeRange", c.getGradeRange());
                item.put("weekday", c.getWeekday());
                item.put("timeSlot", c.getTimeSlot());
                item.put("capacity", c.getCapacity());
                item.put("feePerLesson", c.getFeePerLesson());
                item.put("coverImage", c.getCoverImage());
                item.put("term", c.getTerm());
                item.put("status", c.getStatus());
            }
            List<AfterClassCourse> one = new ArrayList<>();
            if (c != null) {
                one.add(c);
            }
            fill(one);
            item.put("enrolledCount", c == null ? 0 : c.getEnrolledCount());
            out.add(item);
        }
        return out;
    }

    public List<AfterClassCourse> listByTerm(String term) {
        return courseMapper.selectList(Wrappers.<AfterClassCourse>lambdaQuery()
                .eq(term != null && !term.isBlank(), AfterClassCourse::getTerm, term)
                .orderByAsc(AfterClassCourse::getId));
    }
}
