package com.afterschool.controller;

import com.afterschool.common.LogOperation;
import com.afterschool.common.ParamUtil;
import com.afterschool.common.R;
import com.afterschool.common.RequireRole;
import com.afterschool.entity.Student;
import com.afterschool.entity.SysDict;
import com.afterschool.entity.SysMenu;
import com.afterschool.mapper.SysDictMapper;
import com.afterschool.service.AuthService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 认证、个人中心、字典、家长的孩子列表。
 */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;
    private final SysDictMapper dictMapper;

    public AuthController(AuthService authService, SysDictMapper dictMapper) {
        this.authService = authService;
        this.dictMapper = dictMapper;
    }

    @PostMapping("/auth/login")
    public R<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        return R.ok(authService.login(ParamUtil.str(body.get("username")),
                ParamUtil.str(body.get("password"))));
    }

    @PostMapping("/auth/logout")
    public R<Void> logout(@RequestAttribute(value = "token", required = false) String token) {
        authService.logout(token);
        return R.ok();
    }

    @GetMapping("/auth/profile")
    public R<Map<String, Object>> profile() {
        return R.ok(authService.profile());
    }

    @PutMapping("/auth/profile")
    @LogOperation(module = "个人中心", action = "修改资料")
    public R<Map<String, Object>> updateProfile(@RequestBody Map<String, Object> body) {
        return R.ok(authService.updateProfile(ParamUtil.str(body.get("realName")),
                ParamUtil.str(body.get("phone")), ParamUtil.str(body.get("avatar"))));
    }

    @PutMapping("/auth/password")
    @LogOperation(module = "个人中心", action = "修改密码")
    public R<Void> password(@RequestBody Map<String, Object> body) {
        authService.changePassword(ParamUtil.str(body.get("oldPassword")),
                ParamUtil.str(body.get("newPassword")));
        return R.ok();
    }

    /** 当前角色可见的菜单树，前端据此渲染侧边栏（菜单管理节点不下发） */
    @GetMapping("/auth/menus")
    public R<List<SysMenu>> menus() {
        return R.ok(authService.menuTree());
    }

    /** 家长端：当前账号下的孩子，顶部「当前孩子」切换用 */
    @GetMapping("/children")
    @RequireRole({"parent"})
    public R<List<Student>> children() {
        return R.ok(authService.myChildren());
    }

    /** 字典：课程类别、年级、减免类型、支付方式、星期、时段 */
    @GetMapping("/dict/{type}")
    public R<List<SysDict>> dict(@PathVariable String type) {
        return R.ok(dictMapper.selectList(Wrappers.<SysDict>lambdaQuery()
                .eq(SysDict::getType, type).eq(SysDict::getStatus, 1)
                .orderByAsc(SysDict::getSort)));
    }
}
