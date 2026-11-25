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
 * 点名明细：每个学生每次课一条，缺勤留痕。
 */
@Data
@TableName("lesson_attendance")
public class LessonAttendance {
    @TableId
    private Long id;
    private Long sessionId;
    private Long studentId;
    private Integer present;
    private String remark;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String studentName;

    @TableField(exist = false)
    private String className;
}
