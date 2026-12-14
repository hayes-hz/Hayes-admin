package com.suqian.hayes.common;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 统一响应：code=0 成功，401 未登录，403 无权限，4xx 参数，500 服务端异常。
 */
public record R<T>(int code, String msg, T data) {

    public static <T> R<T> ok(T data) {
        return new R<>(0, "ok", data);
    }

    public static <T> R<T> ok() {
        return new R<>(0, "ok", null);
    }

    public static <T> R<T> fail(int code, String msg) {
        return new R<>(code, msg, null);
    }

    /** 分页响应体：{total, records}，不用 Map.of 以允许 null 值。 */
    public static <T> R<Map<String, Object>> page(long total, T records) {
        Map<String, Object> body = new LinkedHashMap<>(4);
        body.put("total", total);
        body.put("records", records);
        return ok(body);
    }
}
