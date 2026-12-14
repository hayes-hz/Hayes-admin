package com.suqian.hayes.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.StpUtil;
import com.suqian.hayes.common.ExcelUtil;
import com.suqian.hayes.common.Log;
import com.suqian.hayes.common.R;
import com.suqian.hayes.entity.SysUser;
import com.suqian.hayes.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/sys/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    public record UserForm(
            String username,
            String password,
            String nickname,
            String avatar,
            String email,
            String phone,
            Integer status,
            String remark,
            List<Long> roleIds) {

        SysUser toEntity() {
            SysUser u = new SysUser();
            u.setUsername(username);
            u.setPassword(password);
            u.setNickname(nickname);
            u.setAvatar(avatar);
            u.setEmail(email);
            u.setPhone(phone);
            u.setStatus(status);
            u.setRemark(remark);
            return u;
        }
    }

    @SaCheckPermission("sys:user:list")
    @GetMapping("/page")
    public R<Map<String, Object>> page(@RequestParam(required = false) Long page,
                                       @RequestParam(required = false) Long size,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) Integer status) {
        var result = userService.page(page, size, keyword, status);
        return R.page(result.getTotal(), result.getRecords());
    }

    @SaCheckPermission("sys:user:list")
    @GetMapping("/{id}")
    public R<SysUser> detail(@PathVariable Long id) {
        return R.ok(userService.detail(id));
    }

    @Log(module = "用户管理", action = "新增")
    @SaCheckPermission("sys:user:add")
    @PostMapping
    public R<Void> create(@RequestBody UserForm form) {
        userService.create(form.toEntity(), form.roleIds());
        return R.ok();
    }

    @Log(module = "用户管理", action = "编辑")
    @SaCheckPermission("sys:user:edit")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody UserForm form) {
        userService.update(id, form.toEntity(), form.roleIds());
        return R.ok();
    }

    @Log(module = "用户管理", action = "删除")
    @SaCheckPermission("sys:user:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        userService.delete(id, StpUtil.getLoginIdAsLong());
        return R.ok();
    }

    @Log(module = "用户管理", action = "改状态")
    @SaCheckPermission("sys:user:edit")
    @PutMapping("/{id}/status")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.updateStatus(id, status);
        return R.ok();
    }

    /**
     * 导出：直接用给表头 + 行数据的方式，不建 VO。
     * 换别的模块时照抄这一段，把 headers 和 row 的字段改掉即可。
     */
    @Log(module = "用户管理", action = "导出")
    @SaCheckPermission("sys:user:list")
    @GetMapping("/export")
    public void export(HttpServletResponse response) throws IOException {
        List<SysUser> list = userService.listForExport();
        List<List<Object>> rows = new ArrayList<>(list.size());
        for (SysUser u : list) {
            List<Object> row = new ArrayList<>(5);
            row.add(u.getId());
            row.add(u.getUsername());
            row.add(u.getNickname());
            row.add(u.getStatus() != null && u.getStatus() == 1 ? "启用" : "停用");
            row.add(u.getCreateTime() == null ? "" : u.getCreateTime().toString());
            rows.add(row);
        }
        ExcelUtil.write(response, "用户列表", "用户",
                List.of("ID", "用户名", "昵称", "状态", "创建时间"), rows);
    }
}
