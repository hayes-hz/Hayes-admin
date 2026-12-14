package com.suqian.hayes.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.suqian.hayes.common.R;
import com.suqian.hayes.entity.OperLog;
import com.suqian.hayes.service.LogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/sys/log")
public class LogController {

    private final LogService logService;

    public LogController(LogService logService) {
        this.logService = logService;
    }

    @SaCheckPermission("sys:log:list")
    @GetMapping("/page")
    public R<Map<String, Object>> page(@RequestParam(required = false) Long page,
                                       @RequestParam(required = false) Long size,
                                       @RequestParam(required = false) String username,
                                       @RequestParam(required = false) String module,
                                       @RequestParam(required = false) Integer success) {
        var result = logService.page(page, size, username, module, success);
        return R.page(result.getTotal(), result.getRecords());
    }

    @SaCheckPermission("sys:log:list")
    @GetMapping("/{id}")
    public R<OperLog> detail(@PathVariable Long id) {
        return R.ok(logService.detail(id));
    }
}
