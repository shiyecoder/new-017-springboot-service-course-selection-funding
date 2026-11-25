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
 * 字典表：年级、课程类别、减免类型、支付方式、星期、时段。
 */
@Data
@TableName("sys_dict")
public class SysDict {
    @TableId
    private Long id;
    private String type;
    private String label;
    private String value;
    private Integer sort;
    private Integer status;
}
