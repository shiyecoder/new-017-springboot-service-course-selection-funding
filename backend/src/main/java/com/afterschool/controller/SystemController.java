package com.afterschool.controller;

import com.afterschool.common.LogOperation;
import com.afterschool.common.PageResult;
import com.afterschool.common.ParamUtil;
import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.entity.SysMenu;
import com.afterschool.entity.SysOperationLog;
import com.afterschool.entity.SysRole;
import com.afterschool.entity.SysUser;
import com.afterschool.service.SystemService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 系统管理：账号、角色、菜单、操作日志。仅教务管理员可访问。
 */
@RestController
@RequestMapping("/api/system")
@RequireRole({"admin"})
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    @GetMapping("/user/page")
    public R<PageResult<SysUser>> userPage(@RequestParam(required = false) Integer page,
                                           @RequestParam(required = false) Integer size,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String roleCode,
                                           @RequestParam(required = false) Integer status) {
        return R.ok(PageResult.of(systemService.userPage(page, size, keyword, roleCode, status)));
    }

    @PostMapping("/user")
    @LogOperation(module = "用户管理", action = "新建账号")
    public R<SysUser> createUser(@RequestBody Map<String, Object> body) {
        return R.ok(systemService.createUser(ParamUtil.str(body.get("username")),
                ParamUtil.str(body.get("password")), ParamUtil.str(body.get("realName")),
                ParamUtil.str(body.get("phone")), ParamUtil.str(body.get("roleCode"))));
    }

    @PutMapping("/user/{id}")
    @LogOperation(module = "用户管理", action = "修改账号")
    public R<Void> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.updateUser(id, ParamUtil.str(body.get("realName")), ParamUtil.str(body.get("phone")),
                ParamUtil.str(body.get("roleCode")), ParamUtil.intVal(body.get("status")),
                ParamUtil.str(body.get("avatar")));
        return R.ok();
    }

    @PutMapping("/user/{id}/password")
    @LogOperation(module = "用户管理", action = "重置密码")
    public R<Void> resetPassword(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.resetPassword(id, ParamUtil.str(body.get("password")));
        return R.ok();
    }

    @PutMapping("/user/{id}/status")
    @LogOperation(module = "用户管理", action = "启用/禁用账号")
    public R<Void> toggle(@PathVariable Long id) {
        systemService.toggleStatus(id);
        return R.ok();
    }

    @GetMapping("/role/list")
    public R<List<SysRole>> roles() {
        return R.ok(systemService.roleList());
    }

    @PostMapping("/role")
    @LogOperation(module = "角色管理", action = "保存角色")
    public R<SysRole> saveRole(@RequestBody SysRole body) {
        return R.ok(systemService.saveRole(body));
    }

    /** 分配菜单：菜单管理节点不会出现在可选列表里，传了也会被后端过滤 */
    @PutMapping("/role/{id}/menus")
    @LogOperation(module = "角色管理", action = "分配菜单")
    public R<Void> assignMenus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        List<Long> ids = new ArrayList<>();
        Object raw = body.get("menuIds");
        if (raw instanceof List<?>) {
            for (Object o : (List<?>) raw) {
                Long v = ParamUtil.longVal(o);
                if (v != null) {
                    ids.add(v);
                }
            }
        }
        systemService.assignMenus(id, ids);
        return R.ok();
    }

    @GetMapping("/menu/tree")
    public R<List<SysMenu>> menuTree() {
        return R.ok(systemService.allMenus());
    }

    /** 分配菜单弹窗用：已剔除菜单管理节点 */
    @GetMapping("/menu/assignable")
    public R<List<SysMenu>> assignable() {
        return R.ok(systemService.assignableMenuTree());
    }

    @GetMapping("/log/page")
    public R<PageResult<SysOperationLog>> logs(@RequestParam(required = false) Integer page,
                                               @RequestParam(required = false) Integer size,
                                               @RequestParam(required = false) String module,
                                               @RequestParam(required = false) String keyword) {
        return R.ok(PageResult.of(systemService.logPage(page, size, module, keyword)));
    }
}
