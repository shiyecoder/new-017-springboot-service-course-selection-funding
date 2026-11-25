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
 * 减免资格：audit_status 0 待审 1 通过 2 驳回。
 */
@Data
@TableName("subsidy")
public class Subsidy {
    @TableId
    private Long id;
    private String subsidyNo;
    private Long studentId;
    private String subsidyType;
    private BigDecimal ratio;
    private String proofFile;
    private Integer auditStatus;
    private String validTerm;
    private Long auditBy;
    private LocalDateTime auditTime;
    private String auditRemark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String studentName;

    @TableField(exist = false)
    private String grade;

    @TableField(exist = false)
    private String className;

    @TableField(exist = false)
    private String parentName;

    /** 该学生本学期应缴合计，用于审核时估算减免金额 */
    @TableField(exist = false)
    private BigDecimal amountInvolved;
}
