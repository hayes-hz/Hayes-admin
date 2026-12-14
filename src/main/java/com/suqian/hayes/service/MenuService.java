package com.suqian.hayes.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.suqian.hayes.common.BizException;
import com.suqian.hayes.common.PageUtil;
import com.suqian.hayes.entity.SysMenu;
import com.suqian.hayes.entity.SysRoleMenu;
import com.suqian.hayes.entity.SysUserRole;
import com.suqian.hayes.mapper.SysMenuMapper;
import com.suqian.hayes.mapper.SysRoleMenuMapper;
import com.suqian.hayes.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class MenuService {

    private final SysMenuMapper menuMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMenuMapper roleMenuMapper;

    public MenuService(SysMenuMapper menuMapper, SysUserRoleMapper userRoleMapper,
                       SysRoleMenuMapper roleMenuMapper) {
        this.menuMapper = menuMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleMenuMapper = roleMenuMapper;
    }

    /** 管理端：全量树（含按钮），用于菜单维护页 */
    public List<SysMenu> tree() {
        List<SysMenu> all = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getSort).orderByAsc(SysMenu::getId));
        return buildTree(all);
    }

    /** 当前用户可见的目录与菜单（不含按钮），用于前端渲染侧边栏 */
    public List<SysMenu> treeForUser(Long userId) {
        List<Long> roleIds = userRoleMapper
                .selectList(Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, userId))
                .stream().map(SysUserRole::getRoleId).toList();
        if (roleIds.isEmpty()) {
            return List.of();
        }
        List<Long> menuIds = roleMenuMapper
                .selectList(Wrappers.<SysRoleMenu>lambdaQuery().in(SysRoleMenu::getRoleId, roleIds))
                .stream().map(SysRoleMenu::getMenuId).distinct().toList();
        if (menuIds.isEmpty()) {
            return List.of();
        }
        List<SysMenu> menus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .in(SysMenu::getId, menuIds)
                .in(SysMenu::getType, 0, 1)
                .eq(SysMenu::getVisible, 1)
                .orderByAsc(SysMenu::getSort));
        return buildTree(menus);
    }

    @Transactional
    public void create(SysMenu menu) {
        validate(menu);
        menu.setId(null);
        menuMapper.insert(menu);
    }

    @Transactional
    public void update(Long id, SysMenu menu) {
        requireExists(id);
        if (Objects.equals(id, menu.getParentId())) {
            throw new BizException("上级不能选自己");
        }
        validate(menu);
        menu.setId(id);
        menuMapper.updateById(menu);
    }

    @Transactional
    public void delete(Long id) {
        requireExists(id);
        Long children = menuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery().eq(SysMenu::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException("存在子节点，请先删除子节点");
        }
        menuMapper.deleteById(id);
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getMenuId, id));
    }

    public SysMenu requireExists(Long id) {
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BizException(404, "菜单不存在：" + id);
        }
        return menu;
    }

    private void validate(SysMenu menu) {
        if (menu.getName() == null || menu.getName().isBlank()) {
            throw new BizException("菜单名称不能为空");
        }
        if (menu.getType() == null || menu.getType() < 0 || menu.getType() > 2) {
            throw new BizException("菜单类型只能是 0 目录 / 1 菜单 / 2 按钮");
        }
        if (menu.getParentId() == null) {
            menu.setParentId(0L);
        }
        if (menu.getSort() == null) {
            menu.setSort(0);
        }
        if (menu.getVisible() == null) {
            menu.setVisible(1);
        }
    }

    /** 扁平列表转树，一次遍历建索引，避免 O(n²) */
    private List<SysMenu> buildTree(List<SysMenu> flat) {
        if (flat == null || flat.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, SysMenu> index = flat.stream()
                .collect(Collectors.toMap(SysMenu::getId, m -> m, (a, b) -> a));
        List<SysMenu> roots = new ArrayList<>();
        for (SysMenu m : flat) {
            SysMenu parent = m.getParentId() == null ? null : index.get(m.getParentId());
            if (parent == null || Objects.equals(parent.getId(), m.getId())) {
                roots.add(m);
            } else {
                parent.getChildren().add(m);
            }
        }
        return roots;
    }
}
