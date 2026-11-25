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
 * 菜单表：后台侧边栏与前端路由都从库里下发，不写死。
 */
@Data
@TableName("sys_menu")
public class SysMenu {
    @TableId
    private Long id;
    private Long parentId;
    private String name;
    private String path;
    private String icon;
    private Integer sort;
    private Integer visible;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private List<SysMenu> children = new ArrayList<>();
}
