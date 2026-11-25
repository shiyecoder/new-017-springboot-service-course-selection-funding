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
 * 公告表：target_role 为空表示面向全体。
 */
@Data
@TableName("sys_notice")
public class SysNotice {
    @TableId
    private Long id;
    private String title;
    private String content;
    private String targetRole;
    private Integer publishStatus;
    private LocalDateTime publishAt;
    private Long createBy;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String createByName;
}
