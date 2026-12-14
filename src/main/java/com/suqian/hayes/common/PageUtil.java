package com.suqian.hayes.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * 分页入参归一化：page 最小 1，size 限制在 1..200，防止一次拉全表。
 */
public final class PageUtil {

    public static final long MAX_SIZE = 200L;

    private PageUtil() {
    }

    public static <T> Page<T> of(Long page, Long size) {
        long p = (page == null || page < 1) ? 1L : page;
        long s = (size == null || size < 1) ? 10L : Math.min(size, MAX_SIZE);
        return new Page<>(p, s);
    }
}
