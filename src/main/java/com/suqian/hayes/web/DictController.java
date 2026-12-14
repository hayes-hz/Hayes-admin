package com.suqian.hayes.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.suqian.hayes.common.Log;
import com.suqian.hayes.common.R;
import com.suqian.hayes.entity.SysDict;
import com.suqian.hayes.service.DictService;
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
@RequestMapping("/sys/dict")
public class DictController {

    private final DictService dictService;

    public DictController(DictService dictService) {
        this.dictService = dictService;
    }

    public record DictForm(String type, String code, String label, Integer sort, Integer status, String remark) {

        SysDict toEntity() {
            SysDict d = new SysDict();
            d.setType(type);
            d.setCode(code);
            d.setLabel(label);
            d.setSort(sort);
            d.setStatus(status);
            d.setRemark(remark);
            return d;
        }
    }

    @SaCheckPermission("sys:dict:list")
    @GetMapping("/page")
    public R<Map<String, Object>> page(@RequestParam(required = false) Long page,
                                       @RequestParam(required = false) Long size,
                                       @RequestParam(required = false) String type,
                                       @RequestParam(required = false) String label) {
        var result = dictService.page(page, size, type, label);
        return R.page(result.getTotal(), result.getRecords());
    }

    /** 前端筛选下拉 */
    @GetMapping("/types")
    public R<List<String>> types() {
        return R.ok(dictService.types());
    }

    /** 前端下拉取值：登录即可，不查权限 */
    @GetMapping("/{type}")
    public R<List<SysDict>> listByType(@PathVariable String type) {
        return R.ok(dictService.listByType(type));
    }

    @Log(module = "字典管理", action = "新增")
    @SaCheckPermission("sys:dict:add")
    @PostMapping
    public R<Void> create(@RequestBody DictForm form) {
        dictService.create(form.toEntity());
        return R.ok();
    }

    @Log(module = "字典管理", action = "编辑")
    @SaCheckPermission("sys:dict:edit")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody DictForm form) {
        dictService.update(id, form.toEntity());
        return R.ok();
    }

    @Log(module = "字典管理", action = "删除")
    @SaCheckPermission("sys:dict:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        dictService.delete(id);
        return R.ok();
    }
}
