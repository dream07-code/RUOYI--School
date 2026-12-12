package com.ruoyi.framework.web.exception;

import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 若依全局异常处理器
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ServiceException.class)
    public ResponseEntity<AjaxResult> handleServiceException(ServiceException e, HttpServletRequest request) {
        int code = e.getCode() != null ? e.getCode() : HttpStatus.ERROR;
        log.warn("业务异常 [{} {}] code={}: {}", request.getMethod(), request.getRequestURI(), code, e.getMessage());
        int httpStatus = mapHttpStatus(code);
        return ResponseEntity.status(httpStatus).body(AjaxResult.error(code, e.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<AjaxResult> handleAccessDenied(AccessDeniedException e, HttpServletRequest request) {
        log.warn("无权限访问 [{} {}] {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(AjaxResult.error(HttpStatus.FORBIDDEN, "无权限访问该资源"));
    }

    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            BindException.class,
            MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class,
            IllegalArgumentException.class
    })
    public ResponseEntity<AjaxResult> handleParam(Exception e) {
        String detail = switch (e) {
            case MethodArgumentNotValidException manv -> manv.getBindingResult().getFieldErrors().stream()
                    .map(f -> f.getField() + " " + f.getDefaultMessage())
                    .findFirst().orElse("参数不合法");
            case HttpMessageNotReadableException ignored -> "请求体缺失或格式不正确";
            default -> e.getMessage() == null ? "参数不合法" : e.getMessage();
        };
        log.warn("参数错误: {}", detail);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(AjaxResult.error(40001, detail));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<AjaxResult> handleNotFound(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(AjaxResult.error(HttpStatus.NOT_FOUND, "资源不存在"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<AjaxResult> handleUploadSize() {
        return ResponseEntity.status(422)
                .body(AjaxResult.error(42202, "附件超过上传大小限制"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<AjaxResult> handleMethodNotSupported(HttpRequestMethodNotSupportedException e,
                                                               HttpServletRequest request) {
        log.warn("方法不支持 [{} {}] {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        return ResponseEntity.status(405)
                .body(AjaxResult.error(40001, "请求方法不支持：" + request.getMethod()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<AjaxResult> handleUnexpected(Exception e, HttpServletRequest request) {
        log.error("未预期异常 [{} {}]", request.getMethod(), request.getRequestURI(), e);
        return ResponseEntity.status(HttpStatus.ERROR)
                .body(AjaxResult.error(HttpStatus.ERROR, "系统内部错误"));
    }

    private int mapHttpStatus(int code) {
        if (code == HttpStatus.UNAUTHORIZED || code == 40101 || code == 40102) {
            return 401;
        }
        if (code == HttpStatus.FORBIDDEN || code == 40303 || code == 40304 || code == HttpStatus.PASSWORD_CHANGE_REQUIRED) {
            return 403;
        }
        if (code == HttpStatus.NOT_FOUND || code == 40401) {
            return 404;
        }
        if (code == HttpStatus.CONFLICT || (code >= 40900 && code < 41000)) {
            return 409;
        }
        if (code >= 42200 && code < 42300) {
            return 422;
        }
        if (code == 42901) {
            return 429;
        }
        if (code >= 40000 && code < 40100) {
            return 400;
        }
        return 500;
    }
}
