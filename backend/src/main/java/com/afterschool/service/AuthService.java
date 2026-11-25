package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.common.JwtUtil;
import com.afterschool.common.TokenStore;
import com.afterschool.common.UserContext;
import com.afterschool.entity.Student;
import com.afterschool.entity.SysMenu;
import com.afterschool.entity.SysRole;
import com.afterschool.entity.SysUser;
import com.afterschool.mapper.StudentMapper;
import com.afterschool.mapper.SysMenuMapper;
import com.afterschool.mapper.SysRoleMapper;
import com.afterschool.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 认证与个人中心：登录、退出、资料、改密、按角色下发的动态菜单。
 */
@Service
public class AuthService {

    /** 菜单管理节点不在侧边栏与「分配菜单」中出现（需求第 12 条） */
    public static final String MENU_ADMIN_PATH = "/system/menus";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final StudentMapper studentMapper;
    private final JwtUtil jwtUtil;
    private final TokenStore tokenStore;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysMenuMapper menuMapper,
                       StudentMapper studentMapper, JwtUtil jwtUtil, TokenStore tokenStore) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.studentMapper = studentMapper;
        this.jwtUtil = jwtUtil;
        this.tokenStore = tokenStore;
    }

    @Transactional
    public Map<String, Object> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BizException(400, "账号和密码不能为空");
        }
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username.trim()).last("limit 1"));
        if (user == null || !encoder.matches(password, user.getPassword())) {
            // 统一提示，避免暴露账号是否存在
            throw new BizException(401, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "该账号已被禁用，请联系教务处");
        }
        SysUser upd = new SysUser();
        upd.setId(user.getId());
        upd.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(upd);

        String token = jwtUtil.create(user.getId(), user.getUsername(), user.getRoleCode());
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userInfo", toProfile(user));
        data.put("permissions", permissions(user.getRoleCode()));
        data.put("roleName", roleName(user.getRoleCode()));
        return data;
    }

    public void logout(String token) {
        if (token != null) {
            tokenStore.blacklist(token, jwtUtil.remainSeconds(token));
        }
    }

    public Map<String, Object> profile() {
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BizException(401, "账号不存在");
        }
        Map<String, Object> data = toProfile(user);
        data.put("permissions", permissions(user.getRoleCode()));
        data.put("roleName", roleName(user.getRoleCode()));
        return data;
    }

    /** 按角色返回树形菜单，前端据此渲染侧边栏（菜单管理节点不下发） */
    public List<SysMenu> menuTree() {
        SysRole role = roleByCode(UserContext.roleCode());
        if (role == null) {
            return new ArrayList<>();
        }
        List<SysMenu> flat = menuMapper.selectByRoleId(role.getId()).stream()
                .filter(m -> !MENU_ADMIN_PATH.equals(m.getPath()))
                .collect(Collectors.toList());
        return buildTree(flat);
    }

    @Transactional
    public void changePassword(String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException(400, "新密码至少 6 位");
        }
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null || !encoder.matches(oldPassword == null ? "" : oldPassword, user.getPassword())) {
            throw new BizException(400, "原密码不正确");
        }
        SysUser upd = new SysUser();
        upd.setId(user.getId());
        upd.setPassword(encoder.encode(newPassword));
        userMapper.updateById(upd);
    }

    @Transactional
    public Map<String, Object> updateProfile(String realName, String phone, String avatar) {
        SysUser upd = new SysUser();
        upd.setId(UserContext.userId());
        upd.setRealName(realName);
        upd.setPhone(phone);
        upd.setAvatar(avatar);
        userMapper.updateById(upd);
        return toProfile(userMapper.selectById(UserContext.userId()));
    }

    /** 家长端：当前账号下的孩子列表，用于顶部「当前孩子」切换 */
    public List<Student> myChildren() {
        return studentMapper.selectList(Wrappers.<Student>lambdaQuery()
                .eq(Student::getParentId, UserContext.userId())
                .eq(Student::getStatus, 1)
                .orderByAsc(Student::getId));
    }

    private Map<String, Object> toProfile(SysUser user) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", user.getId());
        m.put("username", user.getUsername());
        m.put("realName", user.getRealName());
        m.put("phone", user.getPhone());
        m.put("avatar", user.getAvatar());
        m.put("roleCode", user.getRoleCode());
        m.put("roleName", roleName(user.getRoleCode()));
        m.put("lastLoginAt", user.getLastLoginAt());
        return m;
    }

    public SysRole roleByCode(String code) {
        return roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, code).last("limit 1"));
    }

    public String roleName(String code) {
        SysRole role = roleByCode(code);
        return role == null ? code : role.getName();
    }

    public List<String> permissions(String roleCode) {
        SysRole role = roleByCode(roleCode);
        if (role == null || role.getPermissions() == null || role.getPermissions().isBlank()) {
            return new ArrayList<>();
        }
        String raw = role.getPermissions().replaceAll("[\\[\\]\"]", "").trim();
        return raw.isEmpty() ? new ArrayList<>() : Arrays.asList(raw.split(","));
    }

    /** 扁平列表 → 二级树 */
    public static List<SysMenu> buildTree(List<SysMenu> flat) {
        Map<Long, SysMenu> index = new LinkedHashMap<>();
        for (SysMenu m : flat) {
            m.setChildren(new ArrayList<>());
            index.put(m.getId(), m);
        }
        List<SysMenu> roots = new ArrayList<>();
        for (SysMenu m : flat) {
            SysMenu parent = m.getParentId() == null ? null : index.get(m.getParentId());
            if (parent == null) {
                roots.add(m);
            } else {
                parent.getChildren().add(m);
            }
        }
        return roots;
    }
}
