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
 * 角色表：permissions 存权限点 JSON 数组，前端按权限点控制按钮显隐。
 */
@Data
@TableName("sys_role")
public class SysRole {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String permissions;
    private String remark;
    private LocalDateTime createTime;

    /** 该角色已分配的菜单 ID，分配菜单弹窗回显用 */
    @TableField(exist = false)
    private List<Long> menuIds = new ArrayList<>();
}
