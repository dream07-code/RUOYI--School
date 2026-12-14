package com.ruoyi.credit.domain.vo;

import java.util.List;

/**
 * 批量操作结果（spec/03-api.md §3.3）：逐条成功/失败明细。
 * <p>批量接口不做「要么全成要么全败」——一条越权或状态不符不应牵连其余记录，
 * 故逐条事务、逐条回报，前端据此提示「成功 N 条，失败 M 条」并列出原因。
 */
public record BatchResultVO(int succeeded, List<Failure> failed) {

    /** @param code 后端错误码（如 40303 越权 / 40904 状态不允许），与 spec/03-api.md §4 一致 */
    public record Failure(Long id, int code, String message) {
    }
}
