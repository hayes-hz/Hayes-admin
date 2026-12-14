package com.suqian.hayes.common;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * 全局异常：业务异常走 200 + code，鉴权异常走 401/403，其余 500 并记日志。
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public R<Void> onBiz(BizException e) {
        return R.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(NotLoginException.class)
    public R<Void> onNotLogin(NotLoginException e) {
        return R.fail(401, "未登录或登录已过期");
    }

    @ExceptionHandler(NotPermissionException.class)
    public R<Void> onNoPermission(NotPermissionException e) {
        return R.fail(403, "无权限：" + e.getPermission());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<Void> onInvalid(MethodArgumentNotValidException e) {
        return R.fail(400, firstError(e));
    }

    @ExceptionHandler(BindException.class)
    public R<Void> onBind(BindException e) {
        return R.fail(400, e.getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；")));
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, HttpMessageNotReadableException.class})
    public R<Void> onBadRequest(Exception e) {
        return R.fail(400, "请求参数不合法");
    }

    @ExceptionHandler(Exception.class)
    public R<Void> onOther(Exception e) {
        log.error("未处理异常", e);
        return R.fail(500, "服务端异常：" + e.getClass().getSimpleName());
    }

    private String firstError(MethodArgumentNotValidException e) {
        FieldError fe = e.getBindingResult().getFieldError();
        return fe == null ? "参数校验失败" : fe.getDefaultMessage();
    }
}
