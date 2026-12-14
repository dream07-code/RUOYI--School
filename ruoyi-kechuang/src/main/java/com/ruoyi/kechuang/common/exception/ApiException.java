package com.ruoyi.kechuang.common.exception;

import com.ruoyi.kechuang.common.api.ErrorCode;

/**
 * 业务异常：带着 HTTP 状态码和错误码一路抛到 {@link GlobalExceptionHandler}，
 * 服务层不用再手写 {@code ResponseEntity}。
 *
 * <p>detail 只允许写字段名和合法范围，不能回显用户输入——响应 message 会原样带给调用方。
 */
public class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final int status;

    public ApiException(int status, ErrorCode code) {
        super(code.message());
        this.status = status;
        this.code = code;
    }

    public ApiException(int status, ErrorCode code, String detail) {
        super(code.message() + ": " + detail);
        this.status = status;
        this.code = code;
    }

    /** 400，带可读的排查细节，例如 {@code bad("items[0].score 必须是 1 到 100 的整数")}。 */
    public static ApiException bad(String detail) {
        return new ApiException(400, ErrorCode.INVALID_REQUEST, detail);
    }

    public static ApiException unauthorized() {
        return new ApiException(401, ErrorCode.UNAUTHORIZED);
    }

    public static ApiException forbidden() {
        return new ApiException(403, ErrorCode.FORBIDDEN);
    }

    /**
     * 账号已能登录若依，但科创侧还没有成员档案。
     *
     * <p>与 {@link #forbidden()} 区分开：前者是"你没这个权限"，这里是"你还没有业务身份"，
     * 前端要给出可执行的引导（去成员管理建档），而不是笼统的"没有权限"。
     */
    public static ApiException identityNotProvisioned() {
        return new ApiException(403, ErrorCode.IDENTITY_NOT_PROVISIONED,
                "当前账号尚未建立科创成员档案，请在「科创中枢 - 成员管理」用同一学号添加成员后重试");
    }

    /** 访问不到的资源统一 404：不区分"不存在"和"不属于你"，避免用 id 探测别人的数据。 */
    public static ApiException notFound() {
        return new ApiException(404, ErrorCode.NOT_FOUND);
    }

    public static ApiException invalidState() {
        return new ApiException(409, ErrorCode.INVALID_STATE);
    }

    public static ApiException versionConflict() {
        return new ApiException(409, ErrorCode.VERSION_CONFLICT);
    }

    public ErrorCode code() {
        return code;
    }

    public int status() {
        return status;
    }
}
