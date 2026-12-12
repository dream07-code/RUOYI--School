package com.ruoyi.common.exception;

/**
 * 若依通用业务异常
 */
public class ServiceException extends RuntimeException {

    private final Integer code;
    private final String message;

    public ServiceException(String message) {
        super(message);
        this.code = 500;
        this.message = message;
    }

    public ServiceException(String message, Integer code) {
        super(message);
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
