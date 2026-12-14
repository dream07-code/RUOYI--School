package com.ruoyi.credit.service;

import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.vo.OperationLogVO;

/** 操作留痕（SPEC.md 7.1 OperationLog、TASK-003 交付 5）。 */
public interface OperationLogService {

    /** 记录一条操作留痕；操作人取当前登录态，非 Web 线程（如脚本）时留空。 */
    void record(String action, String targetType, Long targetId, String detail);

    PageResult<OperationLogVO> page(long page, long size, String action, String operatorAccount);
}
