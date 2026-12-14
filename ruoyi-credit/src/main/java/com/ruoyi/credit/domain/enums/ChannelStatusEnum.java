package com.ruoyi.credit.domain.enums;

/**
 * 申报通道开/关（semester.channel_status，SPEC.md 5.7）。
 * <p>通道关闭后所有学生写操作被拒（03-api.md §4 错误码 40302）。
 */
public enum ChannelStatusEnum {
    OPEN,
    CLOSED
}
