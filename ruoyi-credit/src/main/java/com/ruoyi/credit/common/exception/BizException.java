package com.ruoyi.credit.common.exception;

import com.ruoyi.credit.common.error.ErrorCode;

/**
 * 业务异常。
 *
 * <p>说明：上游工程把若依 {@code com.ruoyi.common.exception.ServiceException} 改成非 final 后直接继承；
 * 本仓库遵循「零改动若依核心代码」，因此改为继承 {@code RuntimeException}，由
 * {@link CreditExceptionHandler}（仅拦截 {@code com.ruoyi.credit.controller}）统一转成若依风格响应，
 * 不影响若依原有 {@code GlobalExceptionHandler}。
 */
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;

    public BizException(ErrorCode errorCode) {
        super(errorCode.message());
        this.errorCode = errorCode;
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    /** 与上游（继承若依 ServiceException 时）保持一致的错误码读取方式。 */
    public int getCode() {
        return errorCode.code();
    }
}
