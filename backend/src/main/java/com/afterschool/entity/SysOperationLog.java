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
 * 操作日志：AOP 统一写入，后台可查。
 */
@Data
@TableName("sys_operation_log")
public class SysOperationLog {
    @TableId
    private Long id;
    private Long operatorId;
    private String module;
    private String action;
    private String requestUri;
    private String requestMethod;
    private String params;
    private String ip;
    private Integer costMs;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String operatorName;
}
