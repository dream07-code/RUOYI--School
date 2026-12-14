package com.ruoyi.credit.common.exception;

import com.ruoyi.common.core.domain.AjaxResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 学分申报模块的异常转换。
 *
 * <p>按 README《第 1 步》要求限定 {@code basePackages = "com.ruoyi.credit.controller"}，
 * 只影响本模块控制器，若依其它接口的错误响应格式不变。
 *
 * <p>{@code @Order(HIGHEST_PRECEDENCE)} 是必需的：若依 {@code GlobalExceptionHandler} 声明了
 * {@code @ExceptionHandler(Exception.class)}，多个 advice 时按顺序取第一个能处理的，
 * 不加最高优先级会被若依兜底成 {@code code=500}，业务错误码（如 40001/42202）就丢了。
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.ruoyi.credit.controller")
public class CreditExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(CreditExceptionHandler.class);

    /** 业务异常：返回若依风格响应体（HTTP 200 + code/msg），与上游前端约定一致。 */
    @ExceptionHandler(BizException.class)
    public AjaxResult handleBiz(BizException ex) {
        log.debug("credit business error: {} - {}", ex.getErrorCode().code(), ex.getMessage());
        return AjaxResult.error(ex.getErrorCode().code(), ex.getMessage());
    }
}
