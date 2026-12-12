package com.ruoyi.credit.common.exception;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.credit.common.error.ErrorCode;

public class BizException extends ServiceException {

    private final ErrorCode errorCode;

    public BizException(ErrorCode errorCode) {
        super(errorCode.message(), errorCode.code());
        this.errorCode = errorCode;
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message, errorCode.code());
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
