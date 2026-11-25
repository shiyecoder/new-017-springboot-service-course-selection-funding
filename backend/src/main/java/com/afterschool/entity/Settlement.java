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
 * 经费结算：学期末按已确认课时给教师结算。
 */
@Data
@TableName("settlement")
public class Settlement {
    @TableId
    private Long id;
    private String settleNo;
    private String term;
    private Long teacherId;
    private Long courseId;
    private Integer actualLessons;
    private BigDecimal unitFee;
    private BigDecimal totalAmount;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String teacherName;

    @TableField(exist = false)
    private String courseName;

    @TableField(exist = false)
    private String category;
}
