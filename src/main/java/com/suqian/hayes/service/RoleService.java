package com.suqian.hayes.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.suqian.hayes.common.BizException;
import com.suqian.hayes.common.PageUtil;
import com.suqian.hayes.entity.SysRole;
import com.suqian.hayes.entity.SysRoleMenu;
import com.suqian.hayes.entity.SysUserRole;
import com.suqian.hayes.mapper.SysRoleMapper;
import com.suqian.hayes.mapper.SysRoleMenuMapper;
import com.suqian.hayes.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoleService {

    private static final String SUPER_ROLE = "admin";

    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysUserRoleMapper userRoleMapper;

    public RoleService(SysRoleMapper roleMapper, SysRoleMenuMapper roleMenuMapper,
                       SysUserRoleMapper userRoleMapper) {
        this.roleMapper = roleMapper;
        this.roleMenuMapper = roleMenuMapper;
        this.userRoleMapper = userRoleMapper;
    }

    public Page<SysRole> page(Long page, Long size, String keyword) {
        var wrapper = Wrappers.<SysRole>lambdaQuery()
                .and(keyword != null && !keyword.isBlank(),
                        w -> w.like(SysRole::getCode, keyword).or().like(SysRole::getName, keyword))
                .orderByAsc(SysRole::getSort).orderByAsc(SysRole::getId);
        return roleMapper.selectPage(PageUtil.of(page, size), wrapper);
    }

    /** 下拉选项：只给启用的角色 */
    public List<SysRole> listEnabled() {
        return roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getStatus, 1)
                .orderByAsc(SysRole::getSort));
    }

    @Transactional
    public void create(SysRole role, List<Long> menuIds) {
        validate(role);
        Long exists = roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, role.getCode()));
        if (exists != null && exists > 0) {
            throw new BizException("角色标识已存在：" + role.getCode());
        }
        role.setId(null);
        roleMapper.insert(role);
        replaceMenus(role.getId(), menuIds);
    }

    @Transactional
    public void update(Long id, SysRole role, List<Long> menuIds) {
        SysRole old = requireExists(id);
        if (SUPER_ROLE.equals(old.getCode()) && role.getCode() != null && !SUPER_ROLE.equals(role.getCode())) {
            throw new BizException("内置超级管理员角色不允许改标识");
        }
        role.setId(id);
        roleMapper.updateById(role);
        if (menuIds != null) {
            replaceMenus(id, menuIds);
        }
    }

    @Transactional
    public void delete(Long id) {
        SysRole role = requireExists(id);
        if (SUPER_ROLE.equals(role.getCode())) {
            throw new BizException("内置超级管理员角色不允许删除");
        }
        Long bound = userRoleMapper.selectCount(Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getRoleId, id));
        if (bound != null && bound > 0) {
            throw new BizException("仍有 " + bound + " 个用户绑定该角色，请先解绑");
        }
        roleMapper.deleteById(id);
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getRoleId, id));
    }

    public SysRole requireExists(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BizException(404, "角色不存在：" + id);
        }
        return role;
    }

    private void validate(SysRole role) {
        if (role.getCode() == null || role.getCode().isBlank()) {
            throw new BizException("角色标识不能为空");
        }
        if (role.getName() == null || role.getName().isBlank()) {
            throw new BizException("角色名称不能为空");
        }
        if (role.getSort() == null) {
            role.setSort(0);
        }
        if (role.getStatus() == null) {
            role.setStatus(1);
        }
    }

    private void replaceMenus(Long roleId, List<Long> menuIds) {
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getRoleId, roleId));
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        for (Long menuId : menuIds.stream().distinct().toList()) {
            SysRoleMenu link = new SysRoleMenu();
            link.setRoleId(roleId);
            link.setMenuId(menuId);
            roleMenuMapper.insert(link);
        }
    }
}
