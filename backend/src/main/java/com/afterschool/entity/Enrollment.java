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
 * 选课记录：一名学生一门课一条，wait_no>0 表示候补排队。
 */
@Data
@TableName("enrollment")
public class Enrollment {
    @TableId
    private Long id;
    private String enrollNo;
    private Long courseId;
    private Long studentId;
    private String className;
    /** 0 未付 1 已付 2 已减免 3 已退 */
    private Integer payStatus;
    private BigDecimal amount;
    private Integer waitNo;
    private Long paymentId;
    private LocalDateTime enrollTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String studentName;

    @TableField(exist = false)
    private String grade;

    @TableField(exist = false)
    private String parentName;

    @TableField(exist = false)
    private String courseName;

    @TableField(exist = false)
    private Integer weekday;

    @TableField(exist = false)
    private String timeSlot;

    @TableField(exist = false)
    private String teacherName;
}
