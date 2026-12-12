package com.ruoyi.credit.common.error;

import org.springframework.http.HttpStatus;

/**
 * 错误码口径见 spec/03-api.md §4。
 */
public enum ErrorCode {

    OK(0, "ok", HttpStatus.OK),

    PARAM_INVALID(40001, "参数缺失或格式错误", HttpStatus.BAD_REQUEST),

    NOT_LOGIN(40101, "未登录或登录已过期", HttpStatus.UNAUTHORIZED),
    LOGIN_FAILED(40101, "账号或密码错误", HttpStatus.UNAUTHORIZED),
    ACCOUNT_DISABLED(40301, "账号已停用", HttpStatus.FORBIDDEN),
    SEMESTER_LOCKED(40302, "学期已锁定或申报通道已关闭", HttpStatus.FORBIDDEN),
    DATA_SCOPE_DENIED(40303, "无权访问该数据", HttpStatus.FORBIDDEN),
    RECORD_LOCKED(40304, "记录已锁定，不可修改", HttpStatus.FORBIDDEN),
    PASSWORD_CHANGE_REQUIRED(40305, "首次登录须修改初始密码", HttpStatus.FORBIDDEN),
    TOO_MANY_ATTEMPTS(40306, "登录失败次数过多，请稍后再试", HttpStatus.FORBIDDEN),

    NOT_FOUND(40401, "资源不存在", HttpStatus.NOT_FOUND),

    DUPLICATE_APPLICATION(40901, "该证书已申报，请勿重复提交", HttpStatus.CONFLICT),
    DEADLINE_PASSED(40902, "已超出申报截止时间", HttpStatus.CONFLICT),
    UNAUDITED_DATA_EXISTS(40903, "存在未审核数据", HttpStatus.CONFLICT),
    ILLEGAL_STATE(40904, "当前状态不允许该操作", HttpStatus.CONFLICT),
    REFERENCE_EXISTS(40905, "存在引用记录，禁止删除", HttpStatus.CONFLICT),
    DUPLICATE_DATA(40906, "数据已存在", HttpStatus.CONFLICT),

    COMPETITION_UNAVAILABLE(42201, "该竞赛不在启用中的竞赛目录内", HttpStatus.UNPROCESSABLE_ENTITY),
    ILLEGAL_ATTACHMENT(42202, "附件类型或大小不合法", HttpStatus.UNPROCESSABLE_ENTITY),
    UNREADABLE_MATERIAL(42203, "材料无法识别", HttpStatus.UNPROCESSABLE_ENTITY),
    CREDIT_RULE_UNAVAILABLE(42204, "该组合没有对应的学分规则", HttpStatus.UNPROCESSABLE_ENTITY),

    INTERNAL_ERROR(50001, "系统内部错误", HttpStatus.INTERNAL_SERVER_ERROR),
    AI_SERVICE_ERROR(50002, "AI 接口异常", HttpStatus.INTERNAL_SERVER_ERROR);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public int code() {
        return code;
    }

    public String message() {
        return message;
    }

    public HttpStatus httpStatus() {
        return httpStatus;
    }
}
