package com.afterschool.mapper;

import com.afterschool.entity.SysMenu;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 菜单数据访问：按角色取菜单，菜单由库驱动，前端不写死路由。
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /** 某角色拥有的可见菜单（菜单管理节点由 Service 层再过滤一次） */
    @Select("SELECT m.* FROM sys_menu m "
            + "JOIN sys_role_menu rm ON rm.menu_id = m.id "
            + "WHERE rm.role_id = #{roleId} AND m.visible = 1 ORDER BY m.sort")
    List<SysMenu> selectByRoleId(Long roleId);
}
