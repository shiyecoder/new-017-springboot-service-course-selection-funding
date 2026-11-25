package com.afterschool.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * 分页参数归一：page 从 1 开始，size 默认 10、上限 100（需求文档 5.1 节）。
 */
public final class Pages {

    private Pages() {
    }

    public static <T> Page<T> of(Integer page, Integer size) {
        long p = page == null || page < 1 ? 1L : page;
        long s = size == null || size < 1 ? 10L : Math.min(size, 100);
        return new Page<>(p, s);
    }
}
