package com.suqian.hayes.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.suqian.hayes.common.Log;
import com.suqian.hayes.common.R;
import com.suqian.hayes.entity.SysMenu;
import com.suqian.hayes.service.MenuService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/sys/menu")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    public record MenuForm(
            Long parentId,
            String name,
            Integer type,
            String path,
            String component,
            String perms,
            String icon,
            Integer sort,
            Integer visible) {

        SysMenu toEntity() {
            SysMenu m = new SysMenu();
            m.setParentId(parentId);
            m.setName(name);
            m.setType(type);
            m.setPath(path);
            m.setComponent(component);
            m.setPerms(perms);
            m.setIcon(icon);
            m.setSort(sort);
            m.setVisible(visible);
            return m;
        }
    }

    /** 登录即可读：每个角色都要看自己的菜单树 */
    @GetMapping("/tree")
    public R<List<SysMenu>> tree() {
        return R.ok(menuService.tree());
    }

    @Log(module = "菜单管理", action = "新增")
    @SaCheckPermission("sys:menu:add")
    @PostMapping
    public R<Void> create(@RequestBody MenuForm form) {
        menuService.create(form.toEntity());
        return R.ok();
    }

    @Log(module = "菜单管理", action = "编辑")
    @SaCheckPermission("sys:menu:edit")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody MenuForm form) {
        menuService.update(id, form.toEntity());
        return R.ok();
    }

    @Log(module = "菜单管理", action = "删除")
    @SaCheckPermission("sys:menu:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        menuService.delete(id);
        return R.ok();
    }
}
