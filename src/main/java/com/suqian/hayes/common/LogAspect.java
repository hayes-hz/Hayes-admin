package com.suqian.hayes.common;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.suqian.hayes.entity.OperLog;
import com.suqian.hayes.mapper.OperLogMapper;
import cn.dev33.satoken.stp.StpUtil;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * 操作日志切面。
 * 同步写库（单条 insert < 2ms），不引异步线程池：少一个丢日志的失败模式。
 */
@Aspect
@Component
@Slf4j
public class LogAspect {

    private static final Pattern SENSITIVE = Pattern.compile(
            "(?i)\"(password|token|secret)\"\\s*:\\s*\"[^\"]*\"");
    private static final int MAX_PARAMS = 2000;
    private static final int MAX_ERR = 400;

    private final OperLogMapper operLogMapper;
    private final ObjectMapper objectMapper;

    public LogAspect(OperLogMapper operLogMapper, ObjectMapper objectMapper) {
        this.operLogMapper = operLogMapper;
        this.objectMapper = objectMapper;
    }

    @Around("@annotation(logAnno)")
    public Object around(ProceedingJoinPoint pjp, Log logAnno) throws Throwable {
        long start = System.currentTimeMillis();
        Throwable error = null;
        try {
            return pjp.proceed();
        } catch (Throwable t) {
            error = t;
            throw t;
        } finally {
            try {
                write(pjp, logAnno, System.currentTimeMillis() - start, error);
            } catch (Exception e) {
                log.warn("写操作日志失败（不影响主流程）: {}", e.getMessage());
            }
        }
    }

    private void write(ProceedingJoinPoint pjp, Log logAnno, long cost, Throwable error) {
        HttpServletRequest req = currentRequest();
        OperLog row = new OperLog();
        row.setUserId(StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : 0L);
        row.setModule(logAnno.module());
        row.setAction(logAnno.action());
        row.setMethod(req == null ? null : req.getMethod());
        row.setUri(req == null ? null : req.getRequestURI());
        row.setParams(dumpArgs(pjp.getArgs()));
        row.setIp(clientIp(req));
        row.setUa(req == null ? null : truncate(req.getHeader("User-Agent"), 250));
        row.setCostMs((int) Math.min(cost, Integer.MAX_VALUE));
        row.setSuccess(error == null ? 1 : 0);
        row.setErrorMsg(error == null ? null : truncate(error.getMessage(), MAX_ERR));
        row.setCreateTime(LocalDateTime.now());
        operLogMapper.insert(row);
    }

    private String dumpArgs(Object[] args) {
        Object[] kept = Arrays.stream(args)
                .filter(a -> a != null
                        && !(a instanceof jakarta.servlet.ServletRequest)
                        && !(a instanceof jakarta.servlet.ServletResponse))
                .toArray();
        if (kept.length == 0) {
            return null;
        }
        try {
            String json = objectMapper.writeValueAsString(kept);
            json = SENSITIVE.matcher(json).replaceAll("\"$1\":\"***\"");
            return truncate(json, MAX_PARAMS);
        } catch (Exception e) {
            return "[unserializable]";
        }
    }

    private HttpServletRequest currentRequest() {
        var attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes sra ? sra.getRequest() : null;
    }

    private String clientIp(HttpServletRequest req) {
        if (req == null) {
            return null;
        }
        String ip = req.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
            return truncate(ip.split(",")[0].trim(), 64);
        }
        ip = req.getHeader("X-Real-IP");
        if (ip != null && !ip.isBlank()) {
            return truncate(ip, 64);
        }
        return truncate(req.getRemoteAddr(), 64);
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
