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
 * 角色-菜单关联：一个角色勾选若干菜单节点。
 */
@Data
@TableName("sys_role_menu")
public class SysRoleMenu {
    @TableId
    private Long id;
    private Long roleId;
    private Long menuId;
}
