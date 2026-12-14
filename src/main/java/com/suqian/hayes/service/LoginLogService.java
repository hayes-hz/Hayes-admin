package com.suqian.hayes.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.suqian.hayes.common.PageUtil;
import com.suqian.hayes.entity.SysLoginLog;
import com.suqian.hayes.mapper.SysLoginLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
public class LoginLogService {

    private final SysLoginLogMapper loginLogMapper;

    public LoginLogService(SysLoginLogMapper loginLogMapper) {
        this.loginLogMapper = loginLogMapper;
    }

    /** 记录失败不能影响登录本身，所以吞异常只打日志 */
    public void record(String username, String ip, String ua, boolean success, String msg) {
        try {
            SysLoginLog row = new SysLoginLog();
            row.setUsername(username);
            row.setIp(ip);
            row.setUa(ua != null && ua.length() > 250 ? ua.substring(0, 250) : ua);
            row.setSuccess(success ? 1 : 0);
            row.setMsg(msg != null && msg.length() > 200 ? msg.substring(0, 200) : msg);
            row.setCreateTime(LocalDateTime.now());
            loginLogMapper.insert(row);
        } catch (Exception e) {
            log.warn("写登录日志失败（不影响登录）: {}", e.getMessage());
        }
    }

    public Page<SysLoginLog> page(Long page, Long size, String username, Integer success) {
        var wrapper = Wrappers.<SysLoginLog>lambdaQuery()
                .like(username != null && !username.isBlank(), SysLoginLog::getUsername, username)
                .eq(success != null, SysLoginLog::getSuccess, success)
                .orderByDesc(SysLoginLog::getId);
        return loginLogMapper.selectPage(PageUtil.of(page, size), wrapper);
    }
}
