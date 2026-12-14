package com.suqian.hayes.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.suqian.hayes.common.Log;
import com.suqian.hayes.common.R;
import com.suqian.hayes.entity.SysConfig;
import com.suqian.hayes.service.ConfigService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/sys/config")
public class ConfigController {

    private final ConfigService configService;

    public ConfigController(ConfigService configService) {
        this.configService = configService;
    }

    public record ConfigForm(String cfgKey, String cfgValue, String name, String remark) {

        SysConfig toEntity() {
            SysConfig c = new SysConfig();
            c.setCfgKey(cfgKey);
            c.setCfgValue(cfgValue);
            c.setName(name);
            c.setRemark(remark);
            return c;
        }
    }

    @SaCheckPermission("sys:config:list")
    @GetMapping("/page")
    public R<Map<String, Object>> page(@RequestParam(required = false) Long page,
                                       @RequestParam(required = false) Long size,
                                       @RequestParam(required = false) String keyword) {
        var result = configService.page(page, size, keyword);
        return R.page(result.getTotal(), result.getRecords());
    }

    /** 读单个参数：登录即可，前端启动时要拿 app.name 之类的 */
    @GetMapping("/{key}")
    public R<String> get(@PathVariable String key) {
        return R.ok(configService.get(key));
    }

    @Log(module = "参数配置", action = "新增")
    @SaCheckPermission("sys:config:add")
    @PostMapping
    public R<Void> create(@RequestBody ConfigForm form) {
        configService.create(form.toEntity());
        return R.ok();
    }

    @Log(module = "参数配置", action = "编辑")
    @SaCheckPermission("sys:config:edit")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody ConfigForm form) {
        configService.update(id, form.toEntity());
        return R.ok();
    }

    @Log(module = "参数配置", action = "删除")
    @SaCheckPermission("sys:config:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        configService.delete(id);
        return R.ok();
    }
}
