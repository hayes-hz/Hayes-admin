package com.suqian.hayes.config;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpInterface;
import cn.dev33.satoken.stp.StpUtil;
import com.suqian.hayes.mapper.SysMenuMapper;
import com.suqian.hayes.mapper.SysRoleMapper;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.List;

/**
 * 登录拦截 + 权限码供给。admin 角色直接给通配 *:*:*，不再逐条查菜单。
 */
@Configuration
public class SaTokenConfigure implements StpInterface, WebMvcConfigurer {

    private final SysMenuMapper menuMapper;
    private final SysRoleMapper roleMapper;

    public SaTokenConfigure(SysMenuMapper menuMapper, SysRoleMapper roleMapper) {
        this.menuMapper = menuMapper;
        this.roleMapper = roleMapper;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        Long userId = Long.valueOf(String.valueOf(loginId));
        List<String> roles = roleMapper.selectRoleCodesByUserId(userId);
        if (roles != null && roles.contains("admin")) {
            return List.of("*:*:*");
        }
        List<String> perms = menuMapper.selectPermsByUserId(userId);
        return perms == null ? new ArrayList<>() : perms;
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        List<String> roles = roleMapper.selectRoleCodesByUserId(Long.valueOf(String.valueOf(loginId)));
        return roles == null ? new ArrayList<>() : roles;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handle -> {
                    // CORS 预检不带 token，必须放行，否则前端跨域全挂
                    if (!"OPTIONS".equalsIgnoreCase(SaHolder.getRequest().getMethod())) {
                        StpUtil.checkLogin();
                    }
                }))
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/auth/login", "/_ping", "/error", "/favicon.ico",
                        "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/webjars/**");
    }
}
