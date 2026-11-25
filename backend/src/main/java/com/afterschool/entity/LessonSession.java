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
 * 上课记录：每次课的实到人数与教师确认状态，确认后才计入结算。
 */
@Data
@TableName("lesson_session")
public class LessonSession {
    @TableId
    private Long id;
    private Long courseId;
    private LocalDate sessionDate;
    private Integer seq;
    private Integer attendance;
    private Integer confirmed;
    private LocalDateTime confirmTime;
    private String note;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String courseName;

    @TableField(exist = false)
    private String teacherName;

    /** 应到人数（正式选课未退） */
    @TableField(exist = false)
    private Integer shouldAttend;
}
