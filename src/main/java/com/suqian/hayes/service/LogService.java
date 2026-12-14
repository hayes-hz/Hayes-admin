package com.suqian.hayes.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.suqian.hayes.common.BizException;
import com.suqian.hayes.common.PageUtil;
import com.suqian.hayes.entity.OperLog;
import com.suqian.hayes.mapper.OperLogMapper;
import org.springframework.stereotype.Service;

@Service
public class LogService {

    private final OperLogMapper logMapper;

    public LogService(OperLogMapper logMapper) {
        this.logMapper = logMapper;
    }

    public Page<OperLog> page(Long page, Long size, String username, String module, Integer success) {
        var wrapper = Wrappers.<OperLog>lambdaQuery()
                .like(username != null && !username.isBlank(), OperLog::getUsername, username)
                .like(module != null && !module.isBlank(), OperLog::getModule, module)
                .eq(success != null, OperLog::getSuccess, success)
                .orderByDesc(OperLog::getId);
        return logMapper.selectPage(PageUtil.of(page, size), wrapper);
    }

    public OperLog detail(Long id) {
        OperLog row = logMapper.selectById(id);
        if (row == null) {
            throw new BizException(404, "日志不存在：" + id);
        }
        return row;
    }
}
