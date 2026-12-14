package com.suqian.hayes.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.suqian.hayes.common.BizException;
import com.suqian.hayes.entity.SysUser;
import com.suqian.hayes.mapper.SysMenuMapper;
import com.suqian.hayes.mapper.SysRoleMapper;
import com.suqian.hayes.mapper.SysUserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.dev33.satoken.stp.StpUtil.getLoginIdAsLong;

@Slf4j
@Service
public class AuthService {

    /** 与 application.yml 的 sa-token.timeout 保持一致（秒） */
    private static final long TOKEN_TIMEOUT = 604800L;

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final MenuService menuService;
    private final LoginLogService loginLogService;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, SysRoleMapper roleMapper,
                       SysMenuMapper menuMapper, MenuService menuService,
                       LoginLogService loginLogService) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.menuService = menuService;
        this.loginLogService = loginLogService;
    }

    public Map<String, Object> login(String username, String rawPassword, String ip, String ua) {
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username));
        if (user == null || !encoder.matches(rawPassword, user.getPassword())) {
            loginLogService.record(username, ip, ua, false, "用户名或密码错误");
            throw new BizException(401, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            loginLogService.record(username, ip, ua, false, "账号已停用");
            throw new BizException(403, "账号已停用");
        }

        SysUser touch = new SysUser();
        touch.setId(user.getId());
        touch.setLastLoginTime(LocalDateTime.now());
        touch.setLastLoginIp(ip);
        userMapper.updateById(touch);

        StpUtil.login(user.getId());
        loginLogService.record(username, ip, ua, true, "登录成功");

        Map<String, Object> body = new LinkedHashMap<>(4);
        body.put("token", StpUtil.getTokenValue());
        body.put("tokenName", "hayes-token");
        body.put("expire", TOKEN_TIMEOUT);
        return body;
    }

    public void logout() {
        StpUtil.logout();
    }

    public Map<String, Object> me() {
        Long userId = getLoginIdAsLong();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        List<String> roles = roleMapper.selectRoleCodesByUserId(userId);
        boolean isAdmin = roles != null && roles.contains("admin");
        List<String> perms = isAdmin ? List.of("*:*:*") : menuMapper.selectPermsByUserId(userId);

        Map<String, Object> body = new LinkedHashMap<>(8);
        body.put("user", user);
        body.put("roles", roles == null ? List.of() : roles);
        body.put("perms", perms == null ? List.of() : perms);
        body.put("menus", menuService.treeForUser(userId));
        return body;
    }
}
