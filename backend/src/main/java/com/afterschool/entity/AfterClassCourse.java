package com.afterschool.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 课后服务课程：一门课一学期一轮，status 0 待审 1 可选 2 已满 3 已结课。
 */
@Data
@TableName("after_class_course")
public class AfterClassCourse {
    @TableId
    private Long id;
    private String courseNo;
    private String name;
    private String category;
    private Long teacherId;
    private String gradeRange;
    private Integer capacity;
    private Integer totalLessons;
    private BigDecimal feePerLesson;
    private Integer weekday;
    /** 上课时段，与 weekday 一起构成「同一时段」判重的依据 */
    private String timeSlot;
    private String term;
    private String intro;
    private String coverImage;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String teacherName;

    /** 已占用名额（正式选课且未退） */
    @TableField(exist = false)
    private Integer enrolledCount;

    @TableField(exist = false)
    private Integer remainCount;

    /** 候补人数 */
    @TableField(exist = false)
    private Integer waitCount;
}
