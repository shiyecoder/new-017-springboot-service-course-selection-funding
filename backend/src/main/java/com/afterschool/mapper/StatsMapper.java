package com.afterschool.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 统计看板专用查询。
 * 全部返回 List<Map>，前端 ECharts 直接吃，不做额外 DTO，
 * 聚合口径写在这里而不是散落在 Service，方便对账。
 */
@Mapper
public interface StatsMapper {

    /** 按月统计选课人次（剔除已退课） */
    @Select("SELECT DATE_FORMAT(e.enroll_time, '%Y-%m') AS ym, COUNT(*) AS cnt "
            + "FROM enrollment e WHERE e.pay_status <> 3 "
            + "GROUP BY ym ORDER BY ym")
    List<Map<String, Object>> enrollTrend();

    /** 各类别选课人数 */
    @Select("SELECT c.category AS name, COUNT(*) AS cnt FROM enrollment e "
            + "JOIN after_class_course c ON c.id = e.course_id "
            + "WHERE e.pay_status <> 3 GROUP BY c.category ORDER BY cnt DESC")
    List<Map<String, Object>> categoryEnroll();

    /** 缴费状态分布：0 未付 1 已付 2 已减免 3 已退 */
    @Select("SELECT pay_status AS st, COUNT(*) AS cnt FROM enrollment GROUP BY pay_status ORDER BY pay_status")
    List<Map<String, Object>> payStatusDist();

    /** 教师已确认课时排行 */
    @Select("SELECT u.real_name AS name, COUNT(*) AS lessons FROM lesson_session s "
            + "JOIN after_class_course c ON c.id = s.course_id "
            + "JOIN sys_user u ON u.id = c.teacher_id "
            + "WHERE s.confirmed = 1 GROUP BY u.real_name ORDER BY lessons DESC LIMIT 6")
    List<Map<String, Object>> teacherLessons();

    /** 每周实际上课节次分布 */
    @Select("SELECT c.weekday AS wd, COUNT(*) AS cnt FROM lesson_session s "
            + "JOIN after_class_course c ON c.id = s.course_id "
            + "GROUP BY c.weekday ORDER BY c.weekday")
    List<Map<String, Object>> weekdaySessions();

    /** 本学期名额使用率（前 8 门，用于看板横条） */
    @Select("SELECT c.name AS name, c.capacity AS cap, "
            + "COUNT(e.id) AS filled FROM after_class_course c "
            + "LEFT JOIN enrollment e ON e.course_id = c.id AND e.wait_no = 0 AND e.pay_status <> 3 "
            + "WHERE c.term = '2026春' AND c.deleted = 0 "
            + "GROUP BY c.id, c.name, c.capacity ORDER BY filled / c.capacity DESC LIMIT 8")
    List<Map<String, Object>> capacityUsage();

    /** 减免审核状态分布 */
    @Select("SELECT audit_status AS st, COUNT(*) AS cnt FROM subsidy WHERE deleted = 0 GROUP BY audit_status")
    List<Map<String, Object>> subsidyDist();

    /** 每门课的正式选课人数与候补人数 */
    @Select("SELECT course_id AS courseId, "
            + "SUM(CASE WHEN wait_no = 0 AND pay_status <> 3 THEN 1 ELSE 0 END) AS filled, "
            + "SUM(CASE WHEN wait_no > 0 THEN 1 ELSE 0 END) AS waiting "
            + "FROM enrollment GROUP BY course_id")
    List<Map<String, Object>> courseCounts();

    /** 教师课时统计（教师端工作台），按学期过滤，与「在授课程」口径一致 */
    @Select("SELECT c.id AS courseId, c.name AS courseName, c.total_lessons AS totalLessons, "
            + "c.capacity AS capacity, "
            + "SUM(CASE WHEN s.confirmed = 1 THEN 1 ELSE 0 END) AS confirmedLessons, "
            + "COUNT(s.id) AS heldLessons "
            + "FROM after_class_course c LEFT JOIN lesson_session s ON s.course_id = c.id "
            + "WHERE c.teacher_id = #{teacherId} AND c.term = #{term} AND c.deleted = 0 "
            + "GROUP BY c.id, c.name, c.total_lessons, c.capacity ORDER BY c.id")
    List<Map<String, Object>> teacherCourseProgress(@Param("teacherId") Long teacherId, @Param("term") String term);

    /** 某学生本学期应缴合计（减免审核时估算金额） */
    @Select("SELECT COALESCE(SUM(e.amount), 0) AS total FROM enrollment e "
            + "WHERE e.student_id = #{studentId} AND e.pay_status <> 3 AND e.wait_no = 0")
    java.math.BigDecimal studentAmount(Long studentId);
}
