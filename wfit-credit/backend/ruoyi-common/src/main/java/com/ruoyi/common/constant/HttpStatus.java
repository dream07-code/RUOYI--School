package com.ruoyi.common.constant;

/**
 * 若依返回状态码
 */
public final class HttpStatus {

    private HttpStatus() {
    }

    public static final int SUCCESS = 200;
    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int NOT_FOUND = 404;
    public static final int CONFLICT = 409;
    public static final int ERROR = 500;
    public static final int WARN = 601;

    /** 首次登录须修改初始密码（兼容原系统业务码） */
    public static final int PASSWORD_CHANGE_REQUIRED = 40305;
}
