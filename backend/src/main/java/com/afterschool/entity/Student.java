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
 * 学生档案：家长代选课必须有学生主体，选课与减免都挂在这张表上。
 */
@Data
@TableName("student")
public class Student {
    @TableId
    private Long id;
    private String studentNo;
    private String name;
    private String gender;
    private String grade;
    private String className;
    private Long parentId;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String parentName;

    @TableField(exist = false)
    private String parentPhone;
}
