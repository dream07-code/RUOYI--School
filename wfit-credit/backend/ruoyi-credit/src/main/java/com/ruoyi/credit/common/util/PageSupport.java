package com.ruoyi.credit.common.util;

/** 分页参数归一（spec/03-api.md §1.1：page 从 1 起，size 默认 20、最大 200）。 */
public final class PageSupport {

    public static final long DEFAULT_SIZE = 20L;
    public static final long MAX_SIZE = 200L;

    private PageSupport() {
    }

    public static long current(long page) {
        return page < 1 ? 1 : page;
    }

    public static long size(long size) {
        if (size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }
}
