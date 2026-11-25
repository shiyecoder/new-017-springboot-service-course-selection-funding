package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.entity.SysMenu;
import com.afterschool.entity.SysOperationLog;
import com.afterschool.entity.SysRole;
import com.afterschool.entity.SysRoleMenu;
import com.afterschool.entity.SysUser;
import com.afterschool.mapper.SysMenuMapper;
import com.afterschool.mapper.SysOperationLogMapper;
import com.afterschool.mapper.SysRoleMapper;
import com.afterschool.mapper.SysRoleMenuMapper;
import com.afterschool.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 系统管理：账号、角色、菜单、操作日志。
 * 菜单权限走「角色 → 菜单」两级，前端侧边栏由后端下发，不写死路由。
 */
@Service
public class SystemService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysOperationLogMapper logMapper;
    private final Lookup lookup;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public SystemService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysMenuMapper menuMapper,
                         SysRoleMenuMapper roleMenuMapper, SysOperationLogMapper logMapper, Lookup lookup) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.roleMenuMapper = roleMenuMapper;
        this.logMapper = logMapper;
        this.lookup = lookup;
    }

    // ---------------- 账号 ----------------

    public Page<SysUser> userPage(Integer page, Integer size, String keyword, String roleCode, Integer status) {
        Page<SysUser> p = userMapper.selectPage(Pages.of(page, size), Wrappers.<SysUser>lambdaQuery()
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword))
                .eq(roleCode != null && !roleCode.isBlank(), SysUser::getRoleCode, roleCode)
                .eq(status != null, SysUser::getStatus, status)
                .orderByAsc(SysUser::getId));
        List<String> codes = p.getRecords().stream().map(SysUser::getRoleCode).distinct()
                .collect(Collectors.toList());
        Map<String, String> roleNames = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                        .in(codes.isEmpty(), SysRole::getCode, codes.isEmpty() ? List.of("-") : codes))
                .stream().collect(Collectors.toMap(SysRole::getCode, SysRole::getName, (a, b) -> a));
        p.getRecords().forEach(u -> u.setRoleName(roleNames.get(u.getRoleCode())));
        // 密码不下发
        p.getRecords().forEach(u -> u.setPassword(null));
        return p;
    }

    @Transactional
    public SysUser createUser(String username, String password, String realName, String phone, String roleCode) {
        if (username == null || username.isBlank()) {
            throw new BizException(400, "登录账号不能为空");
        }
        if (roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, roleCode)) == 0) {
            throw new BizException(400, "角色不存在");
        }
        if (userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username)) > 0) {
            throw new BizException(400, "账号已存在");
        }
        if (phone != null && !phone.isBlank()
                && userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getPhone, phone)) > 0) {
            throw new BizException(400, "该手机号已被其他账号使用");
        }
        SysUser u = new SysUser();
        u.setUsername(username.trim());
        u.setPassword(encoder.encode(password == null || password.isBlank() ? "123456" : password));
        u.setRealName(realName);
        u.setPhone(phone);
        u.setRoleCode(roleCode);
        u.setStatus(1);
        u.setAvatar(String.format("/uploads/seed/avatar/%02d.jpg", (userMapper.selectCount(null) % 6) + 1));
        u.setCreateTime(LocalDateTime.now());
        userMapper.insert(u);
        u.setPassword(null);
        return u;
    }

    @Transactional
    public void updateUser(Long id, String realName, String phone, String roleCode, Integer status, String avatar) {
        SysUser db = userMapper.selectById(id);
        if (db == null) {
            throw new BizException(404, "账号不存在");
        }
        if (phone != null && !phone.isBlank()
                && userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                        .eq(SysUser::getPhone, phone).ne(SysUser::getId, id)) > 0) {
            throw new BizException(400, "该手机号已被其他账号使用");
        }
        SysUser upd = new SysUser();
        upd.setId(id);
        upd.setRealName(realName);
        upd.setPhone(phone);
        upd.setRoleCode(roleCode);
        upd.setStatus(status);
        upd.setAvatar(avatar);
        userMapper.updateById(upd);
    }

    @Transactional
    public void resetPassword(Long id, String newPassword) {
        SysUser db = userMapper.selectById(id);
        if (db == null) {
            throw new BizException(404, "账号不存在");
        }
        SysUser upd = new SysUser();
        upd.setId(id);
        upd.setPassword(encoder.encode(newPassword == null || newPassword.isBlank() ? "123456" : newPassword));
        userMapper.updateById(upd);
    }

    @Transactional
    public void toggleStatus(Long id) {
        SysUser db = userMapper.selectById(id);
        if (db == null) {
            throw new BizException(404, "账号不存在");
        }
        if ("admin".equals(db.getUsername())) {
            throw new BizException(400, "内置管理员账号不允许禁用");
        }
        SysUser upd = new SysUser();
        upd.setId(id);
        upd.setStatus(db.getStatus() != null && db.getStatus() == 1 ? 0 : 1);
        userMapper.updateById(upd);
    }

    // ---------------- 角色与菜单 ----------------

    public List<SysRole> roleList() {
        List<SysRole> roles = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getId));
        List<SysRoleMenu> links = roleMenuMapper.selectList(null);
        for (SysRole r : roles) {
            r.setMenuIds(links.stream().filter(l -> l.getRoleId().equals(r.getId()))
                    .map(SysRoleMenu::getMenuId).collect(Collectors.toList()));
        }
        return roles;
    }

    @Transactional
    public SysRole saveRole(SysRole body) {
        if (body.getCode() == null || body.getCode().isBlank()) {
            throw new BizException(400, "角色编码不能为空");
        }
        if (body.getId() == null) {
            if (roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, body.getCode())) > 0) {
                throw new BizException(400, "角色编码已存在");
            }
            body.setCreateTime(LocalDateTime.now());
            if (body.getPermissions() == null) {
                body.setPermissions("[]");
            }
            roleMapper.insert(body);
        } else {
            SysRole db = roleMapper.selectById(body.getId());
            if (db == null) {
                throw new BizException(404, "角色不存在");
            }
            body.setCode(db.getCode());
            roleMapper.updateById(body);
        }
        return body;
    }

    /**
     * 给角色分配菜单。菜单管理节点不在可分配范围内（需求第 12 条），
     * 即使前端传了也会被过滤掉，避免误把系统路由放给业务角色。
     */
    @Transactional
    public void assignMenus(Long roleId, List<Long> menuIds) {
        SysRole role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BizException(404, "角色不存在");
        }
        if ("admin".equals(role.getCode())) {
            throw new BizException(400, "教务管理员的菜单为内置全量，不允许裁剪");
        }
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getRoleId, roleId));
        if (menuIds == null) {
            return;
        }
        List<Long> blockIds = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                        .eq(SysMenu::getPath, AuthService.MENU_ADMIN_PATH))
                .stream().map(SysMenu::getId).collect(Collectors.toList());
        for (Long mid : menuIds.stream().distinct().collect(Collectors.toList())) {
            if (blockIds.contains(mid)) {
                continue;
            }
            SysRoleMenu link = new SysRoleMenu();
            link.setRoleId(roleId);
            link.setMenuId(mid);
            roleMenuMapper.insert(link);
        }
    }

    /** 分配菜单弹窗的可选树：整棵菜单树，但剔除菜单管理节点 */
    public List<SysMenu> assignableMenuTree() {
        List<SysMenu> flat = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                        .orderByAsc(SysMenu::getSort))
                .stream()
                .filter(m -> !AuthService.MENU_ADMIN_PATH.equals(m.getPath()))
                .collect(Collectors.toList());
        return AuthService.buildTree(flat);
    }

    // ---------------- 操作日志 ----------------

    public Page<SysOperationLog> logPage(Integer page, Integer size, String module, String keyword) {
        Page<SysOperationLog> p = logMapper.selectPage(Pages.of(page, size),
                Wrappers.<SysOperationLog>lambdaQuery()
                        .eq(module != null && !module.isBlank(), SysOperationLog::getModule, module)
                        .like(keyword != null && !keyword.isBlank(), SysOperationLog::getAction, keyword)
                        .orderByDesc(SysOperationLog::getCreateTime));
        Map<Long, String> names = lookup.userNames(p.getRecords().stream()
                .map(SysOperationLog::getOperatorId).collect(Collectors.toList()));
        p.getRecords().forEach(l -> l.setOperatorName(names.get(l.getOperatorId())));
        return p;
    }

    public List<SysMenu> allMenus() {
        List<SysMenu> flat = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getSort));
        List<SysMenu> tree = AuthService.buildTree(flat);
        return tree.isEmpty() ? new ArrayList<>() : tree;
    }
}
