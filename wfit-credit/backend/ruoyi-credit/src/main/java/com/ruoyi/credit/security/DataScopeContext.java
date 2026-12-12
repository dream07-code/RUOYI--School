package com.ruoyi.credit.security;

/**
 * 请求级数据范围上下文。解析结果按请求缓存，请求结束由 {@link DataScopeClearFilter} 清理，
 * 避免线程池复用导致的范围串号。
 */
public final class DataScopeContext {

    private static final ThreadLocal<ScopeInfo> HOLDER = new ThreadLocal<>();

    private DataScopeContext() {
    }

    public static ScopeInfo get() {
        return HOLDER.get();
    }

    public static void set(ScopeInfo info) {
        HOLDER.set(info);
    }

    public static void clear() {
        HOLDER.remove();
    }
}
