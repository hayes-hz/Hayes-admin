package com.suqian.hayes.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.suqian.hayes.common.Log;
import com.suqian.hayes.common.R;
import com.suqian.hayes.entity.SysRole;
import com.suqian.hayes.service.RoleService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/sys/role")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    public record RoleForm(
            String code,
            String name,
            Integer sort,
            Integer status,
            String remark,
            List<Long> menuIds) {

        SysRole toEntity() {
            SysRole r = new SysRole();
            r.setCode(code);
            r.setName(name);
            r.setSort(sort);
            r.setStatus(status);
            r.setRemark(remark);
            return r;
        }
    }

    @SaCheckPermission("sys:role:list")
    @GetMapping("/page")
    public R<Map<String, Object>> page(@RequestParam(required = false) Long page,
                                       @RequestParam(required = false) Long size,
                                       @RequestParam(required = false) String keyword) {
        var result = roleService.page(page, size, keyword);
        return R.page(result.getTotal(), result.getRecords());
    }

    /** 用户表单的角色下拉，任何登录用户都要能读 */
    @GetMapping("/list")
    public R<List<SysRole>> list() {
        return R.ok(roleService.listEnabled());
    }

    @Log(module = "角色管理", action = "新增")
    @SaCheckPermission("sys:role:add")
    @PostMapping
    public R<Void> create(@RequestBody RoleForm form) {
        roleService.create(form.toEntity(), form.menuIds());
        return R.ok();
    }

    /** menuIds 随角色一起提交，避免「角色存了、权限没存」的半成功态 */
    @Log(module = "角色管理", action = "编辑")
    @SaCheckPermission("sys:role:edit")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody RoleForm form) {
        roleService.update(id, form.toEntity(), form.menuIds());
        return R.ok();
    }

    @Log(module = "角色管理", action = "删除")
    @SaCheckPermission("sys:role:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return R.ok();
    }
}
