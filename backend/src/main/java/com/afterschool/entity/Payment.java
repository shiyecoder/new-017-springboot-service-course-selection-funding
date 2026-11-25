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
 * 缴费单：一次可合并多门课程，status 0 待支付 1 已支付 2 已退款。
 */
@Data
@TableName("payment")
public class Payment {
    @TableId
    private Long id;
    private String payNo;
    private Long parentId;
    private Long studentId;
    private Integer courseCount;
    private BigDecimal amount;
    private BigDecimal discountAmount;
    private BigDecimal refundAmount;
    private Integer status;
    private String payMethod;
    private LocalDateTime payTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String studentName;

    @TableField(exist = false)
    private String parentName;
}
